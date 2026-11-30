/**
 * Purpose: The admin screen that lists every profile and lets the admin remove one after
 * confirming. Laid out like the Campsite design's admin profiles screen: a search box, All /
 * Owners / Campers chips, and a row per person with their initials and a round remove button.
 * Only admins can use it; everyone else sees "Admins only" (US 03.11.01). Shows how many campsites
 * each user owns. Removing a user also removes those (US 03.07.01).
 * Outstanding issues: None.
 */
package com.example.clasicampsite

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.clasicampsite.model.User
import com.example.clasicampsite.ui.components.InfoCard
import com.example.clasicampsite.ui.theme.ClasiCampsiteTheme
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.example.clasicampsite.ui.components.InitialsAvatar
import com.example.clasicampsite.ui.components.PillChip
import com.example.clasicampsite.ui.components.PillTone
import com.example.clasicampsite.ui.components.RoundIconButton
import com.example.clasicampsite.ui.theme.CampsiteTheme

/**
 * The admin's list of every profile, each as a card with a remove button.
 *
 * @param navController used to go back
 */
@Composable
fun AdminProfilesScreen(navController: NavController) {
    /** only admins can see this screen. null = still checking with Firestore. */
    val context = LocalContext.current
    var allowed by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) {
        allowed = AdminAccess.isAdmin(context)
    }
    if (allowed != true) {
        AdminOnlyMessage(navController, checking = allowed == null)
        return
    }

    val viewModel: AdminProfilesViewModel = viewModel()
    var userToRemove by remember { mutableStateOf<User?>(null) }

    var query by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("all") }
    val isOwner: (User) -> Boolean = { (viewModel.campsiteCounts[it.id] ?: 0) > 0 }
    val owners = viewModel.users.count(isOwner)
    val shown = viewModel.users.filter { user ->
        val q = query.trim()
        (q.isEmpty() || user.name.contains(q, ignoreCase = true) || user.email.contains(q, ignoreCase = true)) &&
            when (roleFilter) {
                "owners" -> isOwner(user)
                "campers" -> !isOwner(user)
                else -> true
            }
    }

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RoundIconButton(
                icon = R.drawable.ic_back,
                contentDescription = "Back",
                onClick = { navController.popBackStack() },
                modifier = Modifier.testTag("backButton"),
            )
            Column {
                Text("Admin", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Profiles",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        /** search by name or email, like the design */
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search by name or email") },
            leadingIcon = {
                Icon(painter = painterResource(R.drawable.ic_search), contentDescription = null, modifier = Modifier.size(18.dp))
            },
            singleLine = true,
            shape = CircleShape,
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = CampsiteTheme.colors.line,
            ),
            modifier = Modifier.fillMaxWidth().testTag("profileSearchField"),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillChip("All · ${viewModel.users.size}", roleFilter == "all", { roleFilter = "all" }, Modifier.testTag("profileFilter_all"))
            PillChip("Owners · $owners", roleFilter == "owners", { roleFilter = "owners" }, Modifier.testTag("profileFilter_owners"))
            PillChip("Campers · ${viewModel.users.size - owners}", roleFilter == "campers", { roleFilter = "campers" }, Modifier.testTag("profileFilter_campers"))
        }

        if (viewModel.message.isNotBlank()) {
            Text(viewModel.message, style = MaterialTheme.typography.bodyMedium)
        }

        if (!viewModel.loaded) {
            Text("Loading...", color = MaterialTheme.colorScheme.onSurfaceVariant,)
        } else if (shown.isEmpty()) {
            Text("No profiles yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).testTag("profileList"),
            ) {
                items(shown) { user ->
                    val picture = remember(user.profileImage) { decodePicture(user.profileImage) }
                    val owned = viewModel.campsiteCounts[user.id] ?: 0
                    InfoCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (picture != null) {
                                Image(
                                    bitmap = picture,
                                    contentDescription = "Profile picture",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(44.dp).clip(CircleShape),
                                )
                            } else {
                                InitialsAvatar(
                                    name = user.name,
                                    tone = if (user.name.isBlank()) PillTone.Neutral else if (owned > 0) PillTone.Primary else PillTone.Highlight,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (user.name.isBlank()) "(no name)" else user.name,
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                val role = if (owned > 0) "Owner · $owned campsite(s)" else "Camper"
                                Text(
                                    listOf(user.email, role).filter { it.isNotBlank() }.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (user.phone.isNotBlank()) {
                                    Text("Phone: ${user.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "Device ID: ${user.id}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            /** the round red remove button from the design */
                            Surface(
                                onClick = { userToRemove = user },
                                modifier = Modifier.size(42.dp).testTag("removeButton_${user.id}"),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.error,
                                border = BorderStroke(1.dp, CampsiteTheme.colors.line),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_trash),
                                        contentDescription = "Remove ${user.name.ifBlank { "this profile" }}",
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val user = userToRemove
    if (user != null) {
        AlertDialog(
            onDismissRequest = { userToRemove = null },
            title = { Text("Remove profile?") },
            text = {
                val owned = viewModel.campsiteCounts[user.id] ?: 0
                Text("This deletes this user's profile and the $owned campsite(s) they own. It can't be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.remove(user)
                        userToRemove = null
                    },
                    modifier = Modifier.testTag("confirmRemoveButton"),
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { userToRemove = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}