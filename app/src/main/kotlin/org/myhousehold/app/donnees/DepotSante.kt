package org.myhousehold.app.donnees

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import org.json.JSONArray
import org.json.JSONObject
import org.myhousehold.app.sante.EchangeHealthConnect
import org.myhousehold.core.Boisson
import org.myhousehold.core.MesureTaille
import org.myhousehold.core.Pesee
import org.myhousehold.core.RappelSport
import org.myhousehold.core.ReglagesSante
import org.myhousehold.core.Repere
import org.myhousehold.core.Rythme
import org.myhousehold.core.Sexe
import java.util.UUID

/** Ce que les adultes qui suivent un enfant en voient — su par l'enfant lui-même. */
data class SuiviSante(val noms: List<String>, val boire: Boolean, val sport: Boolean, val poids: Boolean)

/**
 * Le plugin Santé, côté téléphone. Comme le reste, il vit d'abord dans la
 * base locale et marche sans serveur ; lié à un serveur, chaque geste part
 * aussi par la file d'envoi. On n'y garde que ses propres données : ce que
 * les autres partagent se lit en direct, jamais recopié ici.
 */
class DepotSante(
    contexte: Context,
    private val base: BaseLocale,
    private val file: FileDEnvoi,
) {
    private val prefs = contexte.getSharedPreferences("sante", Context.MODE_PRIVATE)
    val healthConnect = EchangeHealthConnect(contexte)

    val actif: Flow<Boolean> = base.foyers().flux().map { f ->
        f?.plugins?.split(",")?.any { it.trim() == PLUGIN } == true
    }

    private val _reglages = MutableStateFlow(lireReglages())
    val reglages: StateFlow<ReglagesSante> = _reglages.asStateFlow()

    private val _tailles = MutableStateFlow(lireTailles())
    /** Le suivi de taille : mes mesures, de la plus ancienne à la plus récente. */
    val tailles: StateFlow<List<MesureTaille>> = _tailles.asStateFlow()

    private val _suivi = MutableStateFlow(lireSuivi())
    val suivi: StateFlow<SuiviSante?> = _suivi.asStateFlow()

    /** Les huit derniers jours suffisent aux écrans : aujourd'hui et la semaine. */
    fun boissons(): Flow<List<Boisson>> =
        base.sante().boissons(Clock.System.now().toEpochMilliseconds() - 8 * JOUR_MS).map { l -> l.map { it.versDomaine() } }

    val pesees: Flow<List<Pesee>> = base.sante().pesees().map { l -> l.map { it.versDomaine() } }

    val rappels: Flow<List<RappelSport>> = base.sante().rappels().map { l -> l.map { it.versDomaine() } }

    suspend fun boissonsDepuis(depuis: Instant): List<Boisson> =
        base.sante().boissonsDepuis(depuis.toEpochMilliseconds()).map { it.versDomaine() }

    suspend fun tousLesRappels(): List<RappelSport> = base.sante().tousLesRappels().map { it.versDomaine() }

    // ── Boire ──────────────────────────────────────────────────────

    suspend fun boire(ml: Int, quand: Instant = Clock.System.now(), id: String? = null, versHealthConnect: Boolean = true) {
        if (ml !in 10..3000) return
        val vraiId = id ?: nouvelId()
        if (base.sante().boisson(vraiId) != null) return
        base.sante().enregistrerBoisson(SanteBoissonEntite(vraiId, quand.toEpochMilliseconds(), ml))
        file.appel("POST", "/sante/drinks", JSONObject().put("id", vraiId).put("at", quand.toString()).put("ml", ml))
        if (versHealthConnect && reglages.value.healthConnect) {
            healthConnect.ecrireBoisson(ml, java.time.Instant.ofEpochMilli(quand.toEpochMilliseconds()))
        }
    }

    suspend fun retirerBoisson(id: String) {
        val b = base.sante().boisson(id) ?: return
        base.sante().enregistrerBoisson(b.copy(supprimeLe = Clock.System.now().toEpochMilliseconds()))
        file.appel("DELETE", "/sante/drinks/$id")
    }

    // ── Poids ──────────────────────────────────────────────────────

    suspend fun peser(
        kg: Double,
        tourDeTaille: Double?,
        quand: Instant = Clock.System.now(),
        source: String = "MANUEL",
        id: String? = null,
    ) {
        if (kg !in 2.0..400.0) return
        val vraiId = id ?: nouvelId()
        if (base.sante().pesee(vraiId) != null) return
        val tour = tourDeTaille?.takeIf { it in 30.0..250.0 }
        base.sante().enregistrerPesee(SantePeseeEntite(vraiId, quand.toEpochMilliseconds(), kg, tour, source))
        file.appel(
            "POST", "/sante/weighings",
            JSONObject().put("id", vraiId).put("at", quand.toString()).put("kg", kg).put("source", source)
                .put("waistCm", tour ?: JSONObject.NULL),
        )
        if (source == "MANUEL" && reglages.value.healthConnect) {
            healthConnect.ecrirePesee(kg, java.time.Instant.ofEpochMilli(quand.toEpochMilliseconds()))
        }
    }

    suspend fun retirerPesee(id: String) {
        val p = base.sante().pesee(id) ?: return
        base.sante().enregistrerPesee(p.copy(supprimeLe = Clock.System.now().toEpochMilliseconds()))
        file.appel("DELETE", "/sante/weighings/$id")
    }

    // ── Taille ─────────────────────────────────────────────────────

    /** Une mesure ; la plus récente devient la taille du compte, celle de l'IMC. */
    suspend fun mesurer(cm: Double, quand: Instant = Clock.System.now()) {
        if (cm !in 30.0..250.0) return
        val id = nouvelId()
        retenirTailles((_tailles.value + MesureTaille(id, quand, cm)).sortedBy { it.quand })
        file.appel("POST", "/sante/heights", JSONObject().put("id", id).put("at", quand.toString()).put("cm", cm))
    }

    suspend fun retirerMesure(id: String) {
        if (_tailles.value.none { it.id == id }) return
        retenirTailles(_tailles.value.filterNot { it.id == id })
        file.appel("DELETE", "/sante/heights/$id")
    }

    private fun retenirTailles(l: List<MesureTaille>, suivreLaDerniere: Boolean = true) {
        _tailles.value = l
        val json = JSONArray(l.map { JSONObject().put("id", it.id).put("at", it.quand.toString()).put("cm", it.cm) })
        prefs.edit().putString(CLE_TAILLES, json.toString()).apply()
        // Le serveur en fait autant de son côté : pas besoin de renvoyer le profil.
        if (suivreLaDerniere) {
            l.maxByOrNull { it.quand }?.let { d -> retenirReglages(_reglages.value.copy(tailleCm = Math.round(d.cm).toInt())) }
        }
    }

    private fun lireTailles(): List<MesureTaille> = prefs.getString(CLE_TAILLES, null)?.let { t ->
        runCatching { taillesDepuis(JSONArray(t)) }.getOrNull()
    } ?: emptyList()

    // ── Rappels de sport ───────────────────────────────────────────

    suspend fun enregistrerRappel(r: RappelSport): String {
        val id = r.id.ifBlank { nouvelId() }
        val position = if (r.id.isBlank()) base.sante().tousLesRappels().size else r.position
        val heures = if (r.memeHeure) List(7) { r.heures.firstOrNull { h -> h.isNotBlank() } ?: "18:30" } else r.heures
        val entite = SanteRappelEntite(
            id = id,
            nom = r.nom.trim(),
            jours = r.jours and 0x7F,
            heures = heures.joinToString(","),
            memeHeure = r.memeHeure,
            actif = r.actif,
            position = position,
            modifieLe = Clock.System.now().toEpochMilliseconds(),
        )
        base.sante().enregistrerRappel(entite)
        file.enregistrer("/sante/reminders/$id", "/sante/reminders", id, entite.versServeur())
        return id
    }

    suspend fun basculerRappel(id: String, actif: Boolean) {
        val r = base.sante().rappel(id) ?: return
        enregistrerRappel(r.versDomaine().copy(actif = actif))
    }

    suspend fun supprimerRappel(id: String) {
        val r = base.sante().rappel(id) ?: return
        base.sante().enregistrerRappel(r.copy(supprimeLe = Clock.System.now().toEpochMilliseconds()))
        file.appel("DELETE", "/sante/reminders/$id")
    }

    // ── Réglages ───────────────────────────────────────────────────

    suspend fun changer(transformer: (ReglagesSante) -> ReglagesSante) {
        val nouveaux = transformer(_reglages.value)
        if (nouveaux == _reglages.value) return
        retenirReglages(nouveaux)
        file.appel("PATCH", "/sante/profile", nouveaux.versServeur())
    }

    /**
     * Le sexe et la taille du compte, choisis dans Mon profil : ils
     * partent par PATCH /users/me, et Santé les lit pour l'IMC.
     */
    suspend fun changerCompte(sexe: Sexe?, tailleCm: Int?) {
        val actuels = _reglages.value
        if (actuels.sexe == sexe && actuels.tailleCm == tailleCm) return
        // Sans sexe ni taille, plus de suivi de taille possible.
        val suivi = actuels.suiviTaille && sexe != null && tailleCm != null
        retenirReglages(actuels.copy(sexe = sexe, tailleCm = tailleCm, suiviTaille = suivi))
        file.appel("PATCH", "/users/me", JSONObject().put("sex", sexe?.name.ouNul()).put("heightCm", tailleCm.ouNul()))
    }

    /** Health Connect est propre à ce téléphone : il ne part pas au serveur. */
    fun choisirHealthConnect(oui: Boolean) = retenirReglages(_reglages.value.copy(healthConnect = oui))

    /**
     * Ce que les autres apps ont écrit dans Health Connect depuis la
     * dernière fois : boissons, pesées, et la taille si on ne l'a pas.
     */
    suspend fun importerDeHealthConnect() {
        if (!reglages.value.healthConnect || !healthConnect.autorise()) return
        val maintenant = Clock.System.now()
        val depuis = Instant.fromEpochMilliseconds(
            prefs.getLong(CLE_HC_LU, maintenant.toEpochMilliseconds() - 2 * JOUR_MS),
        )
        val debut = java.time.Instant.ofEpochMilli(depuis.toEpochMilliseconds())
        healthConnect.boissons(debut).forEach { b ->
            boire(b.valeur.toInt(), Instant.fromEpochMilliseconds(b.quand.toEpochMilli()), idDe(b.id), versHealthConnect = false)
        }
        healthConnect.pesees(debut).forEach { p ->
            peser(p.valeur, null, Instant.fromEpochMilliseconds(p.quand.toEpochMilli()), "HEALTH_CONNECT", idDe(p.id))
        }
        if (reglages.value.tailleCm == null) {
            healthConnect.taille()?.takeIf { it in 50..250 }?.let { t -> changer { it.copy(tailleCm = t) } }
        }
        prefs.edit().putLong(CLE_HC_LU, maintenant.toEpochMilliseconds()).apply()
    }

    /** Le même enregistrement Health Connect donne toujours le même identifiant : pas de doublon. */
    private fun idDe(idHealthConnect: String): String = UUID.nameUUIDFromBytes("hc:$idHealthConnect".toByteArray()).toString()

    // ── Ce que le serveur rend ─────────────────────────────────────

    /** Le serveur fait foi pour ses données ; Health Connect reste le choix de ce téléphone. */
    suspend fun remplacerDepuisLeServeur(
        profil: JSONObject,
        boissons: List<JSONObject>,
        pesees: List<JSONObject>,
        rappels: List<JSONObject>,
        tailles: JSONArray? = null,
    ) {
        val s = base.sante()
        s.viderBoissons()
        s.boissons(boissons.mapNotNull { b -> runCatching { SanteBoissonEntite(b.getString("id"), Instant.parse(b.getString("at")).toEpochMilliseconds(), b.getInt("ml")) }.getOrNull() })
        s.viderPesees()
        s.pesees(
            pesees.mapNotNull { p ->
                runCatching {
                    SantePeseeEntite(
                        p.getString("id"),
                        Instant.parse(p.getString("at")).toEpochMilliseconds(),
                        p.getDouble("kg"),
                        if (p.isNull("waistCm")) null else p.optDouble("waistCm"),
                        p.optString("source", "MANUEL"),
                    )
                }.getOrNull()
            },
        )
        s.viderRappels()
        val maintenant = Clock.System.now().toEpochMilliseconds()
        s.rappels(
            rappels.mapNotNull { r ->
                runCatching {
                    val t = r.getJSONArray("times")
                    SanteRappelEntite(
                        id = r.getString("id"),
                        nom = r.getString("name"),
                        jours = r.getInt("days"),
                        heures = (0 until t.length()).joinToString(",") { t.getString(it) },
                        memeHeure = r.optBoolean("sameTime", true),
                        actif = r.optBoolean("active", true),
                        position = r.optInt("position"),
                        modifieLe = maintenant,
                    )
                }.getOrNull()
            },
        )
        retenirReglages(reglagesDuServeur(profil, _reglages.value.healthConnect))
        // La taille du compte vient du profil : les mesures ne la recalculent pas ici.
        tailles?.let { retenirTailles(taillesDepuis(it).sortedBy { m -> m.quand }, suivreLaDerniere = false) }
        val suivi = profil.optJSONObject("followedBy")?.let { f ->
            val noms = f.optJSONArray("followers") ?: JSONArray()
            SuiviSante(
                noms = (0 until noms.length()).map { noms.getJSONObject(it).optString("firstName") },
                boire = f.optBoolean("drinks"),
                sport = f.optBoolean("sport"),
                poids = f.optBoolean("weight"),
            )
        }
        _suivi.value = suivi
        prefs.edit().putString(CLE_SUIVI, suivi?.let { versJson(it).toString() }).apply()
    }

    // ── État propre au téléphone : rappels déjà partis, reportés, sautés ──

    var dernierRappelEau: Long
        get() = prefs.getLong("dernierRappelEau", 0)
        set(v) = prefs.edit().putLong("dernierRappelEau", v).apply()

    var sportTraiteJusqua: Long
        get() = prefs.getLong("sportTraiteJusqua", 0)
        set(v) = prefs.edit().putLong("sportTraiteJusqua", v).apply()

    /** « Dans 30 min » : rappel → quand il sonne à nouveau. */
    var reports: Map<String, Long>
        get() = lireCarte("reports").mapValues { it.value.toLong() }
        set(v) = ecrireCarte("reports", v.mapValues { it.value.toString() })

    /** « Pas aujourd'hui » : rappel → le jour sauté. */
    var sautes: Map<String, LocalDate>
        get() = lireCarte("sautes").mapNotNull { (k, v) -> runCatching { LocalDate.parse(v) }.getOrNull()?.let { k to it } }.toMap()
        set(v) = ecrireCarte("sautes", v.mapValues { it.value.toString() })

    private fun lireCarte(cle: String): Map<String, String> =
        prefs.getString(cle, null)?.let { t -> runCatching { JSONObject(t).let { o -> o.keys().asSequence().associateWith { o.getString(it) } } }.getOrNull() }
            ?: emptyMap()

    private fun ecrireCarte(cle: String, carte: Map<String, String>) =
        prefs.edit().putString(cle, JSONObject(carte).toString()).apply()

    // ── Lecture et écriture ────────────────────────────────────────

    private fun retenirReglages(r: ReglagesSante) {
        _reglages.value = r
        // Ce que le serveur calcule ou garde dans le compte reste ici, sans repartir par /sante/profile.
        val local = r.versServeur().put("healthConnect", r.healthConnect)
            .put("sex", r.sexe?.name.ouNul()).put("age", r.age.ouNul()).put("minor", r.mineur)
        prefs.edit().putString(CLE_REGLAGES, local.toString()).apply()
    }

    private fun lireReglages(): ReglagesSante =
        prefs.getString(CLE_REGLAGES, null)?.let { t ->
            runCatching { JSONObject(t).let { reglagesDuServeur(it, it.optBoolean("healthConnect")) } }.getOrNull()
        } ?: ReglagesSante()

    private fun lireSuivi(): SuiviSante? = prefs.getString(CLE_SUIVI, null)?.let { t ->
        runCatching {
            val o = JSONObject(t)
            val n = o.getJSONArray("noms")
            SuiviSante((0 until n.length()).map { n.getString(it) }, o.getBoolean("boire"), o.getBoolean("sport"), o.getBoolean("poids"))
        }.getOrNull()
    }

    private fun versJson(s: SuiviSante) =
        JSONObject().put("noms", JSONArray(s.noms)).put("boire", s.boire).put("sport", s.sport).put("poids", s.poids)

    private fun nouvelId(): String = UUID.randomUUID().toString()

    companion object {
        const val PLUGIN = "sante"
        private const val JOUR_MS = 86_400_000L
        private const val CLE_REGLAGES = "reglages"
        private const val CLE_SUIVI = "suivi"
        private const val CLE_TAILLES = "tailles"
        private const val CLE_HC_LU = "healthConnectLuJusqua"

        fun taillesDepuis(a: JSONArray): List<MesureTaille> = (0 until a.length()).mapNotNull { i ->
            runCatching {
                val o = a.getJSONObject(i)
                MesureTaille(o.getString("id"), Instant.parse(o.getString("at")), o.getDouble("cm"))
            }.getOrNull()
        }

        fun reglagesDuServeur(o: JSONObject, healthConnect: Boolean) = ReglagesSante(
            repere = o.optString("waterReference").takeIf { !o.isNull("waterReference") }?.let { r -> Repere.entries.firstOrNull { it.name == r } },
            objectifMl = if (o.isNull("waterGoalMl") || !o.has("waterGoalMl")) null else o.optInt("waterGoalMl"),
            bonusSport = o.optBoolean("sportBoost", true),
            rappelsEau = o.optBoolean("waterReminders", false),
            debut = o.optInt("dayStart", 480),
            fin = o.optInt("dayEnd", 1260),
            ecart = o.optInt("reminderEvery", 90),
            tailleCm = if (o.isNull("heightCm") || !o.has("heightCm")) null else o.optInt("heightCm"),
            poidsVise = if (o.isNull("targetKg") || !o.has("targetKg")) null else o.optDouble("targetKg"),
            rythme = Rythme.entries.firstOrNull { it.name == o.optString("pace") } ?: Rythme.DOUX,
            sportif = o.optBoolean("sporty", false),
            partageBoire = o.optBoolean("shareDrinks", false),
            partagePoids = o.optBoolean("shareWeight", false),
            partageSport = o.optBoolean("shareSport", false),
            healthConnect = healthConnect,
            sexe = o.optString("sex").takeIf { !o.isNull("sex") }?.let { x -> Sexe.entries.firstOrNull { it.name == x } },
            suiviTaille = o.optBoolean("heightTracking", false),
            age = if (o.isNull("age") || !o.has("age")) null else o.optInt("age"),
            mineur = o.optBoolean("minor", false),
        )
    }
}

private fun Any?.ouNul(): Any = this ?: JSONObject.NULL

/** Les réglages tels que le serveur les attend (PATCH /sante/profile). */
fun ReglagesSante.versServeur(): JSONObject = JSONObject()
    .put("waterReference", repere?.name.ouNul())
    .put("waterGoalMl", objectifMl.ouNul())
    .put("sportBoost", bonusSport)
    .put("waterReminders", rappelsEau)
    .put("dayStart", debut)
    .put("dayEnd", fin)
    .put("reminderEvery", ecart)
    .put("heightCm", tailleCm.ouNul())
    .put("targetKg", poidsVise.ouNul())
    .put("pace", rythme.name)
    .put("sporty", sportif)
    .put("shareDrinks", partageBoire)
    .put("shareWeight", partagePoids)
    .put("shareSport", partageSport)
    .put("heightTracking", suiviTaille)

fun SanteBoissonEntite.versDomaine() = Boisson(id, Instant.fromEpochMilliseconds(quand), ml)

fun SantePeseeEntite.versDomaine() = Pesee(id, Instant.fromEpochMilliseconds(quand), kg, tourDeTaille, source)

fun SanteRappelEntite.versDomaine() = RappelSport(
    id = id,
    nom = nom,
    jours = jours,
    heures = heures.split(",").map { it.trim() }.let { l -> if (l.size == 7) l else List(7) { l.firstOrNull() ?: "18:30" } },
    memeHeure = memeHeure,
    actif = actif,
    position = position,
)

fun SanteRappelEntite.versServeur(): JSONObject = JSONObject()
    .put("name", nom)
    .put("days", jours)
    .put("times", JSONArray(heures.split(",")))
    .put("sameTime", memeHeure)
    .put("active", actif)
    .put("position", position)
