package org.myhousehold.app.ui.reglages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import org.myhousehold.app.ui.theme.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.myhousehold.app.ui.commun.CarteFoyer
import org.myhousehold.app.ui.commun.ChampDate
import org.myhousehold.app.ui.commun.ChoixDePhoto
import org.myhousehold.app.ui.commun.TitreDeSection
import org.myhousehold.app.ui.commun.couleurDe
import org.myhousehold.app.ui.commun.ChoixDeCouleur
import org.myhousehold.app.ui.commun.enregistrerPhoto
import org.myhousehold.app.ui.theme.ChoixSegmente
import org.myhousehold.core.Sexe
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType

private val COULEURS = listOf(
    "#0F766E", "#6D28D9", "#B45309", "#15803D", "#BE185D", "#1D4ED8", "#9A3412",
)

/**
 * Mon profil : prénom, nom, date de naissance, sexe et taille, couleur.
 *
 * Le **statut** y figure, affiché et non modifiable : personne ne change
 * son propre statut, et les statuts eux-mêmes se configurent sur
 * l'interface web du serveur. L'écran le dit, plutôt que d'afficher un
 * champ grisé sans explication.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranProfil(
    modele: ModeleReglages,
    onFerme: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val etat by modele.etat.collectAsStateWithLifecycle()
    val moi = etat.moi

    var prenom by remember { mutableStateOf("") }
    var nom by remember { mutableStateOf("") }
    var dateDeNaissance by remember { mutableStateOf<LocalDate?>(null) }
    val contexte = LocalContext.current
    val portee = rememberCoroutineScope()
    var couleur by remember { mutableStateOf(COULEURS.first()) }
    var charge by remember { mutableStateOf(false) }
    val reglagesSante by modele.reglagesSante.collectAsStateWithLifecycle()
    var sexe by remember { mutableStateOf<Sexe?>(null) }
    var taille by remember { mutableStateOf("") }
    val tailleCm = taille.trim().toIntOrNull()
    val tailleInvalide = taille.isNotBlank() && (tailleCm == null || tailleCm !in 40..250)

    LaunchedEffect(moi?.id) {
        val membre = moi ?: return@LaunchedEffect
        if (charge) return@LaunchedEffect
        prenom = membre.prenom
        nom = membre.nom
        dateDeNaissance = membre.dateDeNaissance
        couleur = membre.couleur
        sexe = reglagesSante.sexe
        taille = reglagesSante.tailleCm?.toString().orEmpty()
        charge = true
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Mon profil") },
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
            // La photo s'enregistre dès qu'elle est choisie : la perdre
            // en oubliant « Enregistrer » serait frustrant.
            ChoixDePhoto(
                photo = moi?.photo,
                initiales = (prenom.take(1) + nom.take(1)).uppercase(),
                couleur = couleurDe(couleur),
                libelle = "Changer la photo",
                onImage = { image ->
                    portee.launch { modele.changerPhoto(enregistrerPhoto(contexte, image)) }
                },
                onRetirer = { modele.changerPhoto(null) },
            )

            OutlinedTextField(
                value = prenom,
                onValueChange = { prenom = it },
                label = { Text("Prénom") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = nom,
                onValueChange = { nom = it },
                label = { Text("Nom") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            ChampDate(
                libelle = "Date de naissance",
                valeur = dateDeNaissance,
                onChange = { dateDeNaissance = it },
                facultative = true,
                aide = "Facultative : personne n’est obligé de la déclarer.",
            )

            // Facultatifs : sans eux, Santé ne montre ni IMC ni poids de forme.
            TitreDeSection("Sexe")
            ChoixSegmente(
                options = listOf(Sexe.FEMME to "Femme", Sexe.HOMME to "Homme", null to "Non précisé"),
                choisi = sexe,
                onChoix = { sexe = it },
            )
            OutlinedTextField(
                value = taille,
                onValueChange = { t -> taille = t.filter { it.isDigit() }.take(3) },
                label = { Text("Taille") },
                suffix = { Text("cm") },
                singleLine = true,
                isError = tailleInvalide,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = {
                    Text(
                        if (tailleInvalide) "Entre 40 et 250 cm."
                        else "Facultatifs, mais nécessaires pour l’IMC, le poids de forme et le suivi de taille.",
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )

            TitreDeSection("Couleur")
            ChoixDeCouleur(couleur, COULEURS, onChoix = { couleur = it }, taille = 36)

            TitreDeSection("Statut")
            CarteFoyer {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        moi?.statut?.nom ?: "—",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        "non modifiable ici",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    "Les statuts et leurs droits se configurent sur l’interface web du serveur, " +
                        "par un compte qui en a le droit.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        Button(
            onClick = {
                modele.enregistrerProfil(prenom, nom, dateDeNaissance, couleur, sexe, tailleCm)
                onFerme()
            },
            enabled = prenom.isNotBlank() && !tailleInvalide,
            modifier = Modifier.fillMaxWidth().padding(20.dp),
        ) {
            Text("Enregistrer")
        }
    }
}
