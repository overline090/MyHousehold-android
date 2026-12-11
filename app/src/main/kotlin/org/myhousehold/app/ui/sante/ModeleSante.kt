package org.myhousehold.app.ui.sante

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.json.JSONArray
import org.json.JSONObject
import org.myhousehold.app.donnees.DepotFoyer
import org.myhousehold.app.donnees.DepotSante
import org.myhousehold.app.donnees.Synchronisation
import org.myhousehold.app.donnees.SuiviSante
import org.myhousehold.core.Boisson
import org.myhousehold.core.Membre
import org.myhousehold.core.MesureTaille
import org.myhousehold.core.Sexe
import org.myhousehold.core.Pesee
import org.myhousehold.core.RappelSport
import org.myhousehold.core.ReglagesSante
import org.myhousehold.core.Sante

data class EtatSante(
    val reglages: ReglagesSante = ReglagesSante(),
    val boissons: List<Boisson> = emptyList(),
    val pesees: List<Pesee> = emptyList(),
    val rappels: List<RappelSport> = emptyList(),
    val tailles: List<MesureTaille> = emptyList(),
    val moi: Membre? = null,
    val suivi: SuiviSante? = null,
    /** Lié à un serveur : on peut voir ce que les autres partagent, et régler les enfants. */
    val lie: Boolean = false,
    val maintenant: Instant = Clock.System.now(),
) {
    val zone: TimeZone get() = TimeZone.currentSystemDefault()
    val aujourdHui: LocalDate get() = maintenant.toLocalDateTime(zone).date
    val age: Int? get() = Sante.ageLe(moi?.dateDeNaissance, aujourdHui)
    val mineur: Boolean get() = Sante.estMineur(age)

    /** L'IMC et le poids de forme : adulte, sexe et taille déclarés dans Mon profil. */
    val imcPermis: Boolean get() = Sante.imcPermis(reglages.sexe, reglages.tailleCm, mineur)

    /** Un enfant ne suit son poids que si un parent l'a activé. */
    val poidsPermis: Boolean get() = !mineur || suivi?.poids == true

    fun objectifLe(jour: LocalDate): Int =
        Sante.objectifDuJour(reglages, age, Sante.jourDeSport(rappels, jour.dayOfWeek.ordinal))
}

/** Quelqu'un du foyer qui partage quelque chose, ou un enfant que je suis. */
data class Personne(val id: String, val prenom: String, val age: Int?, val mineur: Boolean)

/** Ce que je vois de quelqu'un d'autre : lu en direct sur le serveur, jamais gardé sur le téléphone. */
data class VueAutre(
    val id: String,
    val prenom: String,
    val mineur: Boolean,
    val boissons: List<Boisson>?,
    val objectifs: Map<LocalDate, Int>,
    val debut: Int,
    val fin: Int,
    val pesees: List<Pesee>?,
    val tailleCm: Int?,
    val sexe: Sexe?,
    val tailles: List<MesureTaille>,
    val poidsVise: Double?,
    val sportif: Boolean,
    val rappels: List<RappelSport>?,
)

data class EnfantSuivi(
    val id: String,
    val prenom: String,
    val age: Int?,
    val suivants: List<Pair<String, String>>,
    val boire: Boolean,
    val sport: Boolean,
    val poids: Boolean,
)

class ModeleSante(
    private val sante: DepotSante,
    depot: DepotFoyer,
    private val synchro: Synchronisation,
) : ViewModel() {
    private val horloge = flow {
        while (true) {
            emit(Clock.System.now())
            delay(60_000)
        }
    }

    val etat: StateFlow<EtatSante> = combine(
        combine(sante.reglages, sante.boissons(), sante.pesees, sante.rappels) { r, b, p, rs -> listOf(r, b, p, rs) },
        combine(depot.moi, sante.suivi, depot.foyer, horloge, sante.tailles) { m, s, f, h, t -> listOf(m, s, f, h, t) },
    ) { a, b ->
        @Suppress("UNCHECKED_CAST")
        EtatSante(
            reglages = a[0] as ReglagesSante,
            boissons = a[1] as List<Boisson>,
            pesees = a[2] as List<Pesee>,
            rappels = a[3] as List<RappelSport>,
            moi = b[0] as Membre?,
            suivi = b[1] as SuiviSante?,
            lie = (b[2] as org.myhousehold.core.Foyer?)?.local == false,
            maintenant = b[3] as Instant,
            tailles = b[4] as List<MesureTaille>,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EtatSante())

    private val _personnes = MutableStateFlow<List<Personne>>(emptyList())
    val personnes: StateFlow<List<Personne>> = _personnes

    private val _vue = MutableStateFlow<VueAutre?>(null)
    val vue: StateFlow<VueAutre?> = _vue

    private val _enfants = MutableStateFlow<List<EnfantSuivi>>(emptyList())
    val enfants: StateFlow<List<EnfantSuivi>> = _enfants

    private val _adultes = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val adultes: StateFlow<List<Pair<String, String>>> = _adultes

    init {
        viewModelScope.launch { runCatching { sante.importerDeHealthConnect() } }
        chargerPersonnes()
    }

    fun chargerPersonnes() = viewModelScope.launch {
        val r = runCatching { synchro.direct("GET", "/sante/people") }.getOrNull() ?: return@launch
        if (!r.reussie) return@launch
        val l = r.liste()
        _personnes.value = (0 until l.length()).map { l.getJSONObject(it) }.map {
            Personne(it.getString("id"), it.optString("firstName"), if (it.isNull("age")) null else it.optInt("age"), it.optBoolean("minor"))
        }
    }

    fun voir(id: String?) = viewModelScope.launch {
        if (id == null) {
            _vue.value = null
            return@launch
        }
        val r = runCatching { synchro.direct("GET", "/sante/people/$id") }.getOrNull() ?: return@launch
        if (r.reussie) _vue.value = vueDepuis(r.objet())
    }

    // ── Mes gestes ─────────────────────────────────────────────────

    fun boire(ml: Int) = viewModelScope.launch { sante.boire(ml) }
    fun retirerBoisson(id: String) = viewModelScope.launch { sante.retirerBoisson(id) }
    // Plus de tour de taille à la pesée : seulement le poids.
    fun peser(kg: Double) = viewModelScope.launch { sante.peser(kg, null) }
    fun mesurer(cm: Double) = viewModelScope.launch { sante.mesurer(cm) }
    fun retirerMesure(id: String) = viewModelScope.launch { sante.retirerMesure(id) }
    fun enregistrerRappel(r: RappelSport) = viewModelScope.launch { sante.enregistrerRappel(r) }
    fun basculerRappel(id: String, actif: Boolean) = viewModelScope.launch { sante.basculerRappel(id, actif) }
    fun supprimerRappel(id: String) = viewModelScope.launch { sante.supprimerRappel(id) }
    fun changer(transformer: (ReglagesSante) -> ReglagesSante) = viewModelScope.launch { sante.changer(transformer) }

    fun choisirHealthConnect(oui: Boolean) = viewModelScope.launch {
        sante.choisirHealthConnect(oui)
        if (oui) runCatching { sante.importerDeHealthConnect() }
    }

    fun healthConnectDisponible(): Boolean = sante.healthConnect.disponible()
    suspend fun healthConnectAutorise(): Boolean = runCatching { sante.healthConnect.autorise() }.getOrDefault(false)
    suspend fun tailleDeHealthConnect(): Int? = runCatching { sante.healthConnect.taille() }.getOrNull()

    // ── Les enfants (avec un serveur) ──────────────────────────────

    fun chargerEnfants() = viewModelScope.launch {
        val e = runCatching { synchro.direct("GET", "/sante/children") }.getOrNull()
        if (e?.reussie == true) {
            val l = e.liste()
            _enfants.value = (0 until l.length()).map { enfantDepuis(l.getJSONObject(it)) }
        }
        val m = runCatching { synchro.direct("GET", "/members") }.getOrNull()
        if (m?.reussie == true) {
            val l = m.liste()
            val jour = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
            _adultes.value = (0 until l.length()).map { l.getJSONObject(it) }
                .filter { !Sante.estMineur(Sante.ageLe(it.optString("birthDate").takeIf { d -> d.length >= 10 }?.let { d -> runCatching { LocalDate.parse(d.take(10)) }.getOrNull() }, jour)) }
                .map { it.getString("id") to it.optString("firstName") }
        }
    }

    fun reglerEnfant(id: String, corps: JSONObject) = viewModelScope.launch {
        val r = runCatching { synchro.direct("PUT", "/sante/children/$id", corps.toString()) }.getOrNull() ?: return@launch
        if (r.reussie) {
            val e = enfantDepuis(r.objet())
            _enfants.value = _enfants.value.map { if (it.id == e.id) e else it }
        }
    }

    private fun enfantDepuis(o: JSONObject): EnfantSuivi {
        val f = o.optJSONArray("followers") ?: JSONArray()
        return EnfantSuivi(
            id = o.getString("id"),
            prenom = o.optString("firstName"),
            age = if (o.isNull("age")) null else o.optInt("age"),
            suivants = (0 until f.length()).map { f.getJSONObject(it) }.map { it.getString("id") to it.optString("firstName") },
            boire = o.optBoolean("drinks"),
            sport = o.optBoolean("sport"),
            poids = o.optBoolean("weight"),
        )
    }

    private fun vueDepuis(o: JSONObject): VueAutre {
        val d = o.optJSONObject("drinks")
        val w = o.optJSONObject("weight")
        val s = o.optJSONArray("sport")
        fun objets(a: JSONArray?) = a?.let { l -> (0 until l.length()).map { l.getJSONObject(it) } }.orEmpty()
        return VueAutre(
            id = o.getString("id"),
            prenom = o.optString("firstName"),
            mineur = o.optBoolean("minor"),
            boissons = d?.let { objets(it.optJSONArray("list")).map { b -> Boisson(b.getString("id"), Instant.parse(b.getString("at")), b.getInt("ml")) } },
            objectifs = objets(d?.optJSONArray("goals")).associate { LocalDate.parse(it.getString("date")) to it.getInt("goalMl") },
            debut = d?.optInt("dayStart", 480) ?: 480,
            fin = d?.optInt("dayEnd", 1260) ?: 1260,
            pesees = w?.let {
                objets(it.optJSONArray("weighings")).map { p ->
                    Pesee(p.getString("id"), Instant.parse(p.getString("at")), p.getDouble("kg"), if (p.isNull("waistCm")) null else p.optDouble("waistCm"), p.optString("source"))
                }
            },
            tailleCm = w?.takeIf { !it.isNull("heightCm") }?.optInt("heightCm"),
            sexe = w?.takeIf { !it.isNull("sex") }?.optString("sex")?.let { x -> Sexe.entries.firstOrNull { it.name == x } },
            tailles = w?.optJSONArray("heights")?.let { DepotSante.taillesDepuis(it) }.orEmpty().sortedBy { it.quand },
            poidsVise = w?.takeIf { !it.isNull("targetKg") }?.optDouble("targetKg"),
            sportif = w?.optBoolean("sporty") == true,
            rappels = s?.let {
                objets(it).map { r ->
                    val t = r.getJSONArray("times")
                    RappelSport(r.getString("id"), r.getString("name"), r.getInt("days"), (0 until t.length()).map { i -> t.getString(i) }, r.optBoolean("sameTime", true), r.optBoolean("active", true))
                }
            },
        )
    }

    companion object {
        fun fabrique(sante: DepotSante, depot: DepotFoyer, synchro: Synchronisation): ViewModelProvider.Factory = viewModelFactory {
            initializer { ModeleSante(sante, depot, synchro) }
        }
    }
}
