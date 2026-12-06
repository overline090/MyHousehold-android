package org.myhousehold.app.donnees

import java.io.IOException
import kotlinx.datetime.Instant
import org.json.JSONObject
import org.myhousehold.app.reseau.ReponseBrute
import org.myhousehold.core.Invitation
import org.myhousehold.core.StatutProposable
import org.myhousehold.core.lienDInvitation

/** Ce que le serveur a refusé, ou qu'il ne répond pas : le message est à afficher tel quel. */
class InvitationImpossible(message: String) : Exception(message)

/**
 * Les invitations, en direct avec le serveur : un code n'existe que là.
 * Hors ligne, il n'y a rien à faire — l'écran le dit plutôt que de
 * mettre une invitation en file d'attente.
 */
class DepotInvitations(private val synchro: Synchronisation, private val liaison: LiaisonServeur) {

    /** Les statuts qu'on peut donner, dans l'ordre du serveur. */
    suspend fun statuts(): List<StatutProposable> {
        val liste = appeler("GET", "/statuses").liste()
        return (0 until liste.length()).map { i ->
            val s = liste.getJSONObject(i)
            val droits = s.optJSONArray("rights")
            StatutProposable(
                id = s.getString("id"),
                nom = s.getString("name"),
                droits = (0 until (droits?.length() ?: 0))
                    .mapNotNull { LiaisonServeur.droitDuServeur(droits!!.getString(it)) }
                    .toSet(),
            )
        }
    }

    /** Les invitations encore utilisables : ni annulées, ni expirées, ni déjà servies. */
    suspend fun enCours(): List<Invitation> {
        val liste = appeler("GET", "/invites").liste()
        return (0 until liste.length()).map { lire(liste.getJSONObject(it)) }.filter { it.utilisee < it.maximum }
    }

    suspend fun creer(statutId: String): Invitation =
        lire(appeler("POST", "/invites", JSONObject().put("statusId", statutId).toString()).objet())

    suspend fun annuler(id: String) {
        appeler("DELETE", "/invites/$id")
    }

    /** Le QR code à faire scanner : le serveur, son empreinte, et le code. */
    fun lienQr(code: String): String? = liaison.serveur.value?.let { lienDInvitation(it.adresse, it.empreinte, code) }

    /** L'adresse du serveur, pour le message partagé. */
    fun adresse(): String? = liaison.serveur.value?.adresse?.url

    private suspend fun appeler(methode: String, chemin: String, corps: String? = null): ReponseBrute {
        val reponse = try {
            synchro.direct(methode, chemin, corps)
        } catch (e: IOException) {
            throw InvitationImpossible("Le serveur ne répond pas. Le téléphone est-il sur le réseau de la maison ?")
        } ?: throw InvitationImpossible("Ce foyer n’est lié à aucun serveur.")
        if (reponse.reussie) return reponse
        val message = reponse.objet().optJSONObject("error")?.optString("message")?.ifBlank { null }
        throw InvitationImpossible(
            when (reponse.statut) {
                401 -> "La session a été fermée : reconnectez-vous depuis Serveur."
                403 -> "Votre statut ne permet pas d’inviter quelqu’un."
                else -> message ?: "Le serveur a refusé la demande (${reponse.statut})."
            },
        )
    }

    private fun lire(o: JSONObject) = Invitation(
        id = o.getString("id"),
        code = o.getString("code"),
        statutNom = o.optJSONObject("status")?.optString("name").orEmpty(),
        expireLe = Instant.parse(o.getString("expiresAt")),
        utilisee = o.optInt("useCount", 0),
        maximum = o.optInt("maxUses", 1),
    )
}
