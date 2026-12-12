package org.myhousehold.app.ui.agenda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant
import org.json.JSONObject
import org.myhousehold.app.agenda.ouvrirALOrigine
import org.myhousehold.app.agenda.peutOuvrirALOrigine
import org.myhousehold.app.donnees.DepotFoyer
import org.myhousehold.app.donnees.Synchronisation
import org.myhousehold.app.ui.commun.CarteFoyer
import org.myhousehold.app.ui.commun.TitreDeSection
import org.myhousehold.app.ui.commun.dansLaZone
import org.myhousehold.app.ui.commun.enClair
import org.myhousehold.app.ui.commun.enClairAvecJour
import org.myhousehold.core.RendezVous
import org.myhousehold.core.RendezVousImporte
import org.myhousehold.core.Visibilite

/** L'agenda d'où vient un rendez-vous importé. */
data class AgendaDOrigine(
    val fournisseur: String,
    val nom: String,
    /** L'adresse du compte : seulement pour son propriétaire. */
    val compte: String?,
    val proprietaire: String,
    val synchroniseLe: Instant?,
)

data class EtatRendezVousImporte(
    val local: RendezVous? = null,
    val description: String? = null,
    val rrule: String? = null,
    /** « Camille (oui) », « Sam (peut-être) ». */
    val participants: List<String> = emptyList(),
    val agenda: AgendaDOrigine? = null,
    val charge: Boolean = false,
    val erreur: String? = null,
)

/**
 * Un rendez-vous venu d'un agenda externe, en détail : ce que le
 * téléphone sait déjà, puis ce que le serveur ajoute (description,
 * répétition, agenda d'origine). Hors ligne, l'essentiel reste lisible.
 */
class ModeleRendezVousImporte(
    private val depot: DepotFoyer,
    private val synchro: Synchronisation,
    private val id: String,
) : ViewModel() {
    private val _etat = MutableStateFlow(EtatRendezVousImporte())
    val etat: StateFlow<EtatRendezVousImporte> = _etat.asStateFlow()

    init {
        viewModelScope.launch {
            _etat.value = _etat.value.copy(local = depot.rendezVousParId(id))
            // Une fois d'une série porte « id@début » : le serveur connaît la série.
            val reponse = try {
                synchro.direct("GET", "/appointments/${id.substringBefore('@')}")
            } catch (e: IOException) {
                null
            }
            _etat.value = when {
                reponse == null -> _etat.value.copy(charge = true, erreur = "Le serveur ne répond pas : la description et l’agenda d’origine viendront avec lui.")
                !reponse.reussie -> _etat.value.copy(charge = true, erreur = "Le serveur n’a pas pu montrer ce rendez-vous.")
                else -> lire(reponse.objet())
            }
        }
    }

    private fun lire(r: JSONObject): EtatRendezVousImporte {
        val reponses = mapOf("ACCEPTED" to "oui", "DECLINED" to "non", "TENTATIVE" to "peut-être")
        val participants = r.optJSONArray("attendees")?.let { a ->
            (0 until a.length()).mapNotNull { i ->
                a.optJSONObject(i)?.let { p ->
                    val prenom = p.optString("firstName")
                    reponses[p.optString("response")]?.let { "$prenom ($it)" } ?: prenom
                }
            }
        }.orEmpty()
        val agenda = r.optJSONObject("calendar")?.let { c ->
            AgendaDOrigine(
                fournisseur = when (c.optString("provider")) {
                    "GOOGLE" -> "Google Agenda"
                    "CALDAV" -> "CalDAV"
                    else -> "Adresse iCal"
                },
                nom = c.optString("name"),
                compte = c.texteOuNul("accountLabel"),
                proprietaire = c.optJSONObject("owner")?.optString("firstName").orEmpty(),
                synchroniseLe = c.texteOuNul("lastSyncAt")?.let { runCatching { Instant.parse(it) }.getOrNull() },
            )
        }
        // Le serveur peut savoir d'où il vient avant la prochaine synchronisation.
        val calendrier = r.optJSONObject("calendar")
        val local = _etat.value.local?.let { l ->
            l.copy(
                uidOrigine = calendrier?.texteOuNul("eventUid") ?: l.uidOrigine,
                lienOrigine = calendrier?.texteOuNul("eventUrl")
                    ?.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: l.lienOrigine,
            )
        }
        return _etat.value.copy(
            local = local,
            description = r.texteOuNul("description")?.let(RendezVousImporte::texteSeul)?.ifBlank { null },
            rrule = r.texteOuNul("rrule"),
            participants = participants,
            agenda = agenda,
            charge = true,
        )
    }

    companion object {
        fun fabrique(depot: DepotFoyer, synchro: Synchronisation, id: String): ViewModelProvider.Factory =
            viewModelFactory { initializer { ModeleRendezVousImporte(depot, synchro, id) } }
    }
}

private fun JSONObject.texteOuNul(cle: String): String? = if (isNull(cle)) null else optString(cle).ifBlank { null }

/** « Mardi 16 décembre, 14 h 00 – 15 h 30 », ou sur plusieurs jours, ou toute la journée. */
private fun RendezVous.quandEnClair(): String {
    val d = debut.dansLaZone()
    // Une journée entière finit à minuit le lendemain : le dernier jour est la veille.
    val f = Instant.fromEpochMilliseconds(fin.toEpochMilliseconds() - if (journeeEntiere) 1 else 0).dansLaZone()
    val majuscule = { t: String -> t.replaceFirstChar { it.uppercase() } }
    return if (journeeEntiere) {
        if (d.date == f.date) "${majuscule(d.date.enClairAvecJour())}, toute la journée"
        else "Du ${d.date.enClairAvecJour()} au ${f.date.enClairAvecJour()}, toute la journée"
    } else if (d.date == f.date) {
        "${majuscule(d.date.enClairAvecJour())}, ${d.time.enClair()} – ${f.time.enClair()}"
    } else {
        "Du ${d.date.enClairAvecJour()} à ${d.time.enClair()} au ${f.date.enClairAvecJour()} à ${f.time.enClair()}"
    }
}

/**
 * Un rendez-vous importé se lit, il ne se modifie pas ici : la prochaine
 * synchronisation effacerait le changement. On dit où le modifier.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranRendezVousImporte(modele: ModeleRendezVousImporte, onFerme: () -> Unit, modifier: Modifier = Modifier) {
    val etat by modele.etat.collectAsStateWithLifecycle()
    val r = etat.local

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(r?.titre ?: "Rendez-vous importé") },
            navigationIcon = {
                IconButton(onClick = onFerme) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour") }
            },
        )
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (r == null) {
                Text("Ce rendez-vous n’est plus dans l’agenda.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                return@Column
            }
            val duree = if (r.journeeEntiere) null else RendezVousImporte.dureeEnClair((r.fin - r.debut).inWholeMinutes)
            Ligne(Icons.Outlined.CalendarMonth) {
                Text(r.quandEnClair(), style = MaterialTheme.typography.titleMedium)
                duree?.let { Discret("Durée : $it") }
                etat.rrule?.let { Discret(RendezVousImporte.repetitionEnClair(it)) }
            }
            r.lieu?.let { lieu -> Ligne(Icons.Outlined.Place) { Text(lieu, style = MaterialTheme.typography.bodyLarge) } }
            if (etat.participants.isNotEmpty()) {
                Ligne(Icons.Outlined.Group) {
                    Discret("Avec")
                    Text(etat.participants.joinToString(", "), style = MaterialTheme.typography.bodyLarge)
                }
            }
            etat.description?.let { description ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TitreDeSection("Description")
                    Description(description)
                }
            }
            CarteFoyer(couleurFond = MaterialTheme.colorScheme.surfaceVariant, couleurBordure = MaterialTheme.colorScheme.outlineVariant) {
                Ligne(Icons.Outlined.Sync) {
                    val a = etat.agenda
                    if (a != null) {
                        Text("${a.fournisseur} · ${a.nom}", style = MaterialTheme.typography.titleSmall)
                        Discret(
                            "Agenda de ${a.proprietaire}" + (a.compte?.let { " ($it)" } ?: "") +
                                if (r.visibilite == Visibilite.PRIVE) " · privé" else "",
                        )
                        a.synchroniseLe?.let { s ->
                            val l = s.dansLaZone()
                            Discret("Synchronisé le ${l.date.enClairAvecJour()} à ${l.time.enClair()}")
                        }
                    } else {
                        Text("Importé d’un agenda externe", style = MaterialTheme.typography.titleSmall)
                    }
                    Discret("Lecture seule : pour le changer, modifiez-le dans cet agenda.")
                }
            }
            if (peutOuvrirALOrigine(r)) {
                val contexte = LocalContext.current
                Button(onClick = { ouvrirALOrigine(contexte, r) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  Ouvrir dans " + (etat.agenda?.fournisseur ?: "son agenda"))
                }
            }
            etat.erreur?.let { Discret(it) }
        }
    }
}

@Composable
private fun Ligne(icone: ImageVector, contenu: @Composable () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Icon(icone, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { contenu() }
    }
}

@Composable
private fun Discret(texte: String) {
    Text(texte, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Du texte, jamais du HTML : seuls les liens http(s) deviennent cliquables. */
@Composable
private fun Description(texte: String) {
    val style = TextLinkStyles(SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.Medium))
    val annote = buildAnnotatedString {
        RendezVousImporte.morceaux(texte).forEach { m ->
            if (m.lien) withLink(LinkAnnotation.Url(m.texte, style)) { append(m.texte) } else append(m.texte)
        }
    }
    Text(annote, style = MaterialTheme.typography.bodyLarge)
}
