@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package org.myhousehold.app.ui.sante

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import org.myhousehold.app.ui.commun.BoutonCarre
import org.myhousehold.app.ui.commun.CarteFoyer
import org.myhousehold.app.ui.commun.EnTete
import org.myhousehold.app.ui.commun.TitreDeSection
import org.myhousehold.app.ui.theme.Button
import org.myhousehold.app.ui.theme.OutlinedButton
import org.myhousehold.app.ui.theme.formeSegment
import org.myhousehold.app.ui.theme.nuancier
import org.myhousehold.core.Boisson
import org.myhousehold.core.Pesee
import org.myhousehold.core.RappelSport
import org.myhousehold.core.Sante

enum class OngletSante(val libelle: String) { BOIRE("Boire"), POIDS("Poids"), SPORT("Sport") }

private enum class Fenetre { REGLAGES_BOIRE, OBJECTIF_POIDS, QUI_VOIT }

/** L'heure d'un instant, comme « 7:45 ». */
internal fun heureDe(i: Instant, zone: TimeZone = TimeZone.currentSystemDefault()): String {
    val t = i.toLocalDateTime(zone)
    return "${t.hour}:${t.minute.toString().padStart(2, '0')}"
}

internal fun minuteDe(i: Instant, zone: TimeZone = TimeZone.currentSystemDefault()): Int =
    i.toLocalDateTime(zone).let { it.hour * 60 + it.minute }

internal fun dateDe(i: Instant, zone: TimeZone = TimeZone.currentSystemDefault()): LocalDate = i.toLocalDateTime(zone).date

/** Le nom d'une boisson d'après sa quantité : les trois boutons rapides, sinon « Boisson ». */
internal fun nomDeBoisson(ml: Int): String = when (ml) {
    250 -> "Verre"
    200 -> "Tasse"
    500 -> "Bouteille"
    else -> "Boisson"
}

/**
 * Le plugin Santé : boire assez, suivre son poids, des rappels de sport.
 * Tout reste privé par défaut ; les puces du haut montrent, en lecture
 * seule, ce que les autres ont choisi de partager.
 */
@Composable
fun EcranSante(modele: ModeleSante) {
    val etat by modele.etat.collectAsStateWithLifecycle()
    val personnes by modele.personnes.collectAsStateWithLifecycle()
    val vue by modele.vue.collectAsStateWithLifecycle()
    var onglet by rememberSaveable { mutableStateOf(OngletSante.BOIRE) }
    var fenetre by rememberSaveable { mutableStateOf<Fenetre?>(null) }
    var personne by rememberSaveable { mutableStateOf<String?>(null) }
    var rappelEdite by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(personne) { modele.voir(personne) }

    Column(modifier = Modifier.fillMaxSize()) {
        EnTete(
            titre = "Santé",
            onAjouter = if (onglet == OngletSante.SPORT && personne == null) ({ rappelEdite = "" }) else null,
            descriptionAjout = "Nouveau rappel",
            actions = {
                BoutonCarre(Icons.Outlined.Visibility, "Qui voit quoi", { fenetre = Fenetre.QUI_VOIT })
                if (personne == null && onglet != OngletSante.SPORT && (onglet != OngletSante.POIDS || !etat.mineur)) {
                    BoutonCarre(Icons.Outlined.Settings, "Réglages", {
                        fenetre = if (onglet == OngletSante.BOIRE) Fenetre.REGLAGES_BOIRE else Fenetre.OBJECTIF_POIDS
                    })
                }
            },
        )

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (personnes.isNotEmpty()) {
                PucesDesPersonnes(personnes, personne, onChoisir = { personne = it })
            }
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                OngletSante.entries.forEachIndexed { i, o ->
                    SegmentedButton(
                        selected = onglet == o,
                        onClick = { onglet = o },
                        shape = formeSegment(i, OngletSante.entries.size),
                        icon = {},
                    ) { Text(o.libelle) }
                }
            }

            val autre = vue
            if (personne != null) {
                if (autre == null || autre.id != personne) {
                    Text("Chargement…", color = nuancier().gris)
                } else {
                    VueDeQuelquun(autre, onglet, etat.maintenant)
                }
            } else {
                when (onglet) {
                    OngletSante.BOIRE -> OngletBoire(etat, modele)
                    OngletSante.POIDS -> OngletPoids(etat, modele)
                    OngletSante.SPORT -> OngletSport(etat, modele, onOuvrir = { rappelEdite = it })
                }
            }
        }
    }

    when (fenetre) {
        Fenetre.REGLAGES_BOIRE -> ReglagesBoire(etat, modele, onFermer = { fenetre = null })
        Fenetre.OBJECTIF_POIDS -> ObjectifPoids(etat, modele, onFermer = { fenetre = null })
        Fenetre.QUI_VOIT -> QuiVoitQuoi(etat, modele, onFermer = { fenetre = null })
        null -> Unit
    }
    rappelEdite?.let { id ->
        EditeurRappel(
            rappel = etat.rappels.firstOrNull { it.id == id },
            position = etat.rappels.size,
            onEnregistrer = { modele.enregistrerRappel(it); rappelEdite = null },
            onSupprimer = { modele.supprimerRappel(it); rappelEdite = null },
            onFermer = { rappelEdite = null },
        )
    }
}

@Composable
private fun PucesDesPersonnes(personnes: List<Personne>, choisie: String?, onChoisir: (String?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = choisie == null, onClick = { onChoisir(null) }, label = { Text("Moi") })
        personnes.forEach { p ->
            FilterChip(
                selected = choisie == p.id,
                onClick = { onChoisir(p.id) },
                label = { Text(if (p.mineur && p.age != null) "${p.prenom} · ${p.age} ans" else p.prenom) },
            )
        }
    }
}

// ── Boire ──────────────────────────────────────────────────────────

@Composable
private fun OngletBoire(etat: EtatSante, modele: ModeleSante) {
    val n = nuancier()
    val r = etat.reglages
    val jour = etat.aujourdHui
    val duJour = etat.boissons.filter { dateDe(it.quand) == jour }.sortedByDescending { it.quand }
    val bu = duJour.sumOf { it.ml }
    val objectif = etat.objectifLe(jour)
    val minute = minuteDe(etat.maintenant)
    val attendu = if (minute in r.debut..r.fin) Sante.attenduA(objectif, minute, r.debut, r.fin) else null
    val enRetard = Sante.enRetard(bu, objectif, minute, r.debut, r.fin)
    val sport = Sante.jourDeSport(etat.rappels, jour.dayOfWeek.ordinal) && r.bonusSport
    var autre by rememberSaveable { mutableStateOf(false) }

    CarteFoyer {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(Sante.litres(bu).removeSuffix(" L"), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text(" L", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 6.dp))
        }
        Text(
            "sur ${Sante.litres(objectif)}" + if (sport) " · jour de sport" else "",
            style = MaterialTheme.typography.bodyMedium,
            color = n.gris,
        )
        Spacer(Modifier.height(10.dp))
        Jauge(bu, objectif, attendu)
        if (attendu != null && bu < objectif) {
            Text(
                "Prévu vers ${minute / 60} h : ${Sante.litres(attendu)}",
                style = MaterialTheme.typography.bodySmall,
                color = n.gris,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        if (bu >= objectif) {
            Text("Objectif atteint.", style = MaterialTheme.typography.bodyMedium, color = eau().plein, modifier = Modifier.padding(top = 6.dp))
        }
    }
    if (enRetard) {
        CarteFoyer(couleurBordure = eau().plein.copy(alpha = 0.4f), couleurFond = eau().doux) {
            Text("Un peu en retard sur le rythme : un verre maintenant, et c’est rattrapé.", style = MaterialTheme.typography.bodyMedium)
        }
    }

    TitreDeSection("Ajouter")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(250 to "Verre", 200 to "Tasse", 500 to "Bouteille").forEach { (ml, nom) ->
            BoutonRapide(Sante.cl(ml), nom, Modifier.weight(1f)) { modele.boire(ml) }
        }
        BoutonRapide("…", "Autre", Modifier.weight(1f)) { autre = true }
    }

    TitreDeSection("Aujourd’hui", compte = duJour.size.takeIf { it > 0 })
    if (duJour.isEmpty()) {
        Text("Rien de noté pour l’instant.", style = MaterialTheme.typography.bodyMedium, color = n.gris)
    }
    Column {
        duJour.forEach { b -> LigneBoisson(b) { modele.retirerBoisson(b.id) } }
    }

    TitreDeSection("Les 7 derniers jours")
    val jours = (6 downTo 0).map { jour.minus(DatePeriod(days = it)) }
    val semaine = jours.map { d ->
        JourDeBoisson(
            lettre = if (d == jour) "Auj." else Sante.LETTRES[d.dayOfWeek.ordinal],
            ml = etat.boissons.filter { dateDe(it.quand) == d }.sumOf { it.ml },
            objectif = etat.objectifLe(d),
        )
    }
    BarresDeLaSemaine(semaine)
    val atteints = semaine.dropLast(1).count { it.atteint }
    val base = Sante.objectifDuJour(r, etat.age, false)
    Text(
        "Objectif atteint $atteints jour${if (atteints > 1) "s" else ""} sur 6." +
            if (r.bonusSport && etat.rappels.any { it.actif }) " Les jours de sport, il passe de ${Sante.litres(base)} à ${Sante.litres(base + Sante.BONUS_SPORT_ML)}." else "",
        style = MaterialTheme.typography.bodyMedium,
        color = n.gris,
    )

    if (autre) {
        AutreQuantite(onAjouter = { modele.boire(it); autre = false }, onFermer = { autre = false })
    }
}

@Composable
private fun BoutonRapide(quantite: String, nom: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier.height(64.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(quantite, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(nom, style = MaterialTheme.typography.bodySmall, color = nuancier().gris)
        }
    }
}

@Composable
private fun LigneBoisson(b: Boisson, onRetirer: () -> Unit) {
    val n = nuancier()
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Text(heureDe(b.quand), style = MaterialTheme.typography.bodyMedium, color = n.gris, modifier = Modifier.padding(end = 12.dp))
            Text("${nomDeBoisson(b.ml)} · ${Sante.cl(b.ml)}", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            BoutonCarre(Icons.Filled.Close, "Retirer", onRetirer, taille = 34.dp)
        }
        HorizontalDivider(color = n.trait)
    }
}

@Composable
private fun AutreQuantite(onAjouter: (Int) -> Unit, onFermer: () -> Unit) {
    var texte by rememberSaveable { mutableStateOf("") }
    val cl = texte.replace(',', '.').toDoubleOrNull()
    val ml = cl?.let { (it * 10).toInt() }?.takeIf { it in 10..3000 }
    AlertDialog(
        onDismissRequest = onFermer,
        title = { Text("Autre quantité") },
        text = {
            OutlinedTextField(
                value = texte,
                onValueChange = { texte = it },
                label = { Text("Centilitres") },
                suffix = { Text("cl") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        },
        confirmButton = { TextButton(onClick = { ml?.let(onAjouter) }, enabled = ml != null) { Text("Ajouter") } },
        dismissButton = { TextButton(onClick = onFermer) { Text("Annuler") } },
    )
}

// ── Poids ──────────────────────────────────────────────────────────

@Composable
private fun OngletPoids(etat: EtatSante, modele: ModeleSante) {
    val n = nuancier()
    if (!etat.poidsPermis) {
        CarteFoyer {
            Text(
                "Le suivi du poids n’est pas activé. Pour les moins de 18 ans, un adulte qui vous suit peut l’activer — seulement la courbe, sans IMC ni objectif.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        return
    }
    val r = etat.reglages
    var peser by rememberSaveable { mutableStateOf(false) }
    val pesees = etat.pesees.sortedBy { it.quand }
    val moyenne = Sante.moyenneDeLaSemaine(pesees, etat.maintenant)
    val derniere = pesees.lastOrNull()
    val vise = if (etat.mineur) null else r.poidsVise
    val ilYa3Mois = etat.maintenant.toEpochMilliseconds() - 90L * 86_400_000L
    val surTroisMois = pesees.filter { it.quand.toEpochMilliseconds() >= ilYa3Mois }
    val ecart = if (surTroisMois.size >= 2) surTroisMois.last().kg - surTroisMois.first().kg else null

    CarteFoyer {
        Text("Moyenne de la semaine", style = MaterialTheme.typography.bodyMedium, color = n.gris)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(moyenne?.let { Sante.kg(it).removeSuffix(" kg") } ?: "—", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text(" kg", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 6.dp))
        }
        val details = listOfNotNull(
            vise?.let { "Objectif ${Sante.kg(it, 0)}" },
            ecart?.let { (if (it < 0) "− " else "+ ") + Sante.kg(kotlin.math.abs(it)) + " en 3 mois" },
        )
        if (details.isNotEmpty()) Text(details.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = n.gris)
        Spacer(Modifier.height(10.dp))
        if (pesees.isEmpty()) {
            Text("Pas encore de pesée.", style = MaterialTheme.typography.bodyMedium, color = n.gris)
        } else {
            CourbeDuPoids(pesees, vise, etat.maintenant)
            Text("Moyenne sur 4 pesées", style = MaterialTheme.typography.bodySmall, color = n.gris)
        }
    }

    if (derniere != null) {
        TitreDeSection("Pesées", compte = pesees.size)
        Text(
            "Dernière : ${Sante.kg(derniere.kg)} ${quandEnClair(derniere.quand, etat)}" +
                if (derniere.source != "MANUEL") ", par une autre app" else "",
            style = MaterialTheme.typography.bodyMedium,
        )
    }

    val taille = r.tailleCm
    val reference = moyenne ?: derniere?.kg
    if (!etat.mineur && taille != null && reference != null) {
        val imc = Sante.imc(reference, taille)
        CarteFoyer {
            Text("IMC", style = MaterialTheme.typography.bodyMedium, color = n.gris)
            Text(String.format(java.util.Locale.FRANCE, "%.1f", imc), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(Sante.corpulence(imc).libelle, style = MaterialTheme.typography.bodyLarge)
            Text("${Sante.kg(reference)} pour ${tailleEnMetres(taille)}", style = MaterialTheme.typography.bodySmall, color = n.gris)
            if (r.sportif) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Vous faites du sport régulièrement : l’IMC ne fait pas la différence entre muscle et graisse. Le tour de taille le complète.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = n.encreDouce,
                )
            }
        }
    }
    val tours = pesees.filter { it.tourDeTaille != null }
    if (tours.isNotEmpty() && !etat.mineur) {
        CarteFoyer {
            Text("Tour de taille", style = MaterialTheme.typography.bodyMedium, color = n.gris)
            val dernier = tours.last().tourDeTaille!!
            val avant = tours.dropLast(1).lastOrNull()?.tourDeTaille
            Text(
                "${dernier.toInt()} cm" + (avant?.let { val d = (dernier - it).toInt(); if (d != 0) "  ${if (d < 0) "−" else "+"} ${kotlin.math.abs(d)} cm" else "" } ?: ""),
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }

    Button(onClick = { peser = true }, modifier = Modifier.fillMaxWidth()) { Text("Me peser") }

    if (peser) {
        FeuillePesee(
            derniere = derniere,
            avecTour = !etat.mineur,
            versHealthConnect = r.healthConnect,
            onEnregistrer = { kg, tour -> modele.peser(kg, tour); peser = false },
            onFermer = { peser = false },
        )
    }
}

internal fun tailleEnMetres(cm: Int): String = "${cm / 100},${(cm % 100).toString().padStart(2, '0')} m"

private fun quandEnClair(i: Instant, etat: EtatSante): String {
    val d = dateDe(i)
    val ecart = etat.aujourdHui.toEpochDays() - d.toEpochDays()
    return when (ecart) {
        0 -> "aujourd’hui à ${heureDe(i)}"
        1 -> "hier"
        else -> "il y a $ecart jours"
    }
}

@Composable
private fun FeuillePesee(
    derniere: Pesee?,
    avecTour: Boolean,
    versHealthConnect: Boolean,
    onEnregistrer: (Double, Double?) -> Unit,
    onFermer: () -> Unit,
) {
    var poids by rememberSaveable { mutableStateOf(derniere?.kg?.let { Sante.kg(it).removeSuffix(" kg") } ?: "") }
    var tour by rememberSaveable { mutableStateOf("") }
    val kg = poids.replace(',', '.').toDoubleOrNull()?.takeIf { it in 2.0..400.0 }
    val cm = tour.replace(',', '.').toDoubleOrNull()?.takeIf { it in 30.0..250.0 }
    ModalBottomSheet(onDismissRequest = onFermer, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Me peser", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = poids,
                onValueChange = { poids = it },
                label = { Text("Poids") },
                suffix = { Text("kg") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            if (avecTour) {
                OutlinedTextField(
                    value = tour,
                    onValueChange = { tour = it },
                    label = { Text("Tour de taille (facultatif)") },
                    suffix = { Text("cm") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                "Maintenant" + if (versHealthConnect) " · aussi envoyé à Health Connect" else "",
                style = MaterialTheme.typography.bodySmall,
                color = nuancier().gris,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onFermer, modifier = Modifier.weight(1f)) { Text("Annuler") }
                Button(
                    onClick = { kg?.let { onEnregistrer(it, if (tour.isBlank()) null else cm) } },
                    enabled = kg != null && (tour.isBlank() || cm != null),
                    modifier = Modifier.weight(1f),
                ) { Text("Enregistrer") }
            }
        }
    }
}

// ── Sport ──────────────────────────────────────────────────────────

@Composable
private fun OngletSport(etat: EtatSante, modele: ModeleSante, onOuvrir: (String) -> Unit) {
    val n = nuancier()
    val maintenant = etat.maintenant.toLocalDateTime(etat.zone)
    TitreDeSection("Mes rappels", compte = etat.rappels.size.takeIf { it > 0 })
    if (etat.rappels.isEmpty()) {
        Text("Aucun rappel pour l’instant. Le « + » en haut en crée un.", style = MaterialTheme.typography.bodyMedium, color = n.gris)
    }
    etat.rappels.sortedBy { it.position }.forEach { r ->
        CarteRappel(r, Sante.prochaineFoisEnClair(r, maintenant), onClick = { onOuvrir(r.id) }, onBasculer = { modele.basculerRappel(r.id, it) })
    }
    Text(
        "Un rappel, c’est tout : pas de programme ni de score. Les jours de sport, l’objectif d’eau monte de 0,5 L.",
        style = MaterialTheme.typography.bodyMedium,
        color = n.gris,
    )
}

@Composable
internal fun CarteRappel(r: RappelSport, prochaine: String, onClick: (() -> Unit)?, onBasculer: ((Boolean) -> Unit)?) {
    val n = nuancier()
    CarteFoyer(modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(r.nom, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(Sante.heuresEnClair(r), style = MaterialTheme.typography.bodyMedium, color = n.gris)
            }
            if (onBasculer != null) Switch(checked = r.actif, onCheckedChange = onBasculer)
        }
        Spacer(Modifier.height(8.dp))
        PastillesDesJours(r.jours)
        Spacer(Modifier.height(6.dp))
        Text(if (r.actif) prochaine else "En pause", style = MaterialTheme.typography.bodySmall, color = if (r.actif) n.accentSombre else n.gris)
    }
}

// ── Ce que quelqu'un d'autre partage ───────────────────────────────

@Composable
private fun VueDeQuelquun(v: VueAutre, onglet: OngletSante, maintenant: Instant) {
    val n = nuancier()
    val zone = TimeZone.currentSystemDefault()
    val jour = maintenant.toLocalDateTime(zone).date
    when (onglet) {
        OngletSante.BOIRE -> {
            val boissons = v.boissons
            if (boissons == null) return Rien(v.prenom)
            val duJour = boissons.filter { dateDe(it.quand) == jour }
            val bu = duJour.sumOf { it.ml }
            val objectif = v.objectifs[jour] ?: Sante.REPERE_FEMME_ML
            val minute = minuteDe(maintenant)
            CarteFoyer {
                Text("${Sante.litres(bu)} sur ${Sante.litres(objectif)}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Jauge(bu, objectif, if (minute in v.debut..v.fin) Sante.attenduA(objectif, minute, v.debut, v.fin) else null)
            }
            val jours = (6 downTo 0).map { jour.minus(DatePeriod(days = it)) }
            TitreDeSection("Les 7 derniers jours")
            BarresDeLaSemaine(
                jours.map { d ->
                    JourDeBoisson(
                        if (d == jour) "Auj." else Sante.LETTRES[d.dayOfWeek.ordinal],
                        boissons.filter { dateDe(it.quand) == d }.sumOf { it.ml },
                        v.objectifs[d] ?: objectif,
                    )
                },
            )
        }
        OngletSante.POIDS -> {
            val pesees = v.pesees
            if (pesees == null) return Rien(v.prenom)
            val tri = pesees.sortedBy { it.quand }
            CarteFoyer {
                Text("Moyenne de la semaine", style = MaterialTheme.typography.bodyMedium, color = n.gris)
                Text(Sante.moyenneDeLaSemaine(tri, maintenant)?.let { Sante.kg(it) } ?: "—", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (!v.mineur) v.poidsVise?.let { Text("Objectif ${Sante.kg(it, 0)}", color = n.gris) }
                Spacer(Modifier.height(8.dp))
                if (tri.isNotEmpty()) CourbeDuPoids(tri, if (v.mineur) null else v.poidsVise, maintenant)
            }
            val taille = v.tailleCm
            val dernier = tri.lastOrNull()
            if (!v.mineur && taille != null && dernier != null) {
                val imc = Sante.imc(dernier.kg, taille)
                CarteFoyer {
                    Text("IMC ${String.format(java.util.Locale.FRANCE, "%.1f", imc)} · ${Sante.corpulence(imc).libelle}")
                }
            }
        }
        OngletSante.SPORT -> {
            val rappels = v.rappels
            if (rappels == null) return Rien(v.prenom)
            if (rappels.isEmpty()) Text("Aucun rappel.", color = n.gris)
            val t = maintenant.toLocalDateTime(zone)
            rappels.forEach { CarteRappel(it, Sante.prochaineFoisEnClair(it, t), onClick = null, onBasculer = null) }
        }
    }
}

@Composable
private fun Rien(prenom: String) {
    Text("$prenom ne partage pas ceci.", style = MaterialTheme.typography.bodyMedium, color = nuancier().gris)
}
