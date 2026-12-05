package org.myhousehold.app.ui.stock

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.myhousehold.app.conteneur
import org.myhousehold.app.ui.commun.BoutonCarre
import org.myhousehold.app.ui.commun.EnTete
import org.myhousehold.app.ui.commun.EtatDeLigne
import org.myhousehold.app.ui.commun.EtatVide
import org.myhousehold.app.ui.commun.Etiquette
import org.myhousehold.app.ui.commun.Rang
import org.myhousehold.app.ui.commun.TitreDeGroupe
import org.myhousehold.app.ui.commun.TonDeBouton
import org.myhousehold.app.ui.commun.couleurDe
import org.myhousehold.app.ui.theme.FormeBouton
import org.myhousehold.app.ui.theme.nuancier
import org.myhousehold.core.ArticleDeStock
import org.myhousehold.core.TableauDeStock
import org.myhousehold.core.peremptionEnClair

/**
 * Le plugin Gestion de stock, au style du site : le tableau choisi en
 * titre, les tableaux en onglets, trois compteurs qui filtrent, puis les
 * articles par groupe. Chaque ligne a « Entrée », « Sortie » et la
 * corbeille ; une ligne qui demande d'agir prend la couleur de son état :
 * rouge à racheter ou périmé, ambre bientôt périmé.
 */
@Composable
fun EcranStock(
    modele: ModeleStock,
    onNouvelArticle: (tableauId: String, code: String?) -> Unit,
    onOuvrirArticle: (String) -> Unit,
    onDeclarerSortie: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val etat by modele.etat.collectAsStateWithLifecycle()
    var tableauEnEdition by remember { mutableStateOf<TableauDeStock?>(null) }
    var nouveauTableau by remember { mutableStateOf(false) }
    var mouvement by remember { mutableStateOf<Pair<ArticleDeStock, SensDuMouvement>?>(null) }
    var scanner by remember { mutableStateOf(false) }
    var codeInconnu by remember { mutableStateOf<String?>(null) }
    var codeALier by remember { mutableStateOf<String?>(null) }
    var aSupprimer by remember { mutableStateOf<ArticleDeStock?>(null) }
    var menu by remember { mutableStateOf(false) }
    val retirerEnScannant by LocalContext.current.conteneur.preferences.retirerEnScannant.collectAsStateWithLifecycle()
    var gestionGroupes by remember { mutableStateOf(false) }
    val tableau = etat.tableaux.firstOrNull { it.id == etat.choisi }

    Column(modifier = modifier.fillMaxSize()) {
        EnTete(
            titre = tableau?.nom ?: "Stock",
            vignette = if (tableau != null) ({ VignetteStock(tableau.icone, tableau.couleur ?: "#0F766E", taille = 36, image = tableau.image) }) else null,
            onAjouter = if (etat.peutGerer && tableau != null) ({ onNouvelArticle(tableau.id, null) }) else null,
            descriptionAjout = "Nouvel article",
        ) {
            // Scanner : sortir l'article, lier le code, ou créer un article à partir de lui.
            if (retirerEnScannant && (etat.peutFaire && etat.articles.isNotEmpty() || etat.peutGerer)) {
                BoutonCarre(Icons.Outlined.QrCodeScanner, "Lire un code-barres", { scanner = true })
            }
            val sortie = etat.peutFaire && etat.articles.isNotEmpty()
            val reglages = etat.peutGerer && tableau != null
            if (sortie || reglages) {
                Box {
                    BoutonCarre(Icons.Outlined.MoreVert, "Plus d’actions", { menu = true })
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        if (sortie) {
                            DropdownMenuItem(text = { Text("Déclarer une sortie") }, onClick = {
                                menu = false
                                onDeclarerSortie()
                            })
                        }
                        if (reglages) {
                            DropdownMenuItem(text = { Text("Modifier le tableau") }, onClick = {
                                menu = false
                                tableauEnEdition = tableau
                            })
                            DropdownMenuItem(text = { Text("Groupes du tableau") }, onClick = {
                                menu = false
                                gestionGroupes = true
                            })
                        }
                    }
                }
            }
        }

        PucesDeTableaux(
            tableaux = etat.tableaux,
            choisi = etat.choisi,
            onChoisir = modele::choisir,
            onModifier = { if (etat.peutGerer) tableauEnEdition = it },
            onNouveau = if (etat.peutGerer) ({ nouveauTableau = true }) else null,
        )

        if (!etat.chargement && etat.tableaux.isEmpty()) {
            EtatVide(
                titre = "Aucun tableau",
                explication = "Créez-en un — le garde-manger, la salle de bain, la cave… — puis ajoutez-y des articles.",
            )
            return@Column
        }

        // Les compteurs filtrent : un appui sur le compteur actif revient à tout.
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val n = nuancier()
            FiltreStock.entries.forEach { f ->
                Compteur(
                    nombre = etat.combien(f),
                    libelle = when (f) {
                        FiltreStock.TOUT -> if (etat.combien(f) > 1) "articles" else "article"
                        FiltreStock.A_RACHETER -> "à racheter"
                        FiltreStock.BIENTOT_PERIME -> "bientôt périmé"
                    },
                    couleur = when (f) {
                        FiltreStock.TOUT -> n.accent
                        FiltreStock.A_RACHETER -> n.rouge
                        FiltreStock.BIENTOT_PERIME -> n.alerte
                    },
                    actif = etat.filtre == f,
                    onClick = { modele.filtrer(if (etat.filtre == f) FiltreStock.TOUT else f) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (etat.visibles.isEmpty()) {
            EtatVide(
                titre = if (etat.duTableau.isEmpty()) "Tableau vide" else "Rien ici",
                explication = if (etat.duTableau.isEmpty()) {
                    "Ajoutez un article avec « + »."
                } else {
                    "Aucun article de ce tableau dans ce filtre."
                },
            )
            return@Column
        }

        LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp)) {
            etat.sections.forEach { (groupe, articles) ->
                if (etat.groupesDuTableau.isNotEmpty()) {
                    item(key = "groupe-" + (groupe?.id ?: "sans")) {
                        TitreDeGroupe(
                            groupe?.nom ?: "Sans groupe",
                            groupe?.couleur?.let(::couleurDe) ?: nuancier().traitNet,
                            compte = articles.size,
                        )
                    }
                }
                items(articles, key = { it.id }) { article ->
                    LigneArticle(
                        article = article,
                        etat = etat,
                        onOuvrir = { onOuvrirArticle(article.id) },
                        onMouvement = { sens -> mouvement = article to sens },
                        onSupprimer = { aSupprimer = article },
                    )
                }
            }
        }
    }

    aSupprimer?.let { article ->
        AlertDialog(
            onDismissRequest = { aSupprimer = null },
            title = { Text("Supprimer « ${article.nom} » ?") },
            text = { Text("L’article et ses entrées et sorties disparaissent du tableau.") },
            confirmButton = {
                TextButton(onClick = {
                    modele.supprimerArticle(article.id)
                    aSupprimer = null
                }) { Text("Supprimer", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { aSupprimer = null }) { Text("Annuler") } },
        )
    }

    if (scanner) {
        ScanneurDeCode(
            titre = "Scanner un code",
            consigne = "Visez le code-barres ou le QR code de l’article.",
            onLu = { code ->
                scanner = false
                val article = etat.articles.firstOrNull { it.codeBarres == code }
                if (article != null && etat.peutFaire) mouvement = article to SensDuMouvement.SORTIE else if (article == null) codeInconnu = code
            },
            onFermer = { scanner = false },
        )
    }

    codeInconnu?.let { code ->
        AlertDialog(
            onDismissRequest = { codeInconnu = null },
            title = { Text("Code inconnu") },
            text = { Text("Aucun article n’a le code $code.") },
            confirmButton = {
                if (etat.peutGerer) {
                    TextButton(onClick = {
                        codeInconnu = null
                        (etat.choisi ?: etat.tableaux.firstOrNull()?.id)?.let { onNouvelArticle(it, code) }
                    }) { Text("Nouvel article") }
                }
            },
            dismissButton = {
                Row {
                    if (etat.peutGerer && etat.articles.isNotEmpty()) {
                        TextButton(onClick = {
                            codeInconnu = null
                            codeALier = code
                        }) { Text("Lier à un article") }
                    }
                    TextButton(onClick = {
                        codeInconnu = null
                        scanner = true
                    }) { Text("Rescanner") }
                }
            },
        )
    }

    codeALier?.let { code ->
        AlertDialog(
            onDismissRequest = { codeALier = null },
            title = { Text("Lier le code à…") },
            text = {
                LazyColumn {
                    items(etat.articles.sortedBy { it.nom }, key = { it.id }) { a ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    modele.lierCode(a, code)
                                    codeALier = null
                                }
                                .padding(vertical = 8.dp),
                        ) {
                            VignetteStock(a.icone, a.couleur, image = a.image, taille = 32)
                            Column(modifier = Modifier.padding(start = 12.dp)) {
                                Text(a.nom, style = MaterialTheme.typography.bodyLarge)
                                val tableau = etat.tableaux.firstOrNull { it.id == a.tableauId }?.nom
                                Text(
                                    listOfNotNull(tableau, a.codeBarres?.let { "a déjà un code" }).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { codeALier = null }) { Text("Annuler") } },
        )
    }

    mouvement?.let { (article, sens) ->
        // L'article à jour : une autre entrée a pu passer entre-temps.
        val actuel = etat.articles.firstOrNull { it.id == article.id } ?: article
        FeuilleMouvement(
            article = actuel,
            sens = sens,
            onDeclarer = { combien, raison -> modele.declarer(actuel, sens, combien, raison) },
            onFermer = { mouvement = null },
        )
    }

    if (gestionGroupes) {
        etat.tableaux.firstOrNull { it.id == etat.choisi }?.let { tableau ->
            DialogueGroupes(
                tableau = tableau,
                groupes = etat.groupesDuTableau,
                articles = etat.duTableau,
                onEnregistrer = modele::enregistrerGroupe,
                onSupprimer = modele::supprimerGroupe,
                onDeplacer = modele::deplacerGroupe,
                onFermer = { gestionGroupes = false },
            )
        }
    }

    if (nouveauTableau || tableauEnEdition != null) {
        DialogueTableau(
            tableau = tableauEnEdition,
            articles = tableauEnEdition?.let { t -> etat.articles.count { it.tableauId == t.id } } ?: 0,
            onEnregistrer = { modele.enregistrerTableau(it) },
            onSupprimer = { modele.supprimerTableau(it) },
            onFermer = {
                nouveauTableau = false
                tableauEnEdition = null
            },
        )
    }
}

/** Les tableaux, en onglets qui défilent ; un appui long en modifie un. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PucesDeTableaux(
    tableaux: List<TableauDeStock>,
    choisi: String?,
    onChoisir: (String) -> Unit,
    onModifier: ((TableauDeStock) -> Unit)? = null,
    onNouveau: (() -> Unit)? = null,
    compteurs: Map<String, Int> = emptyMap(),
) {
    val n = nuancier()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tableaux.forEach { t ->
            val actif = t.id == choisi
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(42.dp)
                    .clip(FormeBouton)
                    .background(if (actif) n.accentDoux else n.surface)
                    .border(1.dp, if (actif) n.accent else n.trait, FormeBouton)
                    .combinedClickable(
                        role = Role.Tab,
                        onClick = { onChoisir(t.id) },
                        onLongClick = onModifier?.let { { it(t) } },
                        onLongClickLabel = onModifier?.let { "Modifier le tableau" },
                    )
                    .padding(start = 5.dp, end = 12.dp),
            ) {
                VignetteStock(t.icone, t.couleur ?: "#0F766E", taille = 30, image = t.image)
                Text(
                    t.nom + (compteurs[t.id]?.takeIf { it > 0 }?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (actif) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
        if (onNouveau != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(42.dp)
                    .clip(FormeBouton)
                    .border(1.dp, n.traitNet, FormeBouton)
                    .clickable(role = Role.Button, onClickLabel = "Nouveau tableau", onClick = onNouveau)
                    .padding(horizontal = 12.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = n.encreDouce)
                Text("Tableau", style = MaterialTheme.typography.bodyMedium, color = n.encreDouce, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}

/** Un compteur qui filtre : combien, et de quoi. */
@Composable
private fun Compteur(nombre: Int, libelle: String, couleur: Color, actif: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val n = nuancier()
    val forme = RoundedCornerShape(8.dp)
    Column(
        modifier = modifier
            .clip(forme)
            .background(n.surface)
            .border(if (actif) 2.dp else 1.dp, if (actif) n.accent else n.trait, forme)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp),
    ) {
        Text(nombre.toString(), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = couleur)
        Text(libelle, style = MaterialTheme.typography.bodySmall, color = n.encreDouce, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Une ligne : la vignette, le nom, le détail et l'état dessous ; puis la
 * quantité et les trois gestes. Le nom ouvre la fiche.
 */
@Composable
private fun LigneArticle(
    article: ArticleDeStock,
    etat: EtatStock,
    onOuvrir: () -> Unit,
    onMouvement: (SensDuMouvement) -> Unit,
    onSupprimer: () -> Unit,
) {
    val n = nuancier()
    val peremption = article.peremption?.let { peremptionEnClair(it, etat.aujourdHui) }
    val rouge = article.aRacheter || article.perime(etat.aujourdHui)
    val ambre = !rouge && article.bientotPerime(etat.aujourdHui)
    Rang(
        etat = when {
            rouge -> EtatDeLigne.ROUGE
            ambre -> EtatDeLigne.AMBRE
            else -> null
        },
        onClick = onOuvrir,
    ) {
        Row(verticalAlignment = Alignment.Top) {
            VignetteStock(article.icone, article.couleur, image = article.image, taille = 40)
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Text(article.nom, style = MaterialTheme.typography.bodyLarge)
                article.detail?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        it.lineSequence().first(),
                        style = MaterialTheme.typography.bodySmall,
                        color = n.gris,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                when {
                    article.aRacheter -> Etiquette("À racheter", n.rougeDoux, n.rouge, Modifier.padding(top = 4.dp))
                    peremption != null && (rouge || ambre) -> Etiquette(
                        peremption.texte,
                        if (rouge) n.rougeDoux else n.alerteFond,
                        if (rouge) n.rouge else n.alerte,
                        Modifier.padding(top = 4.dp),
                    )
                    peremption != null -> Text(
                        "Périme en " + peremption.texte.replaceFirstChar { it.lowercase() },
                        style = MaterialTheme.typography.bodySmall,
                        color = n.gris,
                    )
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 52.dp, top = 8.dp)) {
            Text(
                article.quantite.toString(),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (article.aRacheter) n.rouge else n.encre,
            )
            article.minimum?.let {
                Text("/ min $it", style = MaterialTheme.typography.bodySmall, color = n.gris, modifier = Modifier.padding(start = 4.dp))
            }
            Spacer(Modifier.weight(1f))
            if (etat.peutFaire) {
                BoutonCarre(Icons.AutoMirrored.Outlined.Login, "Entrée : ${article.nom}", { onMouvement(SensDuMouvement.ENTREE) }, ton = TonDeBouton.ACCENT, taille = 40.dp)
                Spacer(Modifier.width(6.dp))
                BoutonCarre(
                    Icons.AutoMirrored.Outlined.Logout,
                    "Sortie : ${article.nom}",
                    { onMouvement(SensDuMouvement.SORTIE) },
                    enabled = article.quantite > 0,
                    taille = 40.dp,
                )
            }
            if (etat.peutGerer) {
                Spacer(Modifier.width(6.dp))
                BoutonCarre(Icons.Outlined.Delete, "Supprimer : ${article.nom}", onSupprimer, ton = TonDeBouton.DANGER, taille = 40.dp)
            }
        }
    }
}
