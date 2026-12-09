package org.myhousehold.app

import android.content.Context
import org.myhousehold.app.agenda.AgendaDuTelephone
import org.myhousehold.app.donnees.BaseLocale
import org.myhousehold.app.donnees.DepotFoyer
import org.myhousehold.app.donnees.DepotInvitations
import org.myhousehold.app.donnees.DepotSante
import org.myhousehold.app.donnees.DepotStock
import org.myhousehold.app.donnees.FileDEnvoi
import org.myhousehold.app.donnees.Synchronisation
import org.myhousehold.app.donnees.LiaisonServeur
import org.myhousehold.app.donnees.PreferencesApp
import org.myhousehold.app.rappels.Rappels
import org.myhousehold.app.rappels.RappelsSante
import org.myhousehold.app.reseau.MisesAJour
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Les dépendances de l'app, assemblées à la main.
 *
 * Pas de bibliothèque d'injection : à cette taille, elle coûterait plus
 * de lignes de configuration qu'elle n'en ferait gagner, et un
 * contributeur qui ouvre le projet voit ici, en entier, ce dont l'app
 * est faite.
 */
class Conteneur(contexte: Context) {
    val base: BaseLocale = BaseLocale.obtenir(contexte)
    val file: FileDEnvoi = FileDEnvoi(base)
    val depot: DepotFoyer = DepotFoyer(base, file)
    val stock: DepotStock = DepotStock(base, file)
    val sante: DepotSante = DepotSante(contexte, base, file)
    val preferences: PreferencesApp = PreferencesApp(contexte)
    val liaison: LiaisonServeur = LiaisonServeur(contexte, base)
    val synchro: Synchronisation = Synchronisation(contexte, base, liaison, file, sante)
    val misesAJour: MisesAJour = MisesAJour(contexte, liaison)
    val rappels: Rappels = Rappels(contexte, base, preferences)
    val rappelsSante: RappelsSante = RappelsSante(contexte, base, sante)
    val invitations: DepotInvitations = DepotInvitations(synchro, liaison)
    val agendaTelephone: AgendaDuTelephone = AgendaDuTelephone(contexte, base, depot)

    /** La tâche qu'une notification demande d'ouvrir ; l'écran la remet à `null`. */
    val tacheDemandee = MutableStateFlow<String?>(null)

    /** Une notification de santé demande d'ouvrir l'écran Santé, sur cet onglet (« boire », « sport »). */
    val santeDemandee = MutableStateFlow<String?>(null)

    /** Une notification de l'agenda du téléphone demande d'ouvrir son écran. */
    val agendaTelephoneDemande = MutableStateFlow(false)
}

/** Le conteneur, depuis n'importe quel écran. */
val Context.conteneur: Conteneur
    get() = (applicationContext as MyHouseholdApp).conteneur
