@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package org.myhousehold.app.ui.sante

import org.myhousehold.app.ui.theme.ChoixSegmente
import androidx.compose.material3.ExperimentalMaterial3Api

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import org.json.JSONArray
import org.json.JSONObject
import org.myhousehold.app.sante.EchangeHealthConnect
import org.myhousehold.app.ui.commun.CarteFoyer
import org.myhousehold.app.ui.commun.ChampHeure
import org.myhousehold.app.ui.commun.TitreDeSection
import org.myhousehold.app.ui.theme.Button
import org.myhousehold.app.ui.theme.OutlinedButton
import org.myhousehold.app.ui.theme.nuancier
import org.myhousehold.core.Repere
import org.myhousehold.core.RappelSport
import org.myhousehold.core.Rythme
import org.myhousehold.core.Sante
import java.util.UUID

/** Une fenêtre plein écran : ✕, le titre, puis le contenu qui défile. */
@Composable
internal fun PleinEcran(titre: String, onFermer: () -> Unit, contenu: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onFermer, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().imePadding()) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
                    IconButton(onClick = onFermer) { Icon(Icons.Filled.Close, contentDescription = "Fermer") }
                    Text(titre, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 6.dp))
                }
                HorizontalDivider(color = nuancier().trait)
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = contenu,
                )
            }
        }
    }
}

/** Un choix parmi plusieurs, une ligne avec son explication. */
@Composable
internal fun Choix(titre: String, detail: String?, choisi: Boolean, onClick: () -> Unit, enabled: Boolean = true) {
    val n = nuancier()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (choisi) n.accent else n.trait, RoundedCornerShape(8.dp))
            .background(if (choisi) n.accentDoux.copy(alpha = 0.35f) else Color.Transparent, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
    ) {
        RadioButton(selected = choisi, onClick = null, enabled = enabled, modifier = Modifier.padding(horizontal = 8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(titre, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = if (enabled) n.encre else n.gris)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = n.gris)
        }
    }
}

/** Un interrupteur, son titre et son explication. */
@Composable
internal fun Bascule(titre: String, detail: String?, oui: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val n = nuancier()
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(titre, style = MaterialTheme.typography.bodyLarge, color = if (enabled) n.encre else n.gris)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = n.gris)
        }
        Switch(checked = oui, onCheckedChange = onChange, enabled = enabled)
    }
}

/** Deux choix côte à côte : « Moi seulement » ou « Le foyer », par exemple. */
@Composable
internal fun Deux(gauche: String, droite: String, aDroite: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    ChoixSegmente(listOf(false to gauche, true to droite), aDroite, onChoix = onChange, enabled = enabled)
}

private fun heureLocale(minutes: Int) = LocalTime(minutes / 60 % 24, minutes % 60)
private fun minutesDe(t: LocalTime) = t.hour * 60 + t.minute

// ── Boire : l'objectif et les rappels ──────────────────────────────

@Composable
fun ReglagesBoire(etat: EtatSante, modele: ModeleSante, onFermer: () -> Unit) {
    val n = nuancier()
    val r = etat.reglages
    val repere = Sante.repereEffectif(r.repere, etat.age)
    var perso by rememberSaveable { mutableStateOf(((r.objectifMl ?: 1800) / 10).toString()) }

    PleinEcran("Boire", onFermer) {
        TitreDeSection("Objectif par jour")
        if (!etat.mineur) {
            Choix("Repère homme — ${Sante.litres(Sante.REPERE_HOMME_ML)}", "Boissons seulement : le reste vient des repas", repere == Repere.HOMME, {
                modele.changer { it.copy(repere = Repere.HOMME) }
            })
            Choix("Repère femme — ${Sante.litres(Sante.REPERE_FEMME_ML)}", "Boissons seulement : le reste vient des repas", repere == Repere.FEMME, {
                modele.changer { it.copy(repere = Repere.FEMME) }
            })
        }
        Choix(
            "Selon l’âge" + (etat.age?.let { " — ${Sante.litres(Sante.objectifSelonAge(it))}" } ?: ""),
            "Pour un enfant : de 1,1 à 1,6 L",
            repere == Repere.AGE,
            { modele.changer { it.copy(repere = Repere.AGE) } },
        )
        Choix("Mon objectif", "Celui d’un médecin, par exemple", repere == Repere.PERSO, {
            val ml = perso.replace(',', '.').toDoubleOrNull()?.let { (it * 10).toInt() }?.takeIf { it in 500..5000 } ?: 1800
            modele.changer { it.copy(repere = Repere.PERSO, objectifMl = ml) }
        })
        if (repere == Repere.PERSO) {
            OutlinedTextField(
                value = perso,
                onValueChange = { v ->
                    perso = v
                    v.replace(',', '.').toDoubleOrNull()?.let { (it * 10).toInt() }?.takeIf { it in 500..5000 }?.let { ml ->
                        modele.changer { it.copy(objectifMl = ml) }
                    }
                },
                label = { Text("Par jour") },
                suffix = { Text("cl") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            "Repères de l’Agence européenne de sécurité des aliments (EFSA). Personne d’autre ne voit ce choix.",
            style = MaterialTheme.typography.bodySmall,
            color = n.gris,
        )
        Bascule("Jours de sport : + 0,5 L", "Les jours d’un rappel de sport", r.bonusSport, { oui -> modele.changer { it.copy(bonusSport = oui) } })

        TitreDeSection("Rappels")
        Bascule("Me rappeler de boire", "Seulement si je suis en retard sur le rythme", r.rappelsEau, { oui -> modele.changer { it.copy(rappelsEau = oui) } })
        if (r.rappelsEau) {
            Text("Ma journée", style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ChampHeure("Début", heureLocale(r.debut), { t ->
                    val m = minutesDe(t)
                    if (m < r.fin) modele.changer { it.copy(debut = m) }
                }, modifier = Modifier.weight(1f))
                ChampHeure("Fin", heureLocale(r.fin), { t ->
                    val m = minutesDe(t)
                    if (m > r.debut) modele.changer { it.copy(fin = m) }
                }, modifier = Modifier.weight(1f))
            }
            Text("Au plus souvent", style = MaterialTheme.typography.bodyLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(60, 90, 120, 180).forEach { m ->
                    FilterChip(
                        selected = r.ecart == m,
                        onClick = { modele.changer { it.copy(ecart = m) } },
                        label = { Text("toutes les ${Sante.heureDeMinutes(m)}") },
                    )
                }
            }
        }
    }
}

// ── Poids : l'objectif ─────────────────────────────────────────────

@Composable
fun ObjectifPoids(etat: EtatSante, modele: ModeleSante, onFermer: () -> Unit) {
    val n = nuancier()
    val r = etat.reglages
    var taille by rememberSaveable { mutableStateOf(r.tailleCm?.toString() ?: "") }
    var vise by rememberSaveable { mutableStateOf(r.poidsVise?.let { Sante.kg(it).removeSuffix(" kg") } ?: "") }
    var rythme by rememberSaveable { mutableStateOf(r.rythme) }
    var sportif by rememberSaveable { mutableStateOf(r.sportif) }
    var suivreTaille by rememberSaveable { mutableStateOf(r.suiviTaille) }
    val cm = taille.toIntOrNull()?.takeIf { it in 40..250 }
    /** Le suivi de taille demande le sexe et la taille déclarés. */
    val peutSuivre = r.sexe != null && cm != null
    val imcVise = if (kgViseOuNul(vise) != null && cm != null) Sante.imc(kgViseOuNul(vise)!!, cm) else null
    val kgVise = vise.replace(',', '.').toDoubleOrNull()?.takeIf { it in 20.0..300.0 }
    val minimum = cm?.let { Sante.poidsMinimum(it) }
    val tropBas = kgVise != null && minimum != null && kgVise < minimum
    val actuel = Sante.moyenneDeLaSemaine(etat.pesees, etat.maintenant) ?: etat.pesees.maxByOrNull { it.quand }?.kg
    val portee = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (taille.isBlank() && r.healthConnect) {
            modele.tailleDeHealthConnect()?.let { taille = it.toString() }
        }
    }

    fun vers(rythme: Rythme): String? {
        val a = actuel ?: return null
        val v = kgVise ?: return null
        val semaines = Sante.semainesPourAtteindre(a, v, rythme) ?: return null
        if (semaines == 0) return "Déjà atteint"
        val date = etat.aujourdHui.plus(DatePeriod(days = semaines * 7))
        val moitie = when {
            date.dayOfMonth <= 10 -> "début"
            date.dayOfMonth <= 20 -> "mi-"
            else -> "fin"
        }
        val mois = MOIS[date.monthNumber - 1]
        return if (moitie == "mi-") "Vers mi-$mois" else "Vers $moitie $mois"
    }

    PleinEcran("Poids, taille et objectif", onFermer) {
        OutlinedTextField(
            value = taille,
            onValueChange = { taille = it.filter(Char::isDigit).take(3) },
            label = { Text("Taille") },
            suffix = { Text("cm") },
            supportingText = { Text((cm?.let { tailleEnMetres(it) + " · " } ?: "") + "la même que dans Mon profil") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        Bascule(
            "Suivre ma taille",
            if (peutSuivre) "Des mesures datées et leur courbe, dans un onglet Taille."
            else "Indiquez d’abord votre ${if (r.sexe == null) "sexe" else "taille"} dans Mon profil.",
            suivreTaille && peutSuivre,
            { suivreTaille = it },
            enabled = peutSuivre,
        )
        if (!etat.mineur && cm != null) {
            // Le poids conseillé : la corpulence normale pour cette taille, et Lorentz s'il y a le sexe.
            val bas = Sante.poidsMinimum(cm)
            val haut = Sante.poidsMaximum(cm)
            val ideal = Sante.poidsIdeal(cm, r.sexe)
            CarteFoyer(couleurBordure = couleurImc(org.myhousehold.core.CategorieImc.NORMALE)) {
                Text("Poids conseillé", style = MaterialTheme.typography.titleSmall)
                Text("Corpulence normale pour $cm cm : ${unChiffre(bas)} – ${unChiffre(haut)} kg", style = MaterialTheme.typography.bodyMedium)
                Text("IMC de 18,5 à 24,9", style = MaterialTheme.typography.bodySmall, color = n.gris)
                if (ideal != null) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(Sante.kg(ideal), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "selon la formule de Lorentz, ${if (r.sexe == org.myhousehold.core.Sexe.HOMME) "homme" else "femme"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = n.gris,
                            )
                        }
                        if (kgVise != ideal) {
                            TextButton(onClick = { vise = Sante.kg(ideal).removeSuffix(" kg") }) { Text("Prendre ce poids") }
                        }
                    }
                } else if (r.sexe == null) {
                    Text("Indiquez votre sexe dans Mon profil pour un poids conseillé plus précis.", style = MaterialTheme.typography.bodySmall, color = n.gris)
                }
            }
        }
        OutlinedTextField(
            value = vise,
            onValueChange = { vise = it },
            label = { Text("Poids visé") },
            suffix = { Text("kg") },
            supportingText = {
                when {
                    tropBas -> Text("Sous un IMC de 18,5 : au moins ${Sante.kg(minimum!!)}.", color = n.rouge)
                    imcVise != null -> Text("IMC ${unChiffre(imcVise)} — ${Sante.corpulenceEnClair(imcVise).lowercase()}")
                    else -> Text("Facultatif")
                }
            },
            isError = tropBas,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        if (imcVise != null && !etat.mineur) RegletteImc(imcVise)
        TitreDeSection("Rythme")
        Choix("Doux — 0,25 kg par semaine", vers(Rythme.DOUX), rythme == Rythme.DOUX, { rythme = Rythme.DOUX })
        Choix("Régulier — 0,5 kg par semaine", vers(Rythme.REGULIER), rythme == Rythme.REGULIER, { rythme = Rythme.REGULIER })
        Choix("Sans date", "Juste la courbe et la ligne de l’objectif", rythme == Rythme.SANS_DATE, { rythme = Rythme.SANS_DATE })
        Bascule(
            "Je fais du sport régulièrement",
            "L’IMC ne distingue pas le muscle de la graisse : à lire avec prudence.",
            sportif,
            { sportif = it },
        )
        CarteFoyer(couleurFond = n.douce) {
            Text(
                "Un poids visé sous un IMC de 18,5 n’est pas proposé. Pour les moins de 18 ans, ni objectif ni IMC d’adulte : seulement la courbe, si un parent l’active.",
                style = MaterialTheme.typography.bodySmall,
                color = n.encreDouce,
            )
        }
        Button(
            onClick = {
                portee.launch {
                    modele.changer {
                        it.copy(
                            tailleCm = cm,
                            poidsVise = if (vise.isBlank()) null else kgVise,
                            rythme = rythme,
                            sportif = sportif,
                            suiviTaille = suivreTaille && peutSuivre,
                        )
                    }
                    onFermer()
                }
            },
            enabled = !tropBas && (vise.isBlank() || kgVise != null) && (taille.isBlank() || cm != null),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Enregistrer") }
    }
}

/** Le poids visé saisi, s'il est lisible. */
private fun kgViseOuNul(vise: String): Double? = vise.replace(',', '.').toDoubleOrNull()?.takeIf { it in 20.0..300.0 }

private val MOIS = listOf("janvier", "février", "mars", "avril", "mai", "juin", "juillet", "août", "septembre", "octobre", "novembre", "décembre")

// ── Sport : un rappel ──────────────────────────────────────────────

@Composable
fun EditeurRappel(
    rappel: RappelSport?,
    position: Int,
    onEnregistrer: (RappelSport) -> Unit,
    onSupprimer: (String) -> Unit,
    onFermer: () -> Unit,
) {
    val n = nuancier()
    var nom by rememberSaveable { mutableStateOf(rappel?.nom ?: "") }
    var jours by rememberSaveable { mutableStateOf(rappel?.jours ?: 0b0010101) }
    var meme by rememberSaveable { mutableStateOf(rappel?.memeHeure ?: true) }
    val heures = remember { mutableStateListOf<String>().apply { addAll((0..6).map { rappel?.heure(it) ?: "18:30" }) } }
    var confirmer by remember { mutableStateOf(false) }

    PleinEcran(if (rappel == null) "Nouveau rappel" else "Rappel de sport", onFermer) {
        OutlinedTextField(
            value = nom,
            onValueChange = { nom = it.take(60) },
            label = { Text("Nom") },
            placeholder = { Text("Course à pied, étirements…") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        TitreDeSection("Les jours")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Sante.LETTRES.forEachIndexed { i, l ->
                val oui = Sante.prevuCeJour(jours, i)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(if (oui) n.accent else Color.Transparent, CircleShape)
                        .border(1.dp, if (oui) n.accent else n.traitNet, CircleShape)
                        .clickable(role = Role.Checkbox, onClickLabel = Sante.JOURS[i]) { jours = jours xor (1 shl i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(l, fontWeight = FontWeight.SemiBold, color = if (oui) n.accentEncre else n.encreDouce)
                }
            }
        }
        TitreDeSection("L’heure")
        Choix("La même chaque jour", null, meme, { meme = true })
        Choix("Une heure par jour", "Par exemple plus tard le week-end", !meme, { meme = false })
        if (meme) {
            ChampHeure("Heure", heureLocale(Sante.minutesDe(heures[0])), { t ->
                val h = "${t.hour}:${t.minute.toString().padStart(2, '0')}"
                for (i in 0..6) heures[i] = h
            })
        } else {
            (0..6).filter { Sante.prevuCeJour(jours, it) }.forEach { i ->
                ChampHeure(Sante.JOURS[i].replaceFirstChar { it.uppercase() }, heureLocale(Sante.minutesDe(heures[i])), { t ->
                    heures[i] = "${t.hour}:${t.minute.toString().padStart(2, '0')}"
                })
            }
        }
        Spacer(Modifier.height(4.dp))
        Button(
            onClick = {
                val liste = if (meme) List(7) { heures[0] } else heures.toList()
                onEnregistrer(
                    RappelSport(
                        id = rappel?.id ?: UUID.randomUUID().toString(),
                        nom = nom.trim(),
                        jours = jours,
                        heures = liste,
                        memeHeure = meme,
                        actif = rappel?.actif ?: true,
                        position = rappel?.position ?: position,
                    ),
                )
            },
            enabled = nom.isNotBlank() && jours != 0,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Enregistrer") }
        if (rappel != null) {
            OutlinedButton(onClick = { confirmer = true }, modifier = Modifier.fillMaxWidth()) { Text("Supprimer", color = n.rouge) }
        }
    }
    if (confirmer && rappel != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmer = false },
            title = { Text("Supprimer « ${rappel.nom} » ?") },
            confirmButton = { TextButton(onClick = { onSupprimer(rappel.id) }) { Text("Supprimer") } },
            dismissButton = { TextButton(onClick = { confirmer = false }) { Text("Annuler") } },
        )
    }
}

// ── Qui voit quoi ──────────────────────────────────────────────────

@Composable
fun QuiVoitQuoi(etat: EtatSante, modele: ModeleSante, onFermer: () -> Unit) {
    val n = nuancier()
    val r = etat.reglages
    val enfants by modele.enfants.collectAsState()
    val adultes by modele.adultes.collectAsState()
    val portee = rememberCoroutineScope()
    var hcAutorise by remember { mutableStateOf<Boolean?>(null) }
    val demande = rememberLauncherForActivityResult(EchangeHealthConnect.demande()) { accordees ->
        val oui = accordees.containsAll(EchangeHealthConnect.PERMISSIONS)
        hcAutorise = oui
        modele.choisirHealthConnect(oui)
    }

    LaunchedEffect(etat.lie) { if (etat.lie) modele.chargerEnfants() }
    LaunchedEffect(Unit) { hcAutorise = modele.healthConnectAutorise() }

    PleinEcran("Qui voit quoi", onFermer) {
        Text("Tout est privé au départ. Chacun choisit ce qui est montré au foyer.", style = MaterialTheme.typography.bodyMedium, color = n.gris)
        if (!etat.lie) {
            Text("Sans serveur, rien ne quitte ce téléphone.", style = MaterialTheme.typography.bodyMedium, color = n.gris)
        }
        val suivi = etat.suivi
        if (etat.mineur && suivi != null) {
            CarteFoyer(couleurFond = n.douce) {
                Text(
                    if (suivi.noms.isEmpty()) "Personne ne vous suit pour l’instant."
                    else "Suivi par : ${suivi.noms.joinToString(", ")}. " +
                        listOfNotNull("ce que vous buvez".takeIf { suivi.boire }, "vos rappels de sport".takeIf { suivi.sport }, "la courbe de poids".takeIf { suivi.poids })
                            .let { if (it.isEmpty()) "Ces adultes ne voient rien pour l’instant." else "Ils voient " + it.joinToString(", ") + "." },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        listOf(
            Triple("Ce que je bois", r.partageBoire) { oui: Boolean -> modele.changer { it.copy(partageBoire = oui) } },
            Triple(if (etat.mineur) "Ma courbe de poids" else "Mon poids et mon objectif", r.partagePoids) { oui: Boolean -> modele.changer { it.copy(partagePoids = oui) } },
            Triple("Mes rappels de sport", r.partageSport) { oui: Boolean -> modele.changer { it.copy(partageSport = oui) } },
        ).forEach { (titre, oui, changer) ->
            Text(titre, style = MaterialTheme.typography.bodyLarge)
            Deux("Moi seulement", "Le foyer", oui, { changer(it) }, enabled = etat.lie)
        }

        if (etat.lie && enfants.isNotEmpty()) {
            TitreDeSection("Les enfants")
            enfants.forEach { e -> CarteEnfant(e, adultes, modele) }
        }

        TitreDeSection("Health Connect")
        if (!modele.healthConnectDisponible()) {
            Text("Health Connect n’est pas installé sur ce téléphone.", style = MaterialTheme.typography.bodyMedium, color = n.gris)
        } else {
            Bascule(
                "Échanger avec Health Connect",
                "Ce qu’une autre app enregistre arrive ici, et inversement",
                r.healthConnect && hcAutorise != false,
                { oui ->
                    if (oui) {
                        portee.launch {
                            if (modele.healthConnectAutorise()) {
                                hcAutorise = true
                                modele.choisirHealthConnect(true)
                            } else {
                                demande.launch(EchangeHealthConnect.PERMISSIONS)
                            }
                        }
                    } else {
                        modele.choisirHealthConnect(false)
                    }
                },
            )
            listOf("Hydratation" to "lire et écrire", "Poids" to "lire et écrire", "Taille" to "lire").forEach { (quoi, comment) ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(quoi, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text(comment, style = MaterialTheme.typography.bodyMedium, color = n.gris)
                }
            }
            Text(
                "Rien d’autre. Ça reste sur le téléphone, et sur le serveur du foyer s’il y en a un.",
                style = MaterialTheme.typography.bodySmall,
                color = n.gris,
            )
        }
    }
}

@Composable
private fun CarteEnfant(e: EnfantSuivi, adultes: List<Pair<String, String>>, modele: ModeleSante) {
    val n = nuancier()
    fun envoyer(suivants: List<String> = e.suivants.map { it.first }, boire: Boolean = e.boire, sport: Boolean = e.sport, poids: Boolean = e.poids) {
        modele.reglerEnfant(
            e.id,
            JSONObject().put("followers", JSONArray(suivants)).put("drinks", boire).put("sport", sport).put("weight", poids),
        )
    }
    CarteFoyer {
        Text(e.prenom + (e.age?.let { " · $it ans" } ?: ""), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text("Suivi par", style = MaterialTheme.typography.bodySmall, color = n.gris)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            adultes.forEach { (id, prenom) ->
                val suit = e.suivants.any { it.first == id }
                FilterChip(
                    selected = suit,
                    onClick = {
                        val ids = e.suivants.map { it.first }
                        envoyer(suivants = if (suit) ids - id else ids + id)
                    },
                    label = { Text(prenom) },
                )
            }
        }
        Bascule("Boire", null, e.boire, { envoyer(boire = it) })
        Bascule("Sport", null, e.sport, { envoyer(sport = it) })
        Bascule("Poids", "Courbe seulement, sans IMC ni objectif", e.poids, { envoyer(poids = it) })
    }
}
