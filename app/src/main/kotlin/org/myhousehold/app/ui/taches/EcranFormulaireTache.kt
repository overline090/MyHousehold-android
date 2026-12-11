package org.myhousehold.app.ui.taches

import org.myhousehold.app.ui.theme.ChoixEnPuces
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.layout.size
import org.myhousehold.app.ui.theme.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.LocalTime
import kotlinx.datetime.todayIn
import org.myhousehold.app.ui.commun.CarteFoyer
import org.myhousehold.app.ui.commun.ChampDate
import org.myhousehold.app.ui.commun.TitreDeSection
import org.myhousehold.app.ui.commun.enClair
import org.myhousehold.app.ui.commun.enClairCourt
import org.myhousehold.core.Priorite
import org.myhousehold.core.Repetition
import org.myhousehold.core.SorteDeTache
import org.myhousehold.core.casesVersSymboles
import com.mohamedrejeb.richeditor.model.rememberRichTextState
import androidx.compose.runtime.saveable.rememberSaveable

private val SORTES = listOf(
    SorteDeTache.RECURRENTE to "Récurrente",
    SorteDeTache.DE_FOND to "De fond",
    SorteDeTache.PONCTUELLE to "Ponctuelle",
    SorteDeTache.LONGUE to "Longue",
)

private val JOURS_COURTS = listOf(
    DayOfWeek.MONDAY to "L", DayOfWeek.TUESDAY to "M", DayOfWeek.WEDNESDAY to "M",
    DayOfWeek.THURSDAY to "J", DayOfWeek.FRIDAY to "V", DayOfWeek.SATURDAY to "S",
    DayOfWeek.SUNDAY to "D",
)

/**
 * Le formulaire difficile du projet. Le **type** vient d'abord : c'est
 * lui qui décide de la suite, et une tâche de fond n'a rien à faire
 * d'une heure d'échéance.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranFormulaireTache(
    modele: ModeleFormulaireTache,
    onFerme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val etat by modele.etat.collectAsStateWithLifecycle()
    val zone = TimeZone.currentSystemDefault()

    LaunchedEffect(etat.enregistree) {
        if (etat.enregistree) onFerme()
    }

    // Les détails vivent dans l'éditeur ; on y verse ceux de la tâche dès
    // qu'elle est chargée, une seule fois.
    val etatDetails = rememberRichTextState()
    var detailsCharges by rememberSaveable { mutableStateOf(false) }
    var nouveauGroupe by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(etat.chargee) {
        if (etat.chargee && !detailsCharges) {
            etat.description?.let { etatDetails.setHtml(casesVersSymboles(it)) }
            detailsCharges = true
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(if (etat.id == null) "Nouvelle tâche" else "Modifier la tâche") },
            navigationIcon = {
                IconButton(onClick = onFerme) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                }
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TitreDeSection("Type")
            // Quatre types : en puces, qui passent à la ligne sur un écran étroit.
            ChoixEnPuces(SORTES, etat.sorte, onChoix = { sorte -> modele.modifier { it.copy(sorte = sorte) } })

            OutlinedTextField(
                value = etat.titre,
                onValueChange = { nouveau -> modele.modifier { it.copy(titre = nouveau) } },
                label = { Text("Titre") },
                placeholder = { Text("Sortir les poubelles") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            run {
                TitreDeSection("Groupe")
                ChoixDeGroupe(
                    groupes = etat.groupes,
                    choisi = etat.groupeId,
                    onChoix = { id -> modele.modifier { it.copy(groupeId = id) } },
                )
                TextButton(onClick = { nouveauGroupe = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Nouveau groupe")
                }
            }
            if (nouveauGroupe) {
                FicheGroupeDeTaches(
                    groupe = null,
                    position = etat.groupes.size,
                    taches = 0,
                    onEnregistrer = modele::creerGroupe,
                    onSupprimer = {},
                    onFermer = { nouveauGroupe = false },
                )
            }

            // Sept crans, « Normale » au centre. Les crans négatifs ne
            // sont pas des tâches sans importance : ce sont des tâches
            // qui cèdent le passage.
            TitreDeSection("Priorité — ${etat.priorite.libelle}")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Priorite.entries.forEach { priorite ->
                    FilterChip(
                        selected = etat.priorite == priorite,
                        onClick = { modele.modifier { it.copy(priorite = priorite) } },
                        label = { Text(priorite.libelle) },
                    )
                }
            }

            when (etat.sorte) {
                SorteDeTache.RECURRENTE -> ChampsRepetition(etat, modele)
                SorteDeTache.DE_FOND -> ChampsDeFond(etat, modele)
                SorteDeTache.PONCTUELLE -> ChampsPonctuelle(etat, modele)
                SorteDeTache.LONGUE -> ChampsLongue(etat, modele)
            }

            val apercu = etat.apercu(zone)
            if (apercu.isNotEmpty()) {
                CarteFoyer(
                    couleurFond = MaterialTheme.colorScheme.primaryContainer,
                    couleurBordure = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text("Les trois prochaines fois", style = MaterialTheme.typography.titleMedium)
                    apercu.forEach { occurrence ->
                        Text(
                            text = occurrence.jour.enClairCourt() +
                                (etat.heure?.let { " · ${it.enClair()}" } ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }

            TitreDeSection("Détails")
            EditeurDetails(etatDetails)
        }

        Button(
            onClick = { modele.enregistrer(etatDetails.toHtml()) },
            enabled = etat.enregistrable,
            modifier = Modifier.fillMaxWidth().padding(20.dp),
        ) {
            Text(if (etat.id == null) "Créer la tâche" else "Enregistrer")
        }
    }
}

@Composable
private fun ChampsRepetition(etat: EtatFormulaire, modele: ModeleFormulaireTache) {
    TitreDeSection("Répétition")
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FormeRepetition.entries.forEach { forme ->
            FilterChip(
                selected = etat.forme == forme,
                onClick = { modele.modifier { it.copy(forme = forme) } },
                label = { Text(forme.libelle) },
            )
        }
    }

    when (etat.forme) {
        FormeRepetition.JOURS -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Tous les", style = MaterialTheme.typography.bodyLarge)
                ChampNombre(
                    libelle = "N",
                    valeur = etat.tousLesNJours,
                    maximum = MAX_JOURS,
                    onChange = { n -> modele.modifier { it.copy(tousLesNJours = n) } },
                    modifier = Modifier.width(96.dp),
                )
                Text(if (etat.tousLesNJours > 1) "jours" else "jour", style = MaterialTheme.typography.bodyLarge)
            }
            Text(
                "1 = chaque jour, 2 = un jour sur deux… jusqu’à 365.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        FormeRepetition.SEMAINE -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            JOURS_COURTS.forEach { (jour, lettre) ->
                FilterChip(
                    selected = jour in etat.joursDeLaSemaine,
                    onClick = {
                        modele.modifier { courant ->
                            val jours = courant.joursDeLaSemaine.toMutableSet()
                            if (!jours.add(jour)) jours.remove(jour)
                            courant.copy(joursDeLaSemaine = jours)
                        }
                    },
                    label = { Text(lettre) },
                )
            }
        }

        FormeRepetition.MOIS -> ChampNombre(
            libelle = "Jour du mois",
            valeur = etat.joursDuMois.firstOrNull() ?: 1,
            minimum = 1,
            maximum = 31,
            onChange = { jour -> modele.modifier { it.copy(joursDuMois = setOf(jour)) } },
        )

        FormeRepetition.ANNEE -> Text(
            "Les dates de l’année se choisiront au calendrier : cette partie du " +
                "formulaire arrive avec le sélecteur de dates.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FormeRepetition.TOUTES_LES_N -> Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = etat.uniteN == Repetition.ToutesLesN.Unite.SEMAINE,
                    onClick = {
                        modele.modifier { it.copy(uniteN = Repetition.ToutesLesN.Unite.SEMAINE) }
                    },
                    label = { Text("Semaines") },
                )
                FilterChip(
                    selected = etat.uniteN == Repetition.ToutesLesN.Unite.MOIS,
                    onClick = {
                        modele.modifier { it.copy(uniteN = Repetition.ToutesLesN.Unite.MOIS) }
                    },
                    label = { Text("Mois") },
                )
            }
            ChampNombre(
                libelle = "Toutes les N",
                valeur = etat.n,
                onChange = { n -> modele.modifier { it.copy(n = n) } },
            )
        }
    }

    ChampDate(
        libelle = "Premier jour",
        valeur = etat.premierJour,
        onChange = { date -> date?.let { jour -> modele.modifier { it.copy(premierJour = jour) } } },
        aide = "La série compte à partir de ce jour-là — il peut être dans le futur.",
    )
}

@Composable
private fun ChampsDeFond(etat: EtatFormulaire, modele: ModeleFormulaireTache) {
    TitreDeSection("À refaire dans")
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DELAIS_COURANTS.forEach { (libelle, delai) ->
            FilterChip(
                selected = etat.delai == delai,
                onClick = { modele.modifier { it.copy(delai = delai) } },
                label = { Text(libelle) },
            )
        }
        FilterChip(
            selected = etat.delai == null,
            onClick = { modele.modifier { it.copy(delai = null) } },
            label = { Text("Sans délai") },
        )
    }
    Text(
        "Sans délai imparti, la tâche compte seulement le temps écoulé : elle n’est " +
            "jamais en retard.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ChampCommence(
        etat, modele,
        if (etat.commence != null) "Avant ce jour, elle attend. Jamais faite, son délai compte à partir de ce jour." else "Elle compte dès maintenant.",
    )
}

/** « Commence le » : tout de suite, ou un jour choisi — avant, la tâche attend, grisée. */
@Composable
private fun ChampCommence(etat: EtatFormulaire, modele: ModeleFormulaireTache, aide: String) {
    TitreDeSection("Commence le")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = etat.commence == null,
            onClick = { modele.modifier { it.copy(commence = null) } },
            label = { Text("Tout de suite") },
        )
        FilterChip(
            selected = etat.commence != null,
            onClick = {
                modele.modifier { it.copy(commence = it.commence ?: Clock.System.todayIn(TimeZone.currentSystemDefault())) }
            },
            label = { Text("Le…") },
        )
    }
    etat.commence?.let { jour ->
        ChampDate(
            libelle = "Commence le",
            valeur = jour,
            onChange = { date -> modele.modifier { it.copy(commence = date) } },
        )
    }
    Text(aide, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ChampsLongue(etat: EtatFormulaire, modele: ModeleFormulaireTache) {
    ChampCommence(etat, modele, if (etat.commence != null) "Avant ce jour, elle attend, grisée." else "On peut y travailler dès aujourd’hui.")
    ChampDate(
        libelle = "Date limite",
        valeur = etat.dateLimite,
        onChange = { date -> modele.modifier { it.copy(dateLimite = date) } },
        facultative = true,
    )
    ChampHeureLimite(etat, modele)
    if (etat.limiteAvantDebut) {
        Text("La date limite précède la date de début.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
    }
    CarteFoyer(
        couleurFond = MaterialTheme.colorScheme.primaryContainer,
        couleurBordure = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Text(
            "Chaque jour où quelqu’un y travaille, « Fait aujourd’hui » le note dans son journal. " +
                "« Terminée » la clôt pour de bon. Orange une semaine avant la date limite, rouge après.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** L'heure limite ne s'offre qu'avec une date limite ; sans elle, c'est « dans la journée ». */
@Composable
private fun ChampHeureLimite(etat: EtatFormulaire, modele: ModeleFormulaireTache) {
    if (etat.dateLimite == null) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = etat.heureLimite == null,
            onClick = { modele.modifier { it.copy(heureLimite = null) } },
            label = { Text("Dans la journée") },
        )
        FilterChip(
            selected = etat.heureLimite != null,
            onClick = { modele.modifier { it.copy(heureLimite = it.heureLimite ?: LocalTime(18, 0)) } },
            label = { Text("Avant une heure…") },
        )
    }
    etat.heureLimite?.let { h ->
        org.myhousehold.app.ui.commun.ChampHeure(
            libelle = "Heure limite",
            valeur = h,
            onChange = { t -> modele.modifier { it.copy(heureLimite = t) } },
        )
    }
}

@Composable
private fun ChampsPonctuelle(etat: EtatFormulaire, modele: ModeleFormulaireTache) {
    ChampDate(
        libelle = "Date limite",
        valeur = etat.dateLimite,
        onChange = { date -> modele.modifier { it.copy(dateLimite = date) } },
        facultative = true,
    )
    ChampHeureLimite(etat, modele)
    Text(
        "« Sans date limite » est un choix normal : la tâche attend dans la liste.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * Un nombre saisi au clavier. Le champ peut être vidé le temps de taper
 * le suivant ; ce qui dépasse les bornes s'y arrête.
 */
@Composable
private fun ChampNombre(
    libelle: String,
    valeur: Int,
    onChange: (Int) -> Unit,
    minimum: Int = 1,
    maximum: Int = 31,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    var texte by remember(valeur) { mutableStateOf(valeur.toString()) }
    OutlinedTextField(
        value = texte,
        onValueChange = { saisi ->
            val chiffres = saisi.filter { it.isDigit() }.take(4)
            texte = chiffres
            chiffres.toIntOrNull()?.coerceIn(minimum, maximum)?.let(onChange)
        },
        label = { Text(libelle) },
        singleLine = true,
        isError = texte.isEmpty(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}
