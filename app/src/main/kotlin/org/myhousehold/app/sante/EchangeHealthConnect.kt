package org.myhousehold.app.sante

import android.content.Context
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Volume
import java.time.Instant
import java.time.ZoneId

/** Une boisson ou une pesée venue d'une autre app (une balance, une gourde connectée). */
data class Importe(val id: String, val quand: Instant, val valeur: Double)

/**
 * L'échange avec Health Connect, quand on l'active : hydratation (lire et
 * écrire), poids (lire et écrire), taille (lire). Rien d'autre. Le tour
 * de taille n'a pas d'équivalent dans Health Connect : il reste dans
 * MyHousehold.
 */
class EchangeHealthConnect(private val contexte: Context) {

    /** Health Connect est-il installé et utilisable sur ce téléphone ? */
    fun disponible(): Boolean =
        HealthConnectClient.getSdkStatus(contexte) == HealthConnectClient.SDK_AVAILABLE

    private fun client(): HealthConnectClient? =
        if (disponible()) runCatching { HealthConnectClient.getOrCreate(contexte) }.getOrNull() else null

    suspend fun autorise(): Boolean {
        val c = client() ?: return false
        return runCatching { c.permissionController.getGrantedPermissions().containsAll(PERMISSIONS) }.getOrDefault(false)
    }

    suspend fun ecrireBoisson(ml: Int, quand: Instant) {
        val c = client() ?: return
        val zone = ZoneId.systemDefault().rules.getOffset(quand)
        runCatching {
            c.insertRecords(
                listOf(
                    HydrationRecord(
                        startTime = quand,
                        startZoneOffset = zone,
                        endTime = quand.plusSeconds(60),
                        endZoneOffset = zone,
                        volume = Volume.milliliters(ml.toDouble()),
                        metadata = Metadata.manualEntry(),
                    ),
                ),
            )
        }
    }

    suspend fun ecrirePesee(kg: Double, quand: Instant) {
        val c = client() ?: return
        runCatching {
            c.insertRecords(
                listOf(
                    WeightRecord(
                        time = quand,
                        zoneOffset = ZoneId.systemDefault().rules.getOffset(quand),
                        weight = Mass.kilograms(kg),
                        metadata = Metadata.manualEntry(),
                    ),
                ),
            )
        }
    }

    /** Ce que les autres apps ont écrit depuis `depuis` — jamais ce que MyHousehold y a mis lui-même. */
    suspend fun boissons(depuis: Instant): List<Importe> {
        val c = client() ?: return emptyList()
        return runCatching {
            c.readRecords(ReadRecordsRequest(HydrationRecord::class, TimeRangeFilter.after(depuis))).records
                .filter { it.metadata.dataOrigin.packageName != contexte.packageName }
                .map { Importe(it.metadata.id, it.startTime, it.volume.inMilliliters) }
        }.getOrDefault(emptyList())
    }

    suspend fun pesees(depuis: Instant): List<Importe> {
        val c = client() ?: return emptyList()
        return runCatching {
            c.readRecords(ReadRecordsRequest(WeightRecord::class, TimeRangeFilter.after(depuis))).records
                .filter { it.metadata.dataOrigin.packageName != contexte.packageName }
                .map { Importe(it.metadata.id, it.time, it.weight.inKilograms) }
        }.getOrDefault(emptyList())
    }

    /** La taille la plus récente, en centimètres. */
    suspend fun taille(): Int? {
        val c = client() ?: return null
        return runCatching {
            c.readRecords(ReadRecordsRequest(HeightRecord::class, TimeRangeFilter.after(Instant.EPOCH))).records
                .maxByOrNull { it.time }
                ?.let { (it.height.inMeters * 100).toInt() }
        }.getOrNull()
    }

    companion object {
        val PERMISSIONS = setOf(
            HealthPermission.getReadPermission(HydrationRecord::class),
            HealthPermission.getWritePermission(HydrationRecord::class),
            HealthPermission.getReadPermission(WeightRecord::class),
            HealthPermission.getWritePermission(WeightRecord::class),
            HealthPermission.getReadPermission(HeightRecord::class),
        )

        /** Demander les autorisations : Health Connect montre lui-même la liste. */
        fun demande(): ActivityResultContract<Set<String>, Set<String>> =
            PermissionController.createRequestPermissionResultContract()
    }
}
