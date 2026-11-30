/**
 * Purpose: Decides who is an admin (US 03.11.01). A user is an admin when their Firestore user
 * document has admin = true, which is set by hand in Firebase. Also holds the message shown to
 * non-admins who reach an admin screen. An admin can choose to view the app as a regular user.
 * Outstanding issues: None.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-25: Admin roles and View as (AI_Usage.md Claude #17)
 * - Claude (Anthropic), 2026-11-29: Profile and admin screen redesign (AI_Usage.md Claude #30)
 */
package com.example.clasicampsite

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.clasicampsite.data.DatabaseController
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.components.ScreenHeader
import com.example.clasicampsite.ui.theme.CampsiteTheme

/** Checks whether the person using this device is an admin. */
object AdminAccess {

    /** true when an admin picked "View as: User" on Profile. Resets when the app closes. */
    var viewAsUser by mutableStateOf(false)

    /**
     * Returns this device's ID, the same one profiles are saved under.
     *
     * @param context any context in the app
     * @return this device's Android ID
     */
    @SuppressLint("HardwareIds")
    fun deviceId(context: Context): String =
        Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)

    /**
     * Returns true if this device's user is an admin, or false if not, if Firestore fails,
     * or if the admin is viewing the app as a user.
     *
     * @param context any context in the app
     * @return true if the user is an admin and not viewing as a user
     */
    suspend fun isAdmin(context: Context): Boolean {
        if (viewAsUser) return false
        return try {
            DatabaseController().getUser(deviceId(context)).admin
        } catch (e: Exception) {
            false
        }
    }
}

/**
 * Shown instead of an admin screen when the user isn't an admin.
 * @param navController used by the back button
 * @param checking True while still asking Firestore, so it shows a spinner and "Checking access..." instead.
 */
@Composable
fun AdminOnlyMessage(navController: NavController, checking: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ScreenHeader(
            title = "Admin",
            onBack = { navController.popBackStack() },
        )
        InfoCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (checking) {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp))
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_shield),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Text(
                    if (checking) "Checking access..." else "Admins only",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("adminOnlyMessage"),
                )
                if (!checking) {
                    Text(
                        "Only admins can see this page.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CampsiteTheme.colors.muted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}