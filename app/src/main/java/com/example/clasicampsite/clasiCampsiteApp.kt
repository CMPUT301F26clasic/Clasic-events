/**
 * Purpose: Sets up the app's navigation and routes users to the appropriate screens.
 * Handles campsite deep links opened through a campsite QR code (US 02.02.01).
 * Outstanding issues: None.
 *
 * AI use (prompts and outputs are listed in AI_Usage.md):
 * - Claude (Anthropic), 2026-11-26: Removing owners and admin images (AI_Usage.md Claude #18)
 * - Claude (Anthropic), 2026-11-27: Owner notifies the waitlist (AI_Usage.md Claude #22)
 * - ChatGPT (OpenAI), 2026-11-28: Asked ChatGPT to help implement campsite QR codes that link to
 *   campsite details, and to integrate the generated QR code into the app (AI_Usage.md ChatGPT #1)
 */
package com.example.clasicampsite

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink

/** Sets up navigation between every screen of the app, starting at Home. */
@Composable
fun clasiCampsiteApp() {
    val navController = rememberNavController()
    NavHost(navController=navController, startDestination = "home") {
        composable (route = "home") { HomeScreen(navController) }
        composable (route = "campsites") { CampsiteListScreen(navController) }
        composable("reservations") { CampSiteReservationScreen(navController) }
        composable("notifications") { NotificationScreen(navController) }
        composable("profile") { ProfileScreen(navController) }
        composable("policy") { PolicyScreen(navController) }
        composable("campsite_detail") { CampsiteDetailScreen(navController) }
        composable("my_campsites") { MyCampsitesScreen(navController) }
        composable("campsite_form") { CampsiteFormScreen(navController) }
        composable("campsite_form/{campsiteId}") { backStackEntry ->
            val campsiteId = backStackEntry.arguments?.getString("campsiteId") ?: ""
            CampsiteFormScreen(navController, campsiteId = campsiteId)
        }
        composable("notify_waitlist/{campsiteId}") { backStackEntry ->
            val campsiteId = backStackEntry.arguments?.getString("campsiteId") ?: ""
            NotifyWaitlistScreen(navController, campsiteId = campsiteId)
        }
        composable("sent_notifications") { SentNotificationsScreen(navController) }
        composable("admin_profiles") { AdminProfilesScreen(navController) }
        composable("admin_campsites") {AdminCampsitesScreen(navController)}
        composable("admin_images") { AdminImagesScreen(navController) }

        composable(
            route = "campsite_detail/{campsiteId}",
            deepLinks = listOf(
                navDeepLink {
                    uriPattern = "clasicampsite://campsite/{campsiteId}"
                }
            )
        ) { backStackEntry ->
            val campsiteId = backStackEntry.arguments?.getString("campsiteId") ?: ""
            CampsiteDetailScreen(navController, campsiteId = campsiteId)
        }
        composable("available_dates/{lotteryId}") { backStackEntry ->
            val lotteryId = backStackEntry.arguments?.getString("lotteryId") ?: ""
            AvailableDatesScreen(navController, lotteryId = lotteryId)
        }
        composable("reservation_confirmation/{reservationId}") { backStackEntry ->
            val reservationId = backStackEntry.arguments?.getString("reservationId") ?: ""
            ReservationConfirmationScreen(navController, reservationId = reservationId)
        }
        composable("manage_lottery/{campsiteId}") { backStackEntry ->
            val campsiteId = backStackEntry.arguments?.getString("campsiteId") ?: ""
            LotteryManagementScreen(navController = navController, campsiteId = campsiteId)
        }
        composable("owner_schedule/{campsiteId}") { backStackEntry ->
            val campsiteId = backStackEntry.arguments?.getString("campsiteId") ?: ""
            OwnerCampsiteScheduleScreen(navController = navController, campsiteId = campsiteId)
        }
        composable("shared_lottery") { SharedLotteryScreen(navController) }
        composable("admin_reviews") { AdminReviewsScreen(navController) }
        composable("owner_reservations/{campsiteId}") { backStackEntry ->
            OwnerReservationsScreen(
                navController = navController,
                campsiteId = backStackEntry.arguments?.getString("campsiteId") ?: ""
            )
        }
        composable("admin_notifications") { AdminNotificationLogsScreen(navController) }
    }
}