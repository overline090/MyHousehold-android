package org.myhousehold.app.ui.foyer

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.datetime.TimeZone
import org.myhousehold.app.ui.theme.Button
import org.myhousehold.app.ui.theme.OutlinedButton
import org.myhousehold.app.ui.theme.nuancier
import org.myhousehold.core.Invitation
import org.myhousehold.core.codeDInvitationLisible
import org.myhousehold.core.jusquAu

/**
 * Une invitation : le QR code à faire scanner avec l'app (elle se
 * connecte au serveur et remplit le code), le code en gros pour le dicter,
 * et « Partager » pour qui n'est pas à côté.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcranInvitation(
    invitation: Invitation?,
    nomDuFoyer: String,
    lienQr: String?,
    adresseDuServeur: String?,
    onFerme: () -> Unit,
) {
    val n = nuancier()
    val contexte = LocalContext.current
    val pressePapiers = LocalClipboardManager.current
    var copie by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Invitation") },
            navigationIcon = {
                IconButton(onClick = onFerme) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour") }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = n.fond),
        )

        if (invitation == null) {
            Text(
                "Cette invitation n’est plus en cours.",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(20.dp),
            )
            return@Column
        }

        val code = codeDInvitationLisible(invitation.code)
        val jusqua = jusquAu(invitation.expireLe, TimeZone.currentSystemDefault())

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (lienQr != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .border(1.dp, n.trait, RoundedCornerShape(8.dp))
                        .padding(10.dp),
                ) {
                    CodeQr(lienQr, Modifier.size(220.dp).semantics { contentDescription = "QR code de l’invitation $code" })
                }
            }
            Text(
                code,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(top = 14.dp),
            )
            Text(
                listOf(invitation.statutNom, jusqua, if (invitation.maximum <= 1) "une personne" else "${invitation.maximum} personnes")
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = n.gris,
                textAlign = TextAlign.Center,
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(n.douce)
                    .border(1.dp, n.trait, RoundedCornerShape(8.dp))
                    .padding(14.dp),
            ) {
                Text("Sur son téléphone", style = MaterialTheme.typography.titleSmall)
                Text("1. Installer MyHousehold.", style = MaterialTheme.typography.bodyMedium, color = n.encreDouce)
                Text(
                    "2. « Scanner le QR code du serveur » et viser celui-ci : le code est déjà rempli.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = n.encreDouce,
                )
                Text(
                    "Pas à côté ? « Partager » lui envoie l’adresse du serveur et le code.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = n.encreDouce,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 16.dp)) {
                OutlinedButton(
                    onClick = {
                        pressePapiers.setText(AnnotatedString(code))
                        copie = true
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    Text(if (copie) "Copié" else "Copier le code")
                }
                Button(
                    onClick = {
                        val texte = messageDInvitation(nomDuFoyer, adresseDuServeur, code, jusqua)
                        val envoi = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, texte)
                        contexte.startActivity(Intent.createChooser(envoi, "Envoyer l’invitation"))
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    Text("Partager")
                }
            }
        }
    }
}

/** Le message partagé : de quoi rejoindre le foyer sans personne à côté. */
internal fun messageDInvitation(foyer: String, adresse: String?, code: String, jusqua: String): String = buildString {
    append("Rejoins « $foyer » sur MyHousehold : installe l’app, connecte-toi au serveur du foyer")
    if (adresse != null) append(" ($adresse, depuis le Wi-Fi de la maison)")
    append(", puis crée ton compte avec le code $code. Valable $jusqua.")
}

/** Un QR code, dessiné module par module : net à toutes les tailles. */
@Composable
fun CodeQr(texte: String, modifier: Modifier = Modifier) {
    val matrice = remember(texte) {
        QRCodeWriter().encode(texte, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 0))
    }
    Canvas(modifier = modifier) {
        val cote = size.minDimension / matrice.width
        for (y in 0 until matrice.height) {
            for (x in 0 until matrice.width) {
                if (matrice[x, y]) {
                    drawRect(Color.Black, topLeft = Offset(x * cote, y * cote), size = Size(cote + 0.5f, cote + 0.5f))
                }
            }
        }
    }
}
