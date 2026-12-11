package org.myhousehold.app.ui.accueil

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.LocalDate
import org.myhousehold.app.conteneur
import org.myhousehold.app.donnees.OccurrenceAffichee
import org.myhousehold.app.donnees.TacheAffichee
import org.myhousehold.app.ui.commun.CarteFoyer
import org.myhousehold.app.ui.commun.EtatDeLigne
import org.myhousehold.app.ui.commun.Rang
import org.myhousehold.app.ui.theme.nuancier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.unit.sp
import org.myhousehold.app.ui.commun.EnTete
import org.myhousehold.app.ui.commun.EtatVide
import org.myhousehold.app.ui.sante.TuilesSante
import org.myhousehold.app.ui.commun.EtiquettePriorite
import org.myhousehold.app.ui.commun.PastilleDe
import org.myhousehold.app.ui.commun.TitreDeSection
import org.myhousehold.app.ui.commun.rangeesParGroupe
import org.myhousehold.app.ui.commun.enClair
import org.myhousehold.app.ui.commun.heureEnClair
import org.myhousehold.app.ui.commun.jourEnClair
import org.myhousehold.app.ui.reglages.versionProposee
import org.myhousehold.app.ui.theme.couleurAlerte
import org.myhousehold.app.ui.theme.couleurAlerteFond
import org.myhousehold.core.EtatOccurrence
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ButtonDefaults
import org.myhousehold.app.ui.theme.OutlinedButton
import org.myhousehold.app.ui.commun.joursEnClair
import org.myhousehold.app.ui.commun.enClairJourMois
import org.myhousehold.app.ui.taches.Ton
import org.myhousehold.app.ui.taches.etatEnMots
import org.myhousehold.core.RendezVous

/**
 * L'écran qu'on ouvre dix fois par jour. Il répond à deux questions,
 * dans cet ordre : qu'est-ce que je dois faire, puis qu'est-ce qui
 * arrive cette semaine.
 *
 * Les sections vides disparaissent : un accueil qui affiche cinq titres
 * vides donne l'impression d'une app cassée.
 */
@Composable
fun EcranAccueil(
    modele: ModeleAccueil,
    onOuvrirTache: (String) -> Unit,
    onVoirAgenda: () -> Unit,
    onMiseAJour: () -> Unit,
    onPlusDOptions: (type: TypeAjout, titre: String, jour: LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    onOuvrirSante: () -> Unit = {},
    onVoirTaches: () -> Unit = {},
) {
    val etat by modele.etat.collectAsStateWithLifecycle()
    var ajoutOuvert by rememberSaveable { mutableStateOf(false) }
    val miseAJour by LocalContext.current.conteneur.misesAJour.etat.collectAsStateWithLifecycle()

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Pas de photo ici : le volet la montre déjà.
            EnTete(titre = "Accueil", onAjouter = { ajoutOuvert = true }, descriptionAjout = "Ajouter")

            // Une version plus récente existe : un bandeau, pas une fenêtre
            // qui interrompt.
            miseAJour.versionProposee?.let { version ->
                BandeauMiseAJour(version = version.version, onClick = onMiseAJour)
            }

            if (!etat.chargement && etat.toutEstFait && etat.rendezVousDeLaSemaine.isEmpty() && etat.aVenir.isEmpty()) {
                TuilesSante(onOuvrir = onOuvrirSante, modifier = Modifier.padding(horizontal = 16.dp))
                EtatVide(
                    titre = "Tout est fait",
                    explication = "Rien ne vous attend aujourd’hui. Les rendez-vous de la semaine " +
                        "s’afficheront ici dès qu’il y en aura.",
                )
                return@Column
            }

            LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, top = 0.dp, end = 16.dp, bottom = 24.dp),
            ) {
                item(key = "sante") { TuilesSante(onOuvrir = onOuvrirSante) }
                // Les tâches longues d'abord : un jour de travail se note
                // d'ici, sans ouvrir la fiche.
                if (etat.enCours.isNotEmpty()) {
                    item { TitreDeSection("En cours", Modifier.padding(top = 6.dp, bottom = 6.dp), compte = etat.enCours.size) }
                    rangeesParGroupe(etat.enCours, etat.parGroupe, "en-cours", { "longue-" + it.tache.id }, { it.groupe }) { ligne ->
                        CarteEnCours(
                            ligne = ligne,
                            onAvancer = { modele.avancer(ligne) },
                            onOuvrir = { onOuvrirTache(ligne.tache.id) },
                        )
                    }
                }
                if (etat.enRetard.isNotEmpty() || etat.tachesDeFondEnRetard.isNotEmpty()) {
                    item { TitreDeSection("En retard", Modifier.padding(top = 6.dp, bottom = 6.dp), compte = etat.enRetard.size + etat.tachesDeFondEnRetard.size) }

                    // Échéances et tâches de fond, ensemble : rangées par
                    // groupe, elles se mêlent sous le même en-tête.
                    val retards: List<Any> = etat.enRetard + etat.tachesDeFondEnRetard
                    rangeesParGroupe(
                        retards,
                        etat.parGroupe,
                        "retard",
                        { if (it is OccurrenceAffichee) it.occurrence.id else "fond-" + (it as TacheAffichee).tache.id },
                        { if (it is OccurrenceAffichee) it.groupe else (it as TacheAffichee).groupe },
                    ) { element ->
                        when (val ligne = element) {
                            is OccurrenceAffichee -> LigneOccurrence(
                                ligne = ligne,
                                enRetard = true,
                                onCocher = { modele.cocher(ligne.occurrence.id) },
                                onDecocher = { modele.decocher(ligne.occurrence.id) },
                                onOuvrir = { onOuvrirTache(ligne.tache.id) },
                            )
                            is TacheAffichee -> LigneTacheDeFond(
                                ligne = ligne,
                                onFaite = { modele.faireTacheDeFond(ligne.tache.id) },
                                onOuvrir = { onOuvrirTache(ligne.tache.id) },
                            )
                            else -> Unit
                        }
                    }
                }

                item { TitreDeSection("Mes tâches du jour", Modifier.padding(top = 16.dp, bottom = 6.dp), compte = etat.mesTachesDuJour.size) }
                if (etat.mesTachesDuJour.isEmpty()) {
                    item {
                        Text(
                            "Rien pour vous aujourd’hui.",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                rangeesParGroupe(etat.mesTachesDuJour, etat.parGroupe, "jour", { it.occurrence.id }, { it.groupe }) { ligne ->
                    LigneOccurrence(
                        ligne = ligne,
                        enRetard = false,
                        onCocher = { modele.cocher(ligne.occurrence.id) },
                        onDecocher = { modele.decocher(ligne.occurrence.id) },
                        onOuvrir = { onOuvrirTache(ligne.tache.id) },
                    )
                }
                if (etat.recurrentesMasquees > 0) {
                    item(key = "masquees") {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val n = etat.recurrentesMasquees
                            Text(
                                if (n == 1) "1 tâche récurrente aujourd’hui, masquée." else "$n tâches récurrentes aujourd’hui, masquées.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            TextButton(onClick = onVoirTaches) { Text("Voir dans Tâches") }
                        }
                    }
                }

                // Ce qui arrive après aujourd'hui, jusqu'à l'horizon réglé : on
                // peut cocher d'avance.
                if (etat.aVenir.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TitreDeSection("À venir", modifier = Modifier.weight(1f).padding(top = 16.dp, bottom = 6.dp))
                            Text(
                                if (etat.joursAVenir == 1) "1 jour" else "${etat.joursAVenir} jours",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    rangeesParGroupe(etat.aVenir, etat.parGroupe, "venir", { "venir-" + it.occurrence.id }, { it.groupe }) { ligne ->
                        LigneOccurrence(
                            ligne = ligne,
                            enRetard = false,
                            avecLeJour = true,
                            onCocher = { modele.cocher(ligne.occurrence.id) },
                            onDecocher = { modele.decocher(ligne.occurrence.id) },
                            onOuvrir = { onOuvrirTache(ligne.tache.id) },
                        )
                    }
                }

                if (etat.rendezVousDeLaSemaine.isNotEmpty()) {
                    item { TitreDeSection("Rendez-vous de la semaine", Modifier.padding(top = 16.dp, bottom = 6.dp)) }
                    items(etat.rendezVousDeLaSemaine, key = { it.id }) { rendezVous ->
                        LigneRendezVous(rendezVous)
                    }
                    item {
                        TextButton(onClick = onVoirAgenda) { Text("Voir tout l’agenda") }
                    }
                }

                if (etat.aSurveiller.isNotEmpty()) {
                    item { TitreDeSection("À surveiller", Modifier.padding(top = 16.dp, bottom = 6.dp), compte = etat.aSurveiller.size) }
                    rangeesParGroupe(etat.aSurveiller, etat.parGroupe, "surveiller", { "surveiller-" + it.tache.id }, { it.groupe }) { ligne ->
                        LigneTacheDeFond(
                            ligne = ligne,
                            onFaite = { modele.faireTacheDeFond(ligne.tache.id) },
                            onOuvrir = { onOuvrirTache(ligne.tache.id) },
                        )
                    }
                }

                if (etat.pourLesAutres.isNotEmpty()) {
                    item { TitreDeSection("À faire par les autres", Modifier.padding(top = 16.dp, bottom = 6.dp), compte = etat.pourLesAutres.size) }
                    rangeesParGroupe(etat.pourLesAutres, etat.parGroupe, "autres", { "autres-" + it.occurrence.id }, { it.groupe }) { ligne ->
                        LigneOccurrence(
                            ligne = ligne,
                            enRetard = false,
                            cochable = false,
                            onCocher = {},
                            onDecocher = {},
                            onOuvrir = { onOuvrirTache(ligne.tache.id) },
                        )
                    }
                }
            }
        }

    }

    if (ajoutOuvert) {
        FeuilleAjoutRapide(
            onFermer = { ajoutOuvert = false },
            onAjouterTache = modele::ajouterTache,
            onAjouterRendezVous = modele::ajouterRendezVous,
            onPlusDOptions = { type, titre, jour ->
                ajoutOuvert = false
                onPlusDOptions(type, titre, jour)
            },
        )
    }
}

/**
 * Une ligne de tâche. **Cocher se fait depuis la liste**, sans ouvrir de
 * détail : c'est l'action la plus fréquente du foyer, elle doit être la
 * plus rapide.
 */
@Composable
private fun LigneOccurrence(
    ligne: OccurrenceAffichee,
    enRetard: Boolean,
    onCocher: () -> Unit,
    onDecocher: () -> Unit,
    onOuvrir: () -> Unit,
    cochable: Boolean = true,
    avecLeJour: Boolean = false,
) {
    val faite = ligne.occurrence.etat == EtatOccurrence.FAITE

    Rang(etat = if (enRetard && !faite) EtatDeLigne.ROUGE else null, onClick = onOuvrir) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (cochable) {
                Checkbox(
                    checked = faite,
                    onCheckedChange = { coche -> if (coche) onCocher() else onDecocher() },
                )
            } else {
                ligne.assigne?.let {
                    PastilleDe(it, taille = 26)
                    Spacer(Modifier.width(10.dp))
                }
            }

            Column(modifier = Modifier.weight(1f).padding(start = if (cochable) 4.dp else 0.dp)) {
                Text(
                    text = ligne.tache.titre,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (faite) TextDecoration.LineThrough else null,
                    color = if (faite) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                val detail = ligne.enClair(enRetard, avecLeJour)
                if (detail.isNotBlank()) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (enRetard) nuancier().rouge else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            EtiquettePriorite(ligne.tache.priorite)
        }
    }
}

@Composable
private fun LigneTacheDeFond(
    ligne: TacheAffichee,
    onFaite: () -> Unit,
    onOuvrir: () -> Unit,
) {
    val enRetard = ligne.etatDeFond?.etat == org.myhousehold.core.EtatDeFond.EN_RETARD

    Rang(etat = if (enRetard) EtatDeLigne.AMBRE else null, onClick = onOuvrir) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(ligne.tache.titre, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = ligne.enClair(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enRetard) couleurAlerte() else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onFaite) { Text("C’est fait") }
        }
    }
}

/** Une tâche longue sur l'accueil : où elle en est, et « Fait aujourd’hui ». */
@Composable
private fun CarteEnCours(ligne: TacheAffichee, onAvancer: () -> Unit, onOuvrir: () -> Unit) {
    val etat = ligne.etatEnMots()
    val couleur = when (etat?.second) {
        Ton.RETARD -> nuancier().rouge
        Ton.ATTENTION -> nuancier().alerte
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val presse = etat?.second == Ton.RETARD || etat?.second == Ton.ATTENTION
    val detail = listOfNotNull(
        ligne.joursTravailles.size.takeIf { it > 0 }?.let { "${joursEnClair(it)} de travail" },
        if (presse) {
            etat?.first?.replaceFirstChar { it.lowercase() }
        } else {
            org.myhousehold.app.ui.commun.limiteEnClair(ligne.tache.dateLimite, ligne.tache.heure) { it.enClairJourMois() }
        },
    ).joinToString(" · ").replaceFirstChar { it.uppercase() }

    Rang(
        etat = when (etat?.second) {
            Ton.RETARD -> EtatDeLigne.ROUGE
            Ton.ATTENTION -> EtatDeLigne.AMBRE
            else -> null
        },
        onClick = onOuvrir,
    ) {
        Column {
            Text(ligne.tache.titre, style = MaterialTheme.typography.titleMedium)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = couleur)
            OutlinedButton(
                onClick = onAvancer,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    if (ligne.monJour != null) "Fait aujourd’hui · annuler" else "Fait aujourd’hui",
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun LigneRendezVous(rendezVous: RendezVous) {
    val trait = nuancier().accent
    Rang {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.width(76.dp)) {
                Text(
                    text = rendezVous.jourEnClair().uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(rendezVous.heureEnClair(), style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp))
            }
            Spacer(Modifier.size(6.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .drawBehind { drawRect(trait, size = size.copy(width = 3.dp.toPx())) }
                    .padding(start = 12.dp),
            ) {
                Text(rendezVous.titre, style = MaterialTheme.typography.titleMedium)
                rendezVous.lieu?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun BandeauMiseAJour(version: String, onClick: () -> Unit) {
    CarteFoyer(
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 6.dp)
            .clickable(onClick = onClick),
        couleurBordure = MaterialTheme.colorScheme.primary,
        couleurFond = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.Download,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                "Version $version disponible",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f),
            )
            Text(
                "Mettre à jour",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
