package org.myhousehold.app.sante

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.myhousehold.app.ui.theme.ThemeMyHousehold

/**
 * Ce que MyHousehold fait des données de Health Connect. Health Connect
 * ouvre cet écran depuis la demande d'autorisation et depuis ses réglages.
 */
class ConfidentialiteSante : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            ThemeMyHousehold {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text("MyHousehold et Health Connect", style = MaterialTheme.typography.headlineSmall)
                        Text(TEXTE, style = MaterialTheme.typography.bodyLarge)
                        Button(onClick = { finish() }) { Text("Fermer") }
                    }
                }
            }
        }
    }

    companion object {
        val TEXTE = """
            MyHousehold n’échange avec Health Connect que si vous l’activez, dans Santé › Qui voit quoi.

            Ce qui est lu : l’hydratation, le poids et la taille, pour les afficher dans Santé avec ce que vous saisissez vous-même.
            Ce qui est écrit : les boissons et les pesées que vous ajoutez dans MyHousehold.
            Rien d’autre : ni pas, ni sommeil, ni fréquence cardiaque.

            Ces données restent sur votre téléphone et, si le foyer a un serveur, sur ce serveur — chez vous. Elles ne sont envoyées à personne d’autre, et ne servent à aucune publicité.
            Personne d’autre dans le foyer ne les voit, sauf ce que vous choisissez de partager.
        """.trimIndent()
    }
}
