package org.myhousehold.app.ui.taches

import org.myhousehold.app.ui.commun.PastilleGroupe

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.myhousehold.app.donnees.TacheAffichee
import org.myhousehold.app.ui.commun.EtatDeLigne
import org.myhousehold.app.ui.commun.Rang
import org.myhousehold.app.ui.commun.TitreDeGroupe
import org.myhousehold.app.ui.commun.couleurDe
import org.myhousehold.app.ui.theme.nuancier
import androidx.compose.ui.draw.alpha
import org.myhousehold.app.ui.commun.EnTete
import org.myhousehold.app.ui.commun.EtatVide
import org.myhousehold.app.ui.commun.EtiquettePriorite
import org.myhousehold.app.ui.commun.TitreDeSection
import org.myhousehold.app.ui.commun.couleurDe
import org.myhousehold.app.ui.commun.enClair
import org.myhousehold.app.ui.commun.enClairApproximatif
import org.myhousehold.app.ui.theme.couleurAlerte
import org.myhousehold.core.Avancement
import org.myhousehold.core.EtatDeFond
import org.myhousehold.core.SorteDeTache
import org.myhousehold.core.EtatLongue
import org.myhousehold.app.ui.commun.enClairCourt
import org.myhousehold.app.ui.commun.enClairJourMois
import org.myhousehold.app.ui.commun.joursEnClair
import androidx.compose.material.icons.filled.Check
import org.myhousehold.app.ui.theme.OutlinedButton
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * Tout est une tâche : récurrente, de fond ou ponctuelle. Le filtre
 * change ce qu'on regarde, pas l'endroit où l'on va — une destination
 * de plus laisserait croire à deux listes.
 */
@Composable
fun EcranTaches(
    modele: ModeleTaches,
    onNouvelleTache: () -> Unit,
    onOuvrirTache: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val etat by modele.etat.collectAsStateWithLifecycle()
    var groupesOuverts by rememberSaveable { mutableStateOf(false) }

    if (groupesOuverts) {
        DialogueGroupesDeTaches(
            groupes = etat.groupes,
            tachesDuGroupe = { id -> etat.parGroupe[id] ?: 0 },
            onEnregistrer = modele::enregistrerGroupe,
            onSupprimer = modele::supprimerGroupe,
            onDeplacer = modele::deplacerGroupe,
            onFermer = { groupesOuverts = false },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            EnTete(titre = "Tâches", onAjouter = onNouvelleTache, descriptionAjout = "Nouvelle tâche")

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FiltreTaches.entries.forEach { filtre ->
                    FilterChip(
                        selected = etat.filtre == filtre,
                        onClick = { modele.filtrer(filtre) },
                        label = { Text(filtre.libelle) },
                    )
                }
            }

            // Les groupes se gèrent depuis leur vue : les créer, les
            // renommer, les ordonner, les supprimer.
            if (etat.filtre == FiltreTaches.GROUPES) {
                TextButton(
                    onClick = { groupesOuverts = true },
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Gérer les groupes", modifier = Modifier.padding(start = 6.dp))
                }
            }

            if (!etat.chargement && etat.taches.isEmpty()) {
                EtatVide(
                    titre = "Aucune tâche",
                    explication = "Créez-en une : récurrente, de fond, ou à faire une seule fois.",
                )
                return@Column
            }

            if (etat.filtre == FiltreTaches.GROUPES) {
                ListeParGroupe(etat, modele, onOuvrirTache)
            } else {
                LazyColumn(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 16.dp, end = 16.dp, bottom = 24.dp,
                    ),
                ) {
                    items(etat.taches, key = { it.tache.id }) { ligne ->
                        LigneTache(ligne, modele, onOuvrirTache)
                    }
                }
            }
        }
    }
}

@Composable
private fun ListeParGroupe(
    etat: EtatTaches,
    modele: ModeleTaches,
    onOuvrirTache: (String) -> Unit,
) {
    val sansGroupe = etat.taches.filter { it.tache.groupeId == null }

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = 16.dp, end = 16.dp, bottom = 24.dp,
        ),
    ) {
        etat.groupes.forEach { groupe ->
            val taches = etat.taches.filter { it.tache.groupeId == groupe.id }
            if (taches.isEmpty()) return@forEach

            item(key = "titre-" + groupe.id) {
                TitreDeGroupe(groupe.nom, couleurDe(groupe.couleur), compte = taches.size)
            }
            items(taches, key = { it.tache.id }) { ligne ->
                LigneTache(ligne, modele, onOuvrirTache)
            }
        }

        if (sansGroupe.isNotEmpty()) {
            item(key = "titre-sans-groupe") { TitreDeGroupe("Sans groupe", nuancier().traitNet, compte = sansGroupe.size) }
            items(sansGroupe, key = { it.tache.id }) { ligne ->
                LigneTache(ligne, modele, onOuvrirTache)
            }
        }
    }
}

@Composable
private fun LigneTache(
    ligne: TacheAffichee,
    modele: ModeleTaches,
    onOuvrir: (String) -> Unit,
) {
    val enRetard = ligne.etatDeFond?.etat == EtatDeFond.EN_RETARD

    val etatEnMots = ligne.etatEnMots()
    Rang(
        etat = when {
            etatEnMots?.second == Ton.RETARD -> EtatDeLigne.ROUGE
            enRetard -> EtatDeLigne.AMBRE
            else -> null
        },
        onClick = { onOuvrir(ligne.tache.id) },
        modifier = Modifier.alpha(if (ligne.tache.active && !ligne.attend) 1f else 0.55f),
    ) {
        val faite = ligne.avancement is Avancement.Faite
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Une tâche longue se fait au bouton « Fait aujourd'hui », plus bas.
            if (ligne.tache.sorte != SorteDeTache.LONGUE) {
                RondDeValidation(
                    faite = faite,
                    actif = ligne.validable,
                    libelle = if (faite) "Annuler : pas encore faite" else "C’est fait",
                    onClick = { modele.basculer(ligne) },
                )
            }
            Column(modifier = Modifier.weight(1f).padding(start = 4.dp)) {
                Text(
                    ligne.tache.titre,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (ligne.tache.active && !faite) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textDecoration = if (faite) TextDecoration.LineThrough else null,
                )
                Text(
                    ligne.enClair(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enRetard) nuancier().alerte else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (ligne.tache.sorte != SorteDeTache.DE_FOND && ligne.tache.sorte != SorteDeTache.LONGUE) {
                    etatEnMots?.let { (texte, ton) -> EtiquetteEtat(texte, ton, Modifier.padding(top = 6.dp)) }
                }
                ligne.groupe?.let { groupe ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        PastilleGroupe(groupe, modifier = Modifier.padding(end = 6.dp), taille = 16.dp)
                        Text(
                            groupe.nom,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            EtiquettePriorite(ligne.tache.priorite)
        }

        if (ligne.tache.sorte == SorteDeTache.LONGUE) LigneLongue(ligne, modele)

        // Une tâche de fond se fait depuis la liste : c'est tout ce
        // qu'on lui demande, et le temps écoulé repart de zéro.
        if (ligne.tache.sorte == SorteDeTache.DE_FOND && ligne.etatDeFond?.etat == EtatDeFond.PAS_COMMENCEE) {
            Text(
                "Commence le ${ligne.tache.debutSerie?.enClairJourMois().orEmpty()}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        } else if (ligne.tache.sorte == SorteDeTache.DE_FOND) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = ligne.etatDeFond?.ecoule?.enClairApproximatif()?.let { "Il y a $it" }
                        ?: "Jamais faite",
                    style = MaterialTheme.typography.headlineMedium,
                )
                TextButton(onClick = { modele.faireTacheDeFond(ligne.tache.id) }) {
                    Text("C’est fait")
                }
            }
        }
    }
}

/** Une tâche de fond ou longue dont le jour de début n'est pas arrivé : grisée. */
private val TacheAffichee.attend: Boolean
    get() = etatDeFond?.etat == EtatDeFond.PAS_COMMENCEE || etatLongue?.etat == EtatLongue.PAS_COMMENCEE

/** Sous une tâche longue : les jours de travail, la dernière fois, et « Fait aujourd'hui ». */
@Composable
private fun LigneLongue(ligne: TacheAffichee, modele: ModeleTaches) {
    val etat = ligne.etatEnMots()
    val ton = etat?.second
    val couleur = when (ton) {
        Ton.RETARD -> nuancier().rouge
        Ton.ATTENTION -> nuancier().alerte
        Ton.NEUTRE -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.primary
    }
    val travail = when {
        ligne.etatLongue?.etat == EtatLongue.PAS_COMMENCEE || ligne.etatLongue?.etat == EtatLongue.TERMINEE -> etat?.first
        ligne.joursTravailles.isEmpty() -> etat?.first
        else -> {
            val dernier = ligne.joursTravailles.last()
            listOfNotNull(
                "${joursEnClair(ligne.joursTravailles.size)} de travail",
                if (ton == Ton.RETARD || ton == Ton.ATTENTION) etat?.first?.replaceFirstChar { it.lowercase() } else dernier.enClairCourt(),
            ).joinToString(" · ")
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            travail.orEmpty(),
            style = MaterialTheme.typography.titleSmall,
            color = couleur,
            modifier = Modifier.weight(1f),
        )
        if (ligne.peutAvancer) {
            OutlinedButton(
                onClick = { modele.avancer(ligne) },
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            ) {
                if (ligne.monJour != null) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Text(
                    "Fait aujourd’hui",
                    modifier = Modifier.padding(start = if (ligne.monJour != null) 6.dp else 0.dp),
                )
            }
        }
    }
}
