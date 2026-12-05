package org.myhousehold.app.ui.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.myhousehold.app.donnees.DepotFoyer
import org.myhousehold.app.donnees.DepotStock
import org.myhousehold.core.Droit
import org.myhousehold.core.Sortie
import org.myhousehold.core.ArticleDeStock
import org.myhousehold.app.ui.commun.ApparenceDIcone
import org.myhousehold.app.ui.commun.SorteDIcone
import org.myhousehold.core.COULEURS_DE_STOCK
import org.myhousehold.core.GroupeDeStock
import org.myhousehold.core.MouvementDeStock
import org.myhousehold.core.TableauDeStock

data class EtatArticle(
    val chargee: Boolean = false,
    val id: String? = null,
    val tableaux: List<TableauDeStock> = emptyList(),
    val tableauId: String = "",
    val groupes: List<GroupeDeStock> = emptyList(),
    val groupeId: String? = null,
    val codeBarres: String = "",
    /** « Ce code est déjà celui de… » : affiché sous le champ. */
    val erreurCode: String? = null,
    val nom: String = "",
    val apparence: ApparenceDIcone = ApparenceDIcone(SorteDIcone.ICONE, "boite", couleur = COULEURS_DE_STOCK.first()),
    val quantite: Int = 1,
    val avecMinimum: Boolean = false,
    val minimum: Int = 1,
    val peremption: LocalDate? = null,
    val lien: String = "",
    val detail: String = "",
    val position: Int = 0,
    val enregistre: Boolean = false,
) {
    val valide: Boolean get() = nom.isNotBlank() && tableauId.isNotBlank() && apparence.valide
    val groupesDuTableau: List<GroupeDeStock> get() = groupes.filter { it.tableauId == tableauId }.sortedBy { it.position }
}

/** Nouvel article d'un tableau, ou un article à modifier. */
class ModeleArticle(
    private val stock: DepotStock,
    depot: DepotFoyer,
    private val articleId: String?,
    tableauId: String?,
    codeInitial: String? = null,
) : ViewModel() {
    private val _etat = MutableStateFlow(EtatArticle(tableauId = tableauId.orEmpty(), codeBarres = codeInitial.orEmpty()))
    val etat: StateFlow<EtatArticle> = _etat.asStateFlow()

    /** Ce qui est entré et sorti de l'article, et pourquoi. */
    val historique: StateFlow<List<MouvementDeStock>> =
        (articleId?.let { stock.mouvements(it) } ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** L'article tel qu'il est maintenant : son stock change par les entrées et les sorties. */
    val article: StateFlow<ArticleDeStock?> =
        (articleId?.let { id -> stock.articles.map { l -> l.firstOrNull { it.id == id } } } ?: flowOf(null))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Modifier ou supprimer l'article demande le droit de gérer les tâches. */
    val peutGerer: StateFlow<Boolean> = depot.moi.map { it?.statut?.permet(Droit.GERER_LES_TACHES) ?: true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    /** Déclarer une entrée ou une sortie demande le droit de faire les tâches. */
    val peutFaire: StateFlow<Boolean> = depot.moi.map { it?.statut?.permet(Droit.FAIRE_LES_TACHES) ?: true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun declarer(sens: SensDuMouvement, combien: Int, raison: String) {
        val a = article.value ?: return
        if (combien < 1) return
        viewModelScope.launch {
            when (sens) {
                SensDuMouvement.ENTREE -> stock.entree(a.id, combien, raison)
                SensDuMouvement.SORTIE -> stock.sortie(Sortie(mapOf(a.id to combien.coerceAtMost(a.quantite)), raison))
            }
        }
    }

    init {
        viewModelScope.launch {
            val tableaux = stock.tableaux.first()
            val groupes = stock.groupes.first()
            val a = articleId?.let { stock.article(it) }
            _etat.update { e ->
                if (a == null) {
                    e.copy(chargee = true, tableaux = tableaux, groupes = groupes, tableauId = e.tableauId.ifBlank { tableaux.firstOrNull()?.id.orEmpty() })
                } else {
                    e.copy(
                        chargee = true,
                        id = a.id,
                        tableaux = tableaux,
                        groupes = groupes,
                        tableauId = a.tableauId,
                        groupeId = a.groupeId,
                        codeBarres = a.codeBarres.orEmpty(),
                        nom = a.nom,
                        apparence = ApparenceDIcone.lire(a.icone, a.couleur, a.image, "boite", COULEURS_DE_STOCK.first()),
                        quantite = a.quantite,
                        avecMinimum = a.minimum != null,
                        minimum = a.minimum ?: 1,
                        peremption = a.peremption,
                        lien = a.lien.orEmpty(),
                        detail = a.detail.orEmpty(),
                        position = a.position,
                    )
                }
            }
        }
    }

    fun modifier(change: (EtatArticle) -> EtatArticle) = _etat.update(change)

    fun enregistrer() {
        val e = _etat.value
        if (!e.valide) return
        viewModelScope.launch {
            // Un code ne désigne qu'un article : scanné, il doit ouvrir le bon.
            val code = e.codeBarres.trim()
            val autre = code.takeIf { it.isNotEmpty() }?.let { stock.articleParCode(it) }?.takeIf { it.id != e.id }
            if (autre != null) {
                _etat.update { it.copy(erreurCode = "Ce code est déjà celui de « ${autre.nom} ».") }
                return@launch
            }
            stock.enregistrerArticle(
                ArticleDeStock(
                    id = e.id.orEmpty(),
                    tableauId = e.tableauId,
                    groupeId = e.groupeId?.takeIf { g -> e.groupesDuTableau.any { it.id == g } },
                    codeBarres = code.takeIf { it.isNotEmpty() },
                    nom = e.nom,
                    icone = e.apparence.iconeFinale,
                    couleur = e.apparence.couleur.takeIf { e.apparence.sorte != SorteDIcone.AUCUNE },
                    image = e.apparence.imageFinale,
                    quantite = e.quantite,
                    minimum = if (e.avecMinimum) e.minimum else null,
                    peremption = e.peremption,
                    lien = e.lien,
                    detail = e.detail,
                    position = e.position,
                ),
            )
            _etat.update { it.copy(enregistre = true) }
        }
    }

    fun supprimer() {
        val id = _etat.value.id ?: return
        viewModelScope.launch {
            stock.supprimerArticle(id)
            _etat.update { it.copy(enregistre = true) }
        }
    }

    companion object {
        fun fabrique(stock: DepotStock, depot: DepotFoyer, articleId: String?, tableauId: String?, code: String? = null): ViewModelProvider.Factory =
            viewModelFactory { initializer { ModeleArticle(stock, depot, articleId, tableauId, code) } }
    }
}
