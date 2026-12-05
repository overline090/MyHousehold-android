package org.myhousehold.core

/**
 * Dessiner un code-barres à partir de son texte, sans bibliothèque :
 * EAN-13, UPC-A (dessiné en EAN-13, comme sur les emballages), EAN-8, et
 * Code 128 pour tout le reste qui tient en ASCII. Le même calcul que le
 * site : une fiche montre le même dessin partout.
 *
 * Le résultat est une suite de modules (1 : barre, 0 : espace).
 */
data class DessinCode(
    val format: String,
    val modules: String,
    /** Les modules des barres de garde, dessinées plus longues (EAN). */
    val gardes: Set<Int>,
    /** Le texte sous les barres, par morceaux, centrés sur `x` (en modules). */
    val textes: List<Pair<String, Float>>,
) {
    val ean: Boolean get() = format != "Code 128"

    /** Les barres regroupées : une suite de modules à 1 donne un seul rectangle. */
    val barres: List<Barre>
        get() {
            val out = mutableListOf<Barre>()
            var i = 0
            while (i < modules.length) {
                if (modules[i] == '1') {
                    val debut = i
                    while (i + 1 < modules.length && modules[i + 1] == '1' && (i + 1 in gardes) == (debut in gardes)) i++
                    out += Barre(debut, i - debut + 1, debut in gardes)
                }
                i++
            }
            return out
        }
}

data class Barre(val x: Int, val largeur: Int, val garde: Boolean)

private val L = listOf("0001101", "0011001", "0010011", "0111101", "0100011", "0110001", "0101111", "0111011", "0110111", "0001011")
private val G = listOf("0100111", "0110011", "0011011", "0100001", "0011101", "0111001", "0000101", "0010001", "0001001", "0010111")
private val R = listOf("1110010", "1100110", "1101100", "1000010", "1011100", "1001110", "1010000", "1000100", "1001000", "1110100")
private val PARITE = listOf("LLLLLL", "LLGLGG", "LLGGLG", "LLGGGL", "LGLLGG", "LGGLLG", "LGGGLL", "LGLGLG", "LGLGGL", "LGGLGL")

/** La clé de contrôle des EAN et UPC : poids 3 et 1 en partant de la droite. */
private fun cleValide(chiffres: String): Boolean {
    val corps = chiffres.dropLast(1)
    var somme = 0
    corps.forEachIndexed { i, c -> somme += c.digitToInt() * if ((corps.length - i) % 2 == 1) 3 else 1 }
    return (10 - somme % 10) % 10 == chiffres.last().digitToInt()
}

private fun ean13(code: String, format: String): DessinCode {
    val parite = PARITE[code[0].digitToInt()]
    val gauche = code.substring(1, 7).mapIndexed { i, c -> (if (parite[i] == 'L') L else G)[c.digitToInt()] }.joinToString("")
    val droite = code.substring(7).map { R[it.digitToInt()] }.joinToString("")
    val textes = if (format == "UPC-A") {
        listOf(code.substring(1, 2) to -2f, code.substring(2, 7) to 26f, code.substring(7, 12) to 69f, code.substring(12) to 97f)
    } else {
        listOf(code.substring(0, 1) to -6f, code.substring(1, 7) to 24f, code.substring(7) to 71f)
    }
    return DessinCode(format, "101${gauche}01010${droite}101", setOf(0, 1, 2, 45, 46, 47, 48, 49, 92, 93, 94), textes)
}

private fun ean8(code: String): DessinCode {
    val gauche = code.substring(0, 4).map { L[it.digitToInt()] }.joinToString("")
    val droite = code.substring(4).map { R[it.digitToInt()] }.joinToString("")
    return DessinCode(
        "EAN-8",
        "101${gauche}01010${droite}101",
        setOf(0, 1, 2, 31, 32, 33, 34, 35, 64, 65, 66),
        listOf(code.substring(0, 4) to 17f, code.substring(4) to 50f),
    )
}

/** Code 128 : largeurs barre/espace de chaque symbole, de 0 à 106 (106 : l'arrêt). */
private val C128 = (
    "212222 222122 222221 121223 121322 131222 122213 122312 132212 221213 221312 231212 112232 122132 122231 113222 " +
        "123122 123221 223211 221132 221231 213212 223112 312131 311222 321122 321221 312212 322112 322211 212123 212321 " +
        "232121 111323 131123 131321 112313 132113 132311 211313 231113 231311 112133 112331 132131 113123 113321 133121 " +
        "313121 211331 231131 213113 213311 213131 311123 311321 331121 312113 312311 332111 314111 221411 431111 111224 " +
        "111422 121124 121421 141122 141221 112214 112412 122114 122411 142112 142211 241211 221114 413111 241112 134111 " +
        "111242 121142 121241 114212 124112 124211 411212 421112 421211 212141 214121 412121 111143 111341 131141 114113 " +
        "114311 411113 411311 113141 114131 311141 411131 211412 211214 211232 2331112"
    ).split(" ")

private fun enModules(largeurs: String): String =
    largeurs.mapIndexed { i, l -> (if (i % 2 == 0) "1" else "0").repeat(l.digitToInt()) }.joinToString("")

private fun code128(texte: String): DessinCode {
    // Jeu B : les caractères ASCII imprimables, valeur = code − 32.
    val valeurs = listOf(104) + texte.map { it.code - 32 }
    val controle = valeurs.foldIndexed(0) { i, s, v -> s + v * (if (i == 0) 1 else i) } % 103
    val modules = (valeurs + controle + 106).joinToString("") { enModules(C128[it]) }
    return DessinCode("Code 128", modules, emptySet(), listOf(texte to modules.length / 2f))
}

/** Le dessin d'un code, ou null quand il ne se dessine pas (trop long, ou hors ASCII). */
fun dessinerCode(brut: String): DessinCode? {
    val code = brut.trim()
    val chiffres = code.all { it in '0'..'9' }
    return when {
        chiffres && code.length == 13 && cleValide(code) -> ean13(code, "EAN-13")
        chiffres && code.length == 12 && cleValide(code) -> ean13("0$code", "UPC-A")
        chiffres && code.length == 8 && cleValide(code) -> ean8(code)
        code.length in 1..40 && code.all { it.code in 0x20..0x7e } -> code128(code)
        else -> null
    }
}
