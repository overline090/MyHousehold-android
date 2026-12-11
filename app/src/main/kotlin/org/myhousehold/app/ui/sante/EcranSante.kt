@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package org.myhousehold.app.ui.sante

import org.myhousehold.app.ui.theme.ChoixSegmente
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.ui.graphics.Color
import org.myhousehold.core.CategorieImc
import org.myhousehold.core.MesureTaille
import kotlin.math.ceil
import kotlin.math.floor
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
import org.myhousehold.app.ui.theme.nuancier
import org.myhousehold.core.Boisson
import org.myhousehold.core.Pesee
import org.myhousehold.core.RappelSport
import org.myhousehold.core.Sante

enum class OngletSante(val libelle: String) { BOIRE("Boire"), POIDS("Poids"), TAILLE("Taille"), SPORT("Sport") }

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
fun EcranSante(modele: ModeleSante, onOuvrirProfil: () -> Unit = {}) {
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
                if (personne == null && (onglet == OngletSante.BOIRE || ((onglet == OngletSante.POIDS || onglet == OngletSante.TAILLE) && !etat.mineur))) {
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
            // L'onglet Taille, seulement quand on suit sa taille (ou celle de quelqu'un qui la suit).
            val avecTaille = if (personne == null) etat.reglages.suiviTaille else vue?.tailles?.isNotEmpty() == true
            val onglets = OngletSante.entries.filter { it != OngletSante.TAILLE || avecTaille }
            if (onglet !in onglets) onglet = OngletSante.POIDS
            ChoixSegmente(onglets.map { it to it.libelle }, onglet, onChoix = { onglet = it })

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
                    OngletSante.POIDS -> OngletPoids(etat, modele, onOuvrirProfil)
                    OngletSante.TAILLE -> OngletTaille(etat, modele)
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

private const val TROIS_MOIS_MS = 91L * 86_400_000L

/**
 * Les deux courbes du poids : les pesées et leur moyenne, avec l'objectif
 * et le poids de forme ; puis l'IMC sur ses quatre zones de couleur, et la
 * réglette dessous. L'IMC suit la taille mesurée au moment de chaque pesée.
 */
@Composable
internal fun CourbesDuPoids(
    pesees: List<Pesee>,
    vise: Double?,
    maintenant: Instant,
    imcPermis: Boolean,
    tailleCm: Int?,
    tailles: List<MesureTaille>,
    imcActuel: Double?,
) {
    val n = nuancier()
    val debut = maintenant.toEpochMilliseconds() - TROIS_MOIS_MS
    val recentes = pesees.filter { it.quand.toEpochMilliseconds() >= debut }.sortedBy { it.quand }
    if (recentes.isEmpty()) {
        Text("Pas de pesée ces trois derniers mois.", style = MaterialTheme.typography.bodyMedium, color = n.gris)
        return
    }
    val lisse = Sante.moyenneGlissante(recentes)
    val forme = if (imcPermis && tailleCm != null) Sante.poidsMinimum(tailleCm) to Sante.poidsMaximum(tailleCm) else null
    val vert = couleurImc(CategorieImc.NORMALE)
    Graphique(
        series = listOfNotNull(
            SerieG("Pesées", Trace.POINTS, recentes.map { PointG(it.quand.toEpochMilliseconds(), it.kg) }, n.accent),
            if (lisse.size > 1) SerieG("Moyenne sur 4 pesées", Trace.LIGNE, recentes.mapIndexed { i, p -> PointG(p.quand.toEpochMilliseconds(), lisse[i]) }, n.accent) else null,
        ),
        debut = debut,
        fin = maintenant.toEpochMilliseconds(),
        unite = "kg",
        description = "Courbe du poids sur trois mois, en kilos",
        bandes = listOfNotNull(forme?.let { BandeG(it.first, it.second, vert) }),
        reperes = listOfNotNull(vise?.let { RepereG(it, "Objectif ${Sante.kg(it, 1)}") }),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Legende(n.accent.copy(alpha = 0.4f), "pesées")
        Legende(n.accent, "moyenne sur 4 pesées")
        if (forme != null) Legende(vert.copy(alpha = 0.35f), "poids de forme")
    }

    if (imcPermis && tailleCm != null) {
        val points = recentes.mapIndexedNotNull { i, p ->
            Sante.tailleLe(p.quand, tailles, tailleCm)?.let { t ->
                val m = t / 100
                PointG(p.quand.toEpochMilliseconds(), Math.round(lisse[i] / (m * m) * 10) / 10.0)
            }
        }
        if (points.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            TitreDeSection("IMC sur trois mois")
            val couleurs = CategorieImc.entries.associateWith { couleurImc(it) }
            val basImc = minOf(15.0, points.minOf { floor(it.y - 1) })
            val hautImc = maxOf(35.0, points.maxOf { ceil(it.y + 1) })
            Graphique(
                series = listOf(SerieG("IMC", Trace.LES_DEUX, points, n.encre)),
                debut = debut,
                fin = maintenant.toEpochMilliseconds(),
                unite = "IMC",
                description = "Courbe de l’IMC sur trois mois",
                bornes = basImc..hautImc,
                bandes = CategorieImc.entries.map { BandeG(it.de, it.a, couleurs.getValue(it)) },
                hauteur = 180.dp,
            )
            // Sur téléphone, la réglette vient sous la courbe de l'IMC.
            RegletteImc(imcActuel, vise = vise?.let { Sante.imc(it, tailleCm) })
            Text(
                "Calculé sur la moyenne des 4 dernières pesées" + if (tailles.isNotEmpty()) ", avec la taille mesurée à ce moment-là." else ".",
                style = MaterialTheme.typography.bodySmall,
                color = n.gris,
            )
        }
    }
}

@Composable
private fun Legende(couleur: Color, texte: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(10.dp).background(couleur, CircleShape))
        Text(texte, style = MaterialTheme.typography.labelSmall, color = nuancier().gris)
    }
}

@Composable
private fun OngletPoids(etat: EtatSante, modele: ModeleSante, onOuvrirProfil: () -> Unit) {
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
    val reference = moyenne ?: derniere?.kg
    val vise = if (etat.mineur) null else r.poidsVise
    val ilYa3Mois = etat.maintenant.toEpochMilliseconds() - 90L * 86_400_000L
    val surTroisMois = pesees.filter { it.quand.toEpochMilliseconds() >= ilYa3Mois }
    val ecart = if (surTroisMois.size >= 2) surTroisMois.last().kg - surTroisMois.first().kg else null
    val taille = r.tailleCm
    val imc = if (etat.imcPermis && reference != null && taille != null) Sante.imc(reference, taille) else null

    CarteFoyer {
        Text("Moyenne de la semaine", style = MaterialTheme.typography.bodyMedium, color = n.gris)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(reference?.let { Sante.kg(it).removeSuffix(" kg") } ?: "—", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text(" kg", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 6.dp))
        }
        // La corpulence, sous le poids actuel.
        imc?.let { PastilleImc(it) }
        val details = listOfNotNull(
            vise?.let { "Objectif ${Sante.kg(it, 1)}" },
            ecart?.let { (if (it < 0) "− " else "+ ") + Sante.kg(kotlin.math.abs(it)) + " en 3 mois" },
        )
        if (details.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(details.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = n.gris)
        }
        Spacer(Modifier.height(10.dp))
        if (pesees.isEmpty()) {
            Text("Pas encore de pesée.", style = MaterialTheme.typography.bodyMedium, color = n.gris)
        } else {
            CourbesDuPoids(pesees, vise, etat.maintenant, etat.imcPermis, taille, etat.tailles, imc)
        }
    }

    if (derniere != null) {
        Text(
            "Dernière : ${Sante.kg(derniere.kg)} ${quandEnClair(derniere.quand, etat)}" +
                if (derniere.source != "MANUEL") ", par une autre app" else "",
            style = MaterialTheme.typography.bodyMedium,
        )
    }

    if (imc != null && taille != null && reference != null) {
        val bas = Sante.poidsMinimum(taille)
        val haut = Sante.poidsMaximum(taille)
        CarteFoyer {
            Text("IMC", style = MaterialTheme.typography.bodyMedium, color = n.gris)
            Text(unChiffre(imc), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = couleurImc(CategorieImc.de(imc)))
            Text("${Sante.kg(reference)} pour ${tailleEnMetres(taille)}", style = MaterialTheme.typography.bodySmall, color = n.gris)
            Spacer(Modifier.height(8.dp))
            Text("Poids de forme : ${unChiffre(bas)} – ${unChiffre(haut)} kg", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                when {
                    reference < bas -> "${Sante.kg(bas - reference)} en dessous."
                    reference > haut -> "${Sante.kg(reference - haut)} au-dessus."
                    else -> "Vous y êtes."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = n.gris,
            )
            if (r.sportif) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Avec du sport régulier, l’IMC ne distingue pas le muscle de la graisse : il peut surestimer la corpulence.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = n.encreDouce,
                )
            }
            Spacer(Modifier.height(4.dp))
            Text("Des repères pour un adulte, pas un avis médical.", style = MaterialTheme.typography.bodySmall, color = n.gris)
        }
    } else if (etat.mineur) {
        CarteFoyer {
            Text("Avant 18 ans", style = MaterialTheme.typography.titleSmall)
            Text("Ni objectif ni IMC d’adulte : seulement la courbe.", style = MaterialTheme.typography.bodyMedium, color = n.gris)
        }
    } else if (!etat.imcPermis) {
        val manque = when {
            r.sexe == null && taille == null -> "sexe et votre taille"
            r.sexe == null -> "sexe"
            else -> "taille"
        }
        CarteFoyer {
            Text("IMC et poids de forme", style = MaterialTheme.typography.titleSmall)
            Text(
                "Indiquez votre $manque dans Mon profil pour voir votre IMC et votre poids de forme.",
                style = MaterialTheme.typography.bodyMedium,
                color = n.gris,
            )
            TextButton(onClick = onOuvrirProfil) { Text("Ouvrir Mon profil") }
        }
    }

    Button(onClick = { peser = true }, modifier = Modifier.fillMaxWidth()) { Text("Me peser") }

    if (peser) {
        FeuilleMesure(
            titre = "Me peser",
            libelle = "Poids",
            unite = "kg",
            initial = derniere?.kg?.let { Sante.kg(it).removeSuffix(" kg") } ?: "",
            bornes = 2.0..400.0,
            note = "Maintenant" + if (r.healthConnect) " · aussi envoyé à Health Connect" else "",
            onEnregistrer = { kg -> modele.peser(kg); peser = false },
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

/** Une valeur à saisir — un poids, une taille — notée maintenant. */
@Composable
private fun FeuilleMesure(
    titre: String,
    libelle: String,
    unite: String,
    initial: String,
    bornes: ClosedFloatingPointRange<Double>,
    note: String,
    onEnregistrer: (Double) -> Unit,
    onFermer: () -> Unit,
) {
    var saisie by rememberSaveable { mutableStateOf(initial) }
    val valeur = saisie.replace(',', '.').toDoubleOrNull()?.takeIf { it in bornes }
    ModalBottomSheet(onDismissRequest = onFermer, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(titre, style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = saisie,
                onValueChange = { saisie = it },
                label = { Text(libelle) },
                suffix = { Text(unite) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(note, style = MaterialTheme.typography.bodySmall, color = nuancier().gris)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onFermer, modifier = Modifier.weight(1f)) { Text("Annuler") }
                Button(
                    onClick = { valeur?.let(onEnregistrer) },
                    enabled = valeur != null,
                    modifier = Modifier.weight(1f),
                ) { Text("Enregistrer") }
            }
        }
    }
}

// ── Taille ─────────────────────────────────────────────────────────

private val MOIS_LONGS = listOf("janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août", "septembre", "octobre", "novembre", "décembre")

private fun dateLongue(i: Instant): String = dateDe(i).let { "${it.dayOfMonth} ${MOIS_LONGS[it.monthNumber - 1]} ${it.year}" }

private fun cm(v: Double): String = "${unChiffre(v)} cm"

/** Les mesures de taille, leur courbe. Les courbes de croissance en percentiles pourront s'y ajouter. */
@Composable
internal fun CourbeDeTaille(mesures: List<MesureTaille>, maintenant: Instant) {
    if (mesures.isEmpty()) return
    val unAn = 365L * 86_400_000L
    // Au moins un an de large : une seule mesure ne fait pas une courbe illisible.
    val debut = minOf(mesures.first().quand.toEpochMilliseconds() - 15L * 86_400_000L, maintenant.toEpochMilliseconds() - unAn)
    Graphique(
        series = listOf(SerieG("Taille", Trace.LES_DEUX, mesures.map { PointG(it.quand.toEpochMilliseconds(), it.cm) }, nuancier().accent)),
        debut = debut,
        fin = maintenant.toEpochMilliseconds(),
        unite = "cm",
        description = "Courbe de la taille, en centimètres",
    )
}

@Composable
private fun OngletTaille(etat: EtatSante, modele: ModeleSante) {
    val n = nuancier()
    val mesures = etat.tailles.sortedBy { it.quand }
    val derniere = mesures.lastOrNull()
    val premiere = mesures.firstOrNull()
    var mesurer by rememberSaveable { mutableStateOf(false) }
    var aSupprimer by rememberSaveable { mutableStateOf<String?>(null) }

    CarteFoyer {
        if (derniere != null) {
            Text("Dernière mesure", style = MaterialTheme.typography.bodyMedium, color = n.gris)
            Text(cm(derniere.cm), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            if (premiere != null && premiere.id != derniere.id) {
                val d = derniere.cm - premiere.cm
                Text(
                    "${if (d >= 0) "+ " else "− "}${cm(kotlin.math.abs(d))} depuis le ${dateLongue(premiere.quand)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = n.gris,
                )
            }
            Spacer(Modifier.height(10.dp))
            CourbeDeTaille(mesures, etat.maintenant)
        } else {
            Text(
                "Aucune mesure pour l’instant." + (etat.reglages.tailleCm?.let { " Taille déclarée : $it cm." } ?: ""),
                style = MaterialTheme.typography.bodyMedium,
                color = n.gris,
            )
        }
    }

    if (mesures.isNotEmpty()) {
        TitreDeSection("Mesures", compte = mesures.size)
        mesures.reversed().forEach { m ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(cm(m.cm), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(dateLongue(m.quand), style = MaterialTheme.typography.bodySmall, color = n.gris)
                }
                if (aSupprimer == m.id) {
                    TextButton(onClick = { aSupprimer = null }) { Text("Garder") }
                    TextButton(onClick = { modele.retirerMesure(m.id); aSupprimer = null }) { Text("Supprimer", color = n.rouge) }
                } else {
                    BoutonCarre(Icons.Outlined.Delete, "Supprimer cette mesure", { aSupprimer = m.id }, taille = 34.dp)
                }
            }
        }
        Text("La dernière mesure devient votre taille, celle de l’IMC.", style = MaterialTheme.typography.bodySmall, color = n.gris)
    }

    Button(onClick = { mesurer = true }, modifier = Modifier.fillMaxWidth()) { Text("Me mesurer") }

    if (mesurer) {
        FeuilleMesure(
            titre = "Me mesurer",
            libelle = "Taille",
            unite = "cm",
            initial = (derniere?.cm ?: etat.reglages.tailleCm?.toDouble())?.let { unChiffre(it) } ?: "",
            bornes = 30.0..250.0,
            note = "Maintenant, debout, sans chaussures.",
            onEnregistrer = { v -> modele.mesurer(v); mesurer = false },
            onFermer = { mesurer = false },
        )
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
            val reference = Sante.moyenneDeLaSemaine(tri, maintenant) ?: tri.lastOrNull()?.kg
            val permis = Sante.imcPermis(v.sexe, v.tailleCm, v.mineur)
            val imc = if (permis && reference != null) Sante.imc(reference, v.tailleCm!!) else null
            CarteFoyer {
                Text("Moyenne de la semaine", style = MaterialTheme.typography.bodyMedium, color = n.gris)
                Text(reference?.let { Sante.kg(it) } ?: "—", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                imc?.let { PastilleImc(it) }
                if (!v.mineur) v.poidsVise?.let { Text("Objectif ${Sante.kg(it, 1)}", color = n.gris) }
                Spacer(Modifier.height(8.dp))
                if (tri.isNotEmpty()) {
                    CourbesDuPoids(tri, if (v.mineur) null else v.poidsVise, maintenant, permis, v.tailleCm, v.tailles, imc)
                }
            }
        }
        OngletSante.TAILLE -> {
            if (v.tailles.isEmpty()) return Rien(v.prenom)
            CarteFoyer {
                Text("Dernière mesure", style = MaterialTheme.typography.bodyMedium, color = n.gris)
                Text("${unChiffre(v.tailles.last().cm)} cm", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                CourbeDeTaille(v.tailles, maintenant)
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
