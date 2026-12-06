package org.myhousehold.core

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/**
 * L'agenda du téléphone, lié dans les deux sens à celui du foyer.
 *
 * L'app tient sur le téléphone un agenda à elle (« Maison des Dupont »).
 * Ce fichier décide, à partir de ce que contiennent les deux côtés, de ce
 * qu'il faut écrire où. Il ne touche à rien : l'app lit l'agenda du
 * téléphone, appelle [rapprocher], puis applique les gestes rendus. Les
 * cas délicats sont donc ici, testés sans téléphone.
 *
 * Les règles :
 * - le foyer est copié sur le téléphone, tel quel ;
 * - ce qu'on ajoute, change ou supprime dans cet agenda-là revient au
 *   foyer, comme un geste fait dans l'app ;
 * - ce qui ne peut pas se changer depuis le téléphone (une fois d'une
 *   série, un rendez-vous venu d'ailleurs, ou faute de droit) y est remis
 *   comme avant, et on le dit ;
 * - un rendez-vous répété créé sur le téléphone y reste : le foyer ne
 *   sait pas encore porter de répétition ;
 * - beaucoup de suppressions d'un coup attendent qu'on les confirme.
 */

/** Un événement de l'agenda « foyer » du téléphone, tel que l'app l'a lu. */
data class EvenementDuTelephone(
    /** L'identifiant de la ligne côté téléphone. */
    val idTelephone: Long,
    /** Le rendez-vous du foyer qu'il copie ; nul s'il a été créé sur le téléphone. */
    val idFoyer: String?,
    val titre: String,
    val lieu: String? = null,
    val debut: Instant,
    val fin: Instant,
    val journeeEntiere: Boolean = false,
    val prive: Boolean = false,
    /** Une règle de répétition, ou une exception à une série du téléphone. */
    val repete: Boolean = false,
    /** Changé sur le téléphone depuis la dernière synchronisation. */
    val modifie: Boolean = false,
    /** Supprimé sur le téléphone, en attente qu'on en prenne acte. */
    val supprime: Boolean = false,
)

/** Ce qu'on fait des suppressions faites sur le téléphone. */
enum class Suppressions {
    /** Au-delà du seuil d'un coup, elles attendent qu'on les confirme. */
    NORMALES,
    /** Confirmées : elles partent au foyer, toutes. */
    CONFIRMEES,
    /** Refusées : les rendez-vous reviennent sur le téléphone. */
    REFUSEES,
}

sealed interface GesteAgenda {
    /** Écrire le rendez-vous sur le téléphone : par-dessus [idTelephone], ou en l'ajoutant s'il est nul. */
    data class Ecrire(val rendezVous: RendezVous, val idTelephone: Long?) : GesteAgenda

    /** Retirer la ligne du téléphone, sans rien dire au foyer. */
    data class Effacer(val idTelephone: Long) : GesteAgenda

    /** Prendre acte de la ligne telle qu'elle est, sans rien changer d'autre. */
    data class Garder(val idTelephone: Long) : GesteAgenda

    /** Un rendez-vous créé sur le téléphone, pour le foyer ; la ligne prend son identifiant. */
    data class Creer(val rendezVous: RendezVous, val idTelephone: Long) : GesteAgenda

    /** Un rendez-vous du foyer changé sur le téléphone. */
    data class Modifier(val rendezVous: RendezVous, val idTelephone: Long) : GesteAgenda

    /** Un rendez-vous du foyer supprimé sur le téléphone ; [idTelephone] est nul si la ligne a déjà disparu. */
    data class Supprimer(val rendezVous: RendezVous, val idTelephone: Long?) : GesteAgenda
}

enum class SorteDeNote { ENVOYE, RECU, REMIS, REPETE }

data class NoteAgenda(val sorte: SorteDeNote, val texte: String)

data class Rapprochement(
    val gestes: List<GesteAgenda>,
    val notes: List<NoteAgenda>,
    /** Les rendez-vous supprimés sur le téléphone qui attendent une confirmation. */
    val suppressionsEnAttente: List<RendezVous>,
    /** Les rendez-vous du foyer présents sur le téléphone une fois les gestes faits. */
    val surLeTelephone: Set<String>,
)

/** Au-delà, des suppressions faites d'un coup sur le téléphone attendent une confirmation. */
const val SEUIL_DE_SUPPRESSIONS = 3

/**
 * @param foyer les rendez-vous du foyer, tous.
 * @param telephone les lignes de l'agenda du foyer sur le téléphone, supprimées comprises.
 * @param dejaSurLeTelephone les rendez-vous présents sur le téléphone à la fin de la
 *   synchronisation précédente : l'un d'eux qui manque a été supprimé sur le téléphone.
 * @param peutModifier le statut de cette personne permet-il de gérer les rendez-vous ?
 * @param moi la personne qui tient le téléphone : elle participe à ce qu'elle y crée.
 */
fun rapprocher(
    foyer: List<RendezVous>,
    telephone: List<EvenementDuTelephone>,
    dejaSurLeTelephone: Set<String>,
    peutModifier: Boolean,
    moi: String?,
    visibiliteParDefaut: Visibilite,
    suppressions: Suppressions = Suppressions.NORMALES,
    nouvelId: () -> String,
): Rapprochement {
    val parId = foyer.associateBy { it.id }
    val gestes = mutableListOf<GesteAgenda>()
    val notes = mutableListOf<NoteAgenda>()
    val surLeTelephone = mutableSetOf<String>()
    var misAJour = 0

    // Une ligne par rendez-vous : un doublon (copie restée d'une
    // synchronisation interrompue) est retiré.
    val vus = mutableSetOf<String>()
    val lignes = telephone.filter { e ->
        val id = e.idFoyer ?: return@filter true
        if (e.supprime || vus.add(id)) true else {
            gestes += GesteAgenda.Effacer(e.idTelephone)
            false
        }
    }
    val lignesParId = lignes.filter { it.idFoyer != null && !it.supprime }.associateBy { it.idFoyer!! }

    fun remettre(rv: RendezVous, e: EvenementDuTelephone, pourquoi: String) {
        gestes += GesteAgenda.Ecrire(rv, e.idTelephone)
        surLeTelephone += rv.id
        notes += NoteAgenda(SorteDeNote.REMIS, "« ${rv.titre} » $pourquoi Le téléphone a été remis comme avant.")
    }

    fun raisonDeNePasToucher(rv: RendezVous): String? = when {
        rv.importe && rv.origine == "Série du foyer" -> "fait partie d’une série : elle se change sur le site."
        rv.importe -> "vient d’un autre agenda : il ne se change pas ici."
        !peutModifier -> "a été changé sur le téléphone, mais votre statut ne permet pas de changer les rendez-vous."
        else -> null
    }

    // ── Les suppressions faites sur le téléphone ──────────────────────
    val candidates = mutableListOf<Pair<RendezVous, Long?>>()
    for (e in lignes.filter { it.supprime }) {
        val rv = e.idFoyer?.let(parId::get)
        when {
            rv == null -> gestes += GesteAgenda.Effacer(e.idTelephone)
            lignesParId.containsKey(rv.id) -> gestes += GesteAgenda.Effacer(e.idTelephone)
            raisonDeNePasToucher(rv) != null -> {
                gestes += GesteAgenda.Effacer(e.idTelephone)
                gestes += GesteAgenda.Ecrire(rv, null)
                surLeTelephone += rv.id
                notes += NoteAgenda(
                    SorteDeNote.REMIS,
                    "« ${rv.titre} » ${raisonDeNePasToucher(rv)!!.replace("a été changé", "a été supprimé")} Le téléphone a été remis comme avant.",
                )
            }
            else -> candidates += rv to e.idTelephone
        }
    }
    // Une ligne disparue d'elle-même : certains téléphones effacent sans laisser de trace.
    val idsSupprimesMarques = lignes.filter { it.supprime }.mapNotNull { it.idFoyer }.toSet()
    for (id in dejaSurLeTelephone) {
        val rv = parId[id] ?: continue
        if (lignesParId.containsKey(id) || id in idsSupprimesMarques) continue
        if (raisonDeNePasToucher(rv) != null) {
            gestes += GesteAgenda.Ecrire(rv, null)
            surLeTelephone += rv.id
            notes += NoteAgenda(
                SorteDeNote.REMIS,
                "« ${rv.titre} » ${raisonDeNePasToucher(rv)!!.replace("a été changé", "a été supprimé")} Le téléphone a été remis comme avant.",
            )
        } else {
            candidates += rv to null
        }
    }

    val enAttente = mutableListOf<RendezVous>()
    val appliquer = when (suppressions) {
        Suppressions.CONFIRMEES -> true
        Suppressions.REFUSEES -> false
        Suppressions.NORMALES -> candidates.size <= SEUIL_DE_SUPPRESSIONS
    }
    for ((rv, idTelephone) in candidates) {
        when {
            appliquer -> {
                gestes += GesteAgenda.Supprimer(rv, idTelephone)
                notes += NoteAgenda(SorteDeNote.ENVOYE, "« ${rv.titre} » supprimé depuis le téléphone")
            }
            suppressions == Suppressions.REFUSEES -> {
                idTelephone?.let { gestes += GesteAgenda.Effacer(it) }
                gestes += GesteAgenda.Ecrire(rv, null)
                surLeTelephone += rv.id
            }
            // En attente : on ne touche à rien, ni d'un côté ni de l'autre.
            else -> enAttente += rv
        }
    }
    val traites = candidates.map { it.first.id }.toSet() + surLeTelephone

    // ── Les lignes vivantes du téléphone ──────────────────────────────
    for (e in lignes.filter { !it.supprime }) {
        val rv = e.idFoyer?.let(parId::get)
        when {
            // Créé sur le téléphone.
            e.idFoyer == null -> when {
                !e.modifie -> Unit
                e.repete -> {
                    gestes += GesteAgenda.Garder(e.idTelephone)
                    notes += NoteAgenda(
                        SorteDeNote.REPETE,
                        "« ${e.titre} » se répète : les répétitions restent sur le téléphone, sans aller au foyer.",
                    )
                }
                !peutModifier -> {
                    gestes += GesteAgenda.Effacer(e.idTelephone)
                    notes += NoteAgenda(
                        SorteDeNote.REMIS,
                        "« ${e.titre} » n’a pas été ajouté : votre statut ne permet pas de créer de rendez-vous.",
                    )
                }
                else -> {
                    val nouveau = RendezVous(
                        id = nouvelId(),
                        titre = e.titre.ifBlank { "Sans titre" },
                        lieu = e.lieu,
                        debut = e.debut,
                        fin = maxOf(e.debut, e.fin),
                        journeeEntiere = e.journeeEntiere,
                        participants = listOfNotNull(moi),
                        visibilite = if (e.prive) Visibilite.PRIVE else visibiliteParDefaut,
                    )
                    gestes += GesteAgenda.Creer(nouveau, e.idTelephone)
                    surLeTelephone += nouveau.id
                    notes += NoteAgenda(SorteDeNote.ENVOYE, "« ${nouveau.titre} » ajouté depuis le téléphone")
                }
            }
            // Le rendez-vous n'est plus au foyer.
            rv == null -> {
                gestes += GesteAgenda.Effacer(e.idTelephone)
                misAJour++
            }
            e.modifie -> {
                val change = rv.copy(
                    titre = e.titre.ifBlank { rv.titre },
                    lieu = e.lieu,
                    debut = e.debut,
                    fin = maxOf(e.debut, e.fin),
                    journeeEntiere = e.journeeEntiere,
                    // Décocher « privé » sur le téléphone rend le rendez-vous au foyer.
                    visibilite = if (e.prive) Visibilite.PRIVE else Visibilite.FOYER,
                )
                val raison = raisonDeNePasToucher(rv)
                when {
                    change == rv && !e.repete -> {
                        gestes += GesteAgenda.Garder(e.idTelephone)
                        surLeTelephone += rv.id
                    }
                    raison != null -> remettre(rv, e, raison)
                    e.repete -> remettre(rv, e, "ne peut pas se répéter : le foyer ne garde pas les répétitions faites sur le téléphone.")
                    else -> {
                        gestes += GesteAgenda.Modifier(change, e.idTelephone)
                        surLeTelephone += rv.id
                        notes += NoteAgenda(SorteDeNote.ENVOYE, "« ${change.titre} » changé depuis le téléphone")
                    }
                }
            }
            // Pas touché sur le téléphone : le foyer a peut-être changé.
            else -> {
                surLeTelephone += rv.id
                if (rv.id !in traites && !pareil(rv, e)) {
                    gestes += GesteAgenda.Ecrire(rv, e.idTelephone)
                    misAJour++
                }
            }
        }
    }

    // ── Ce que le téléphone n'a pas encore ────────────────────────────
    val enAttenteIds = enAttente.map { it.id }.toSet()
    for (rv in foyer) {
        if (rv.id in lignesParId || rv.id in traites || rv.id in enAttenteIds) continue
        gestes += GesteAgenda.Ecrire(rv, null)
        surLeTelephone += rv.id
        misAJour++
    }

    if (misAJour > 0) {
        notes += NoteAgenda(
            SorteDeNote.RECU,
            if (misAJour == 1) "1 rendez-vous du foyer mis à jour sur le téléphone" else "$misAJour rendez-vous du foyer mis à jour sur le téléphone",
        )
    }
    return Rapprochement(gestes, notes, enAttente, surLeTelephone)
}

/** La ligne du téléphone montre-t-elle déjà ce rendez-vous tel qu'il est ? */
fun pareil(rv: RendezVous, e: EvenementDuTelephone): Boolean =
    rv.titre == e.titre &&
        (rv.lieu ?: "") == (e.lieu ?: "") &&
        rv.debut == e.debut &&
        rv.fin == e.fin &&
        rv.journeeEntiere == e.journeeEntiere &&
        (rv.visibilite == Visibilite.PRIVE) == e.prive &&
        !e.repete

/**
 * Une journée entière, dans le foyer, va de minuit à minuit à l'heure
 * d'ici. Un rendez-vous venu d'un serveur dans un autre fuseau est ramené
 * à cette forme : sans cela, il ne serait jamais « pareil » à sa copie sur
 * le téléphone et s'y réécrirait à chaque passage.
 */
fun normaliserJourneeEntiere(rv: RendezVous, zone: TimeZone): RendezVous {
    if (!rv.journeeEntiere) return rv
    val local = rv.debut.toLocalDateTime(zone)
    val utc = rv.debut.toLocalDateTime(TimeZone.UTC)
    // Minuit d'ici d'abord ; sinon minuit UTC, la façon de ranger des agendas.
    val jour = when {
        local.hour == 0 && local.minute == 0 -> local.date
        utc.hour == 0 && utc.minute == 0 -> utc.date
        else -> local.date
    }
    // En jours entiers : un changement d'heure fait des journées de 23 ou 25 heures.
    val jours = ((rv.fin - rv.debut).inWholeMinutes / 60.0 / 24.0).let { kotlin.math.round(it).toInt() }.coerceAtLeast(1)
    return rv.copy(debut = jour.atStartOfDayIn(zone), fin = jour.plus(DatePeriod(days = jours)).atStartOfDayIn(zone))
}

/** Une durée RFC 5545 (« P1D », « PT1H30M », « P3600S »…), en millisecondes ; une heure si elle est illisible. */
fun dureeRfc5545(texte: String?): Long {
    val uneHeure = 3_600_000L
    val m = Regex("""^P(?:(\d+)W)?(?:(\d+)D)?(?:T?(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?)?$""").find(texte?.trim().orEmpty())
        ?: return uneHeure
    val (semaines, jours, heures, minutes, secondes) = m.destructured
    val total = (semaines.toLongOrNull() ?: 0) * 7 * 86_400_000 + (jours.toLongOrNull() ?: 0) * 86_400_000 +
        (heures.toLongOrNull() ?: 0) * uneHeure + (minutes.toLongOrNull() ?: 0) * 60_000 + (secondes.toLongOrNull() ?: 0) * 1_000
    return if (total > 0) total else uneHeure
}
