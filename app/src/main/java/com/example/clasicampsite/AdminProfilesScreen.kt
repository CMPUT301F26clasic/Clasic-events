/**
 * Purpose: The admin screen that lists every profile and lets the admin remove one after confirming
 * Only admins can use it; everyone else sees "Admins only" (US 03.11.01). Shows how many campsites
 * each user owns. Removing a user also removes those (US 03.07.01).
 * Outstanding issues: None.
 */
package com.example.clasicampsite

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.ButtonDefaults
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
import com.example.clasicampsite.ui.components.ScreenHeader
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

    Column(
        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ScreenHeader(
            title = "All profiles",
            subtitle = "Admin",
            onBack = { navController.popBackStack() },
        )
        if (viewModel.message.isNotBlank()) {
            Text(viewModel.message, style = MaterialTheme.typography.bodyMedium)
        }

        if (!viewModel.loaded) {
            Text("Loading...", color = CampsiteTheme.colors.muted)
        } else if (viewModel.users.isEmpty()) {
            Text("No profiles yet.", color = CampsiteTheme.colors.muted)
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).testTag("profileList"),
            ) {
                items(viewModel.users) { user ->
                    val picture = remember(user.profileImage) { decodePicture(user.profileImage) }
                    InfoCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (picture != null) {
                                    Image(
                                        bitmap = picture,
                                        contentDescription = "Profile picture",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                } else {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_profile),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (user.name.isBlank()) "(no name)" else user.name,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    "Campsites owned: ${viewModel.campsiteCounts[user.id] ?: 0}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CampsiteTheme.colors.muted,
                                )
                            }
                        }
                        Text("Email: ${user.email}", style = MaterialTheme.typography.bodySmall)
                        Text("Phone: ${user.phone}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Device ID: ${user.id}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CampsiteTheme.colors.muted,
                        )
                        TextButton(
                            onClick = { userToRemove = user },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("removeButton_${user.id}"),
                        ) {
                            Text("Remove")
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