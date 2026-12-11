package org.myhousehold.core

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder

/** Le port HTTPS du serveur sur le réseau de la maison. */
const val PORT_LOCAL_PAR_DEFAUT = 3443

/** L'adresse d'un serveur, toujours en HTTPS : `https://192.168.1.20:3443`. */
@JvmInline
value class AdresseServeur(val url: String) {
    val hote: String get() = URI(url).host
}

/**
 * Ce que porte le QR code du serveur :
 * `myhousehold://serveur?adresse=…&empreinte=…&locale=…&code=…&connexion=…`.
 *
 * `adresse` est le nom de domaine du serveur quand il en a un (sous-domaine
 * compris) ; `locale`, l'adresse du réseau de la maison, à essayer si le
 * nom ne répond pas. Le QR code de la page « Mon compte » porte en plus
 * `connexion` : un jeton à usage unique qui ouvre le compte sans mot de
 * passe.
 *
 * Avec l'empreinte entière, l'app vérifie le serveur sans rien demander.
 * Le QR code d'une invitation, affiché par un membre sur son téléphone,
 * porte en plus `invitation=…` : la personne invitée arrive directement
 * sur la création de son compte, le code déjà rempli.
 */
data class LienServeur(
    val adresse: AdresseServeur,
    val empreinte: String,
    val code: String?,
    val invitation: String? = null,
    val locale: AdresseServeur? = null,
    val connexion: String? = null,
)

/** Le QR code d'une invitation : celui du serveur, et le code. */
fun lienDInvitation(adresse: AdresseServeur, empreinte: String, code: String): String =
    "myhousehold://serveur?adresse=" + URLEncoder.encode(adresse.url, Charsets.UTF_8) +
        "&empreinte=" + empreinte.lowercase() + "&invitation=" + normaliserCodeDInvitation(code)

/** Comme le serveur : majuscules, sans espaces ni tirets. */
fun normaliserCodeDInvitation(saisie: String): String = saisie.uppercase().replace(Regex("[\\s-]"), "")

/** « K7QM2XPA » se lit « K7QM-2XPA », comme sur le site. */
fun codeDInvitationLisible(code: String): String =
    normaliserCodeDInvitation(code).let { if (it.length == 8) it.take(4) + "-" + it.drop(4) else it }

/**
 * Ce qu'on tape : `192.168.1.20`, `maison.mondomaine.fr`,
 * `pi.local:3443`, ou une adresse complète en `https://`.
 *
 * Sur le réseau de la maison (adresse privée, nom en `.local` ou sans
 * point), le port par défaut est celui du serveur, 3443 ; ailleurs, c'est
 * un reverse proxy, en 443. `http://` est refusé : on n'envoie pas un mot
 * de passe en clair.
 */
fun adresseDepuisSaisie(saisie: String): AdresseServeur? {
    val texte = saisie.trim()
    val schema = Regex("^([a-zA-Z][a-zA-Z0-9+.-]*):").find(texte)?.groupValues?.get(1)
    // Un schéma autre que https (« http: », « ftp: ») est refusé ; un
    // « pi.local:3443 » n'en a pas — ce qui suit les deux-points est un port.
    val aUnSchema = schema != null && texte.getOrNull(schema.length + 1)?.isDigit() != true
    if (aUnSchema && !schema.equals("https", ignoreCase = true)) return null

    val complete = (if (aUnSchema) texte else "https://$texte").trimEnd('/')
    val uri = runCatching { URI(complete) }.getOrNull() ?: return null
    val hote = uri.host?.takeIf { it.isNotBlank() } ?: return null
    if (!uri.path.isNullOrEmpty() || uri.query != null) return null

    val port = when {
        uri.port != -1 -> uri.port
        estLocal(hote) -> PORT_LOCAL_PAR_DEFAUT
        else -> null
    }
    return AdresseServeur(if (port == null) "https://$hote" else "https://$hote:$port")
}

fun lienServeurDepuisQr(texte: String): LienServeur? {
    val uri = runCatching { URI(texte.trim()) }.getOrNull() ?: return null
    if (uri.scheme != "myhousehold" || uri.host != "serveur") return null

    val parametres = (uri.rawQuery ?: return null).split('&').mapNotNull { paire ->
        val (cle, valeur) = paire.split('=', limit = 2).takeIf { it.size == 2 } ?: return@mapNotNull null
        cle to URLDecoder.decode(valeur, Charsets.UTF_8)
    }.toMap()

    val adresse = parametres["adresse"]
        ?.takeIf { it.startsWith("https://") }
        ?.let(::adresseDepuisSaisie)
        ?: return null
    val empreinte = parametres["empreinte"]?.lowercase()?.takeIf { it.matches(SHA256) } ?: return null
    return LienServeur(
        adresse,
        empreinte,
        parametres["code"]?.takeIf { it.isNotBlank() },
        parametres["invitation"]?.let(::normaliserCodeDInvitation)?.takeIf { it.matches(CODE_D_INVITATION) },
        locale = parametres["locale"]
            ?.takeIf { it.startsWith("https://") }
            ?.let(::adresseDepuisSaisie)
            ?.takeIf { it != adresse },
        connexion = parametres["connexion"]?.takeIf { it.matches(JETON_DE_CONNEXION) },
    )
}

/**
 * L'empreinte telle qu'on la compare à l'œil : les 24 premiers
 * caractères en six groupes de quatre, sur deux lignes — exactement ce
 * qu'affiche la page web du serveur.
 */
fun empreinteAffichee(empreinte: String): String =
    empreinte.take(24).uppercase().chunked(4).chunked(3).joinToString("\n") { it.joinToString(" ") }

private val SHA256 = Regex("^[0-9a-f]{64}$")

/** Le jeton du QR code de « Mon compte » : 256 bits en base64url. */
private val JETON_DE_CONNEXION = Regex("^[A-Za-z0-9_-]{32,64}$")

/** L'alphabet des codes du serveur : ni 0/O, ni 1/I/L. */
private val CODE_D_INVITATION = Regex("^[ABCDEFGHJKMNPQRSTUVWXYZ2-9]{6,16}$")

private fun estLocal(hote: String): Boolean {
    if (hote.endsWith(".local") || !hote.contains('.')) return true
    val octets = hote.split('.').mapNotNull { it.toIntOrNull() }
    if (octets.size != 4) return false
    val (a, b) = octets
    return a == 10 || a == 127 || (a == 192 && b == 168) || (a == 172 && b in 16..31) ||
        (a == 169 && b == 254)
}
