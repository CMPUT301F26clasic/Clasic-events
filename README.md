# Clasic-events (clasiCampsite)

## Project Description
**Clasic-events** **Clasic-events** is an Android application designed to facilitate event registration through a lottery-based system. The application aims to provide users with a fair and accessible way to register for events, while allowing organizers to manage events and participant selection.

## Features
**Entrants**
- Search and filter campsites by location, dates, and number of guests
- View campsite details and join or leave a lottery waiting list
- Get notified when they win or lose a lottery
- Choose dates and reserve, or decline a win
- Manage their profile

**Campsite Owners**
- Register campsites with name, location, description, occupancy, price, and tags
- View and edit their campsites from a "My Campsites" list
- Create lotteries with registration and booking periods and a number of winners
- View the entrants on their waiting list

**Administrators**
- Browse and remove campsites and profiles that break app policy

## Team Members

| Name | GitHub Username | CCID | Main Area (Part 3) | 
| :--- | :--- | :--- | :--- |
| Emery Theroux | [emery-collab](https://github.com/emery-collab) | eptherou | Owner lotteries | 
| Evan Rosenblood | [EvanRosenblood](https://github.com/EvanRosenblood) | ewrosenb | Setup, profile, admin profiles |
| Keya Modi | [Keya_M](https://github.com/KeyaModi) | kmodi1 | Lottery engine, waitlist, notifications |
| Dhavanil Patel | [dhavanilp](https://github.com/dhavanilp) | dhavanil |Finding campsites, admin campsites |
| Manush Patel | [Manush10](https://github.com/Manush10) | manush | Booking and reservations |
| Steve Thomas | [SteveThomas3269](https://github.com/SteveThomas3269) | ssthoma1 | Owner campsites (register, view/edit, My Campsites) |

## Project Documentation
These documents cover the design, planning, and structure of Clasic-events.

### UI Mockups
The proposed screens and interface design, showing the intended look of the app.
* [View UI Mockups](https://github.com/CMPUT301F26clasic/Clasic-events/wiki/UI-Mockups)

### Storyboard
How users move through the app and interact with each screen and feature.
* [View Storyboard](https://github.com/CMPUT301F26clasic/Clasic-events/wiki/Storyboard)

### CRC Cards
Our main classes, with their responsibilities and collaborators. These guided our object-oriented design.
* [View CRC Cards](https://github.com/CMPUT301F26clasic/Clasic-events/wiki/CRC-Cards)

### UML Diagram
The following UML class diagram illustrates the structure and architecture of the Clasic-events application. It provides a visual representation of the classes within the application, their attributes, methods, and relationships.

The diagram helps demonstrate how the different components of the application interact and how the overall system is organized.
* [View UML Diagram](https://github.com/CMPUT301F26clasic/Clasic-events/wiki/UML-Diagram)

## Project Wiki
For design decisions, implementation details, and development notes, see our [GitHub Wiki](https://github.com/CMPUT301F26clasic/Clasic-events/wiki).

# AI Usage Log

## AI tools used

| AI model | Used for | Used by | Share of use |
|---|---|---|---|
| Gemini | Refining code, planning | Dhavanil | 20% (minimal) |
| Claude | Kotlin code, error checks, pre-marking against the rubric, documentation, Git troubleshooting | Keya, Manush, Dhavanil, Steve, Evan, Emery | 60% (average to moderate) |
| Copilot | Tiny errors, adding imports | Keya, Manush, Dhavanil, Steve, Evan, Emery | 20% (minimal) |

## Claude usage

| # | Date | Prompt / subject | User story / issue | What was produced / used | Main files |
|---|---|---|---|---|---|
| 1 | n/a | "Here's the code I have, why am I unable to see the alerts" | Alerts bug | Debugging help | `Notifications.kt`, `DatabaseController.kt` |
| 2 | n/a | "This is the original UML diagram, can you help refine it and add more to the database controller" / "Does this UML diagram match everything on the GitHub repo" | Documentation | Refined UML, checked against repo | UML diagram |
| 3 | n/a | "Refine the mockups so it becomes simpler to work with the UI, not requiring too much time" | UI | Simplified mockups | Mockups |
| 4 | n/a | "Okay wait, I'm confused, everything works on the project part 4 branch but doesn't work on my branch" | Git | Git troubleshooting | Git errors |
| 5 | n/a | "Explain the search bar code to me and give me comments" | Browse | Explanation and comments | `CampsiteListScreen.kt` |
| 6 | n/a | "Make the theme colours match with the mockups" | UI | Theme colours | `Theme.kt` |
| 7 | n/a | "Make this all in the same format so I can put it on a Google Doc" | Documentation | Formatted AI-use log | n/a |
| 8 | 2026-11-03 | "Show a lottery winner the dates they can reserve" | US 01.04.01 | Available-dates logic and screen, first lottery unit tests | `AvailableDatesScreen.kt`, `Lottery.kt`, `DatabaseController.kt`, `LotteryTest.kt` |
| 9 | 2026-11-06 | "Let a winner of a multi-campsite lottery choose a campsite and dates and reserve them" | US 01.04.02 (#7) | Campsite and date picking, saving the reservation, tests | `AvailableDatesScreen.kt`, `Reservation.kt`, `BookingTest.kt`, `ReservationTest.kt` |
| 10 | 2026-11-06 | "Let a winner decline their reservation" | US 01.04.03 (#8) | Decline button and saving the decline, tests | `AvailableDatesScreen.kt`, `Lottery.kt`, `BookingTest.kt` |
| 11 | 2026-11-06 | "Confirm a reservation by notification and downloadable CSV" | US 01.05.01, 01.05.02 (#9) | Confirmation screen, notification, CSV export, navigation fix, tests | `ReservationConfirmationScreen.kt`, `Reservation.kt`, `ReservationTest.kt` |
| 12 | 2026-11-06 | "Write UI tests for joining a lottery and fix the admin profile tests" | #4, admin tests | Instrumented tests and test fixes | `JoinLotteryTest.kt`, `AdminProfilesScreenTest.kt` |
| 13 | 2026-11-24 | "Show a user their active and past reservations" | US 01.06.01, 01.06.02 (#27) | My Trips lists and active/past rules, tests | `CampsiteReservationScreen.kt`, `Reservation.kt`, `MyReservationsTest.kt` |
| 14 | 2026-11-24 | "Let a user cancel a reservation" | US 01.07.01 (#28) | Cancel button with confirm dialog, Firestore update, tests | `CampsiteReservationScreen.kt`, `DatabaseController.kt`, `ReservationTest.kt` |
| 15 | 2026-11-24 | "Confirm a cancellation by notification and CSV" | US 01.07.02 (#29) | Cancellation message and CSV download, tests | `CampsiteReservationScreen.kt`, `Reservation.kt`, `MyReservationsTest.kt` |
| 16 | 2026-11-24 | Campsite photo and map location: asked Claude to finish #17 by adding a promotional photo and a map location to the register campsite form, with step-by-step code to type in myself | #17 | Photo picker that shrinks the image and saves it with the campsite, "Find from location" button that fills in latitude/longitude, coordinate checks, tests. Owners can add or remove a photo and set a map location when registering or editing a campsite. All tests passed. | `CampsiteForm.kt`, `CampsiteFormViewModel.kt`, `CampsiteFormScreen.kt`, `Campsite.kt`, `DatabaseController.kt`, `CampsiteFormTest.kt`, `OwnerCampsiteScreenTest.kt` |
| 17 | 2026-11-25 | "Make entrants accept the campsite rules before reserving" | US 02.11.01 (#35) | Rules checkbox/dialog required before Reserve, tests | `AvailableDatesScreen.kt`, `Reservation.kt`, `BookingTest.kt` |
| 18 | 2026-11-25 | Admin roles and View as: asked Claude to add admin roles (admins set by a boolean in Firebase) so admin buttons on Home only show for admins, plus a Profile dropdown to view the app as a regular user; asked for pastable code and git commands | US 03.11.01 | `AdminAccess` object that gets the device ID and checks the admin flag in Firestore, in-memory "View as" setting, "Admins only" message for admin screens, intent tests. Only admins see admin buttons and can switch to viewing as a user. All tests passed. | `AdminAccess.kt`, `HomeScreen.kt`, `ProfileScreen.kt`, `ProfileViewModel.kt`, `User.kt`, `AdminAccessTest.kt` |
| 19 | 2026-11-26 | Removing owners and admin images: asked Claude to make removing an owner's profile also remove their campsites, and to build an admin screen to browse every uploaded image and remove one after confirming | US 03.07.01, 03.06.01, 03.03.01 | Function to delete all of an owner's campsites, admin images screen and ViewModel listing each picture and its uploader, confirm dialog, intent tests. All tests passed. | `AdminProfilesViewModel.kt`, `DatabaseController.kt`, `AdminImagesScreen.kt`, `AdminImagesViewModel.kt`, `HomeScreen.kt`, `clasiCampsiteApp.kt`, `AdminProfilesScreenTest.kt`, `AdminImagesScreenTest.kt` |
| 20 | 2026-11-27 | "Let an owner reject a reservation with a reason" | US 02.08.01 (#32) | Reject sheet, Firestore update, notification to the camper, tests | `OwnerCampsiteScheduleScreen.kt`, `DatabaseController.kt`, `OwnerRejectReservationTest.kt` |
| 21 | 2026-11-27 | "Let an owner see the notifications they have sent" | US 02.10.02 (#34) | Sent Notifications screen, view model and grouping model, tests | `SentNotificationsScreen.kt`, `SentNotificationsViewModel.kt`, `SentNotice.kt`, `SentNoticeTest.kt` |
| 22 | 2026-11-27 | "Fix the browse list and lottery flow, add missing KDoc and user-story labels to tests, and fix merge conflicts" | Part 3 feedback | Bug fixes, KDoc, US test labels, merge-conflict fixes | Many files (commits `5dd2986`, `61a4df8`) |
| 23 | 2026-11-27 | Owner notifies the waitlist: asked Claude to help with US 02.10.01, where an owner sends a notification to everyone on their campsite's lottery waitlist, with step-by-step code to type myself | US 02.10.01 | Notify waitlist screen with a message box; sends one in-app notification to each entrant and skips anyone with notifications off. Entrants see it in Alerts. All tests passed. | `WaitlistNotice.kt`, `NotifyWaitlistViewModel.kt`, `NotifyWaitlistScreen.kt`, `CampsiteFormScreen.kt`, `NotificationScreen.kt`, `DatabaseController.kt`, `clasiCampsiteApp.kt`, `WaitlistNoticeTest.kt`, `NotifyWaitlistScreenTest.kt` |
| 24 | 2026-11-27 | Colour blind mode (WOW factor): asked Claude to add a Profile dropdown with Regular and the 3 types, change the app's colours for each, and save the choice | WOW factor | `ColorBlindMode` object, protanopia/deuteranopia/tritanopia palettes in the theme, `colorMode` field saved with the user, loading the saved mode on app open, tests, and user story text for the board. All tests passed. | `ColorBlindMode.kt`, `Theme.kt`, `MainActivity.kt`, `User.kt`, `ProfileScreen.kt`, `ProfileViewModel.kt`, `ColorBlindModeTest.kt` |
| 25 | 2026-11-28 | "Fix the leftover merge errors and add the Campsite UI theme" | UI | Colour theme, shapes, type, shared components and icons | `ui/theme/` files, `CampsiteComponents.kt`, `res/drawable/ic_` icon XML files |
| 26 | 2026-11-29 | "Add an in-app QR scanner and a lottery start date, and write tests for reviews, messaging and logs" | US 01.12.01, 02.02.01, 02.04.03; tests for 01.13.02, 01.14.01, 02.12.01, 03.08.01, 03.12.01 | QR scanner and QR code helpers, registration start date, tests | `QRScanner.kt`, `QRCode.kt`, `QRCodeTest.kt`, `ReviewsMessagesAndLogsTest.kt`, `LotteryPeriodTest.kt` |
| 27 | 2026-11-29 | "Finish the remaining user stories: admin ratings/reviews/photos, shared lotteries with other owners, campsite rules, map and calendar" | US 03.03.01, 03.06.01, 03.09.01, 03.10.01, 02.04.08, 02.01.02, 02.06.01 | Admin images and reviews screens, shared lottery with other owners, map button, availability calendar, tests | `AdminImagesScreen.kt`, `AdminReviewsScreen.kt`, `SharedLotteryScreen.kt`, `ViewOnMapButton.kt`, `SharedLotteryTest.kt` |
| 28 | 2026-11-29 | "Fix the failing instrumented tests" | All tests (PR #100) | Scrolling and tap fixes so tests pass on small screens | 11 test files, `LotteryManagementScreen.kt` |
| 29 | 2026-11-29 | "Make every screen match the full-design mockups" | UI (all screens) | Redesigned Home, Browse, Campsite details, Alerts, My trips, Profile, My Campsites, Bookings, Admin Profiles, Reservation confirmation, Sent notifications; new nav bar, icons and campsite scenes; updated tests | 13 screen/component files, 10 icons, 9 test files (commit `c73c14b`) |
| 30 | 2026-11-29 | Cartoon campsite pictures: showed Claude our UI mockups and asked for cartoon campsite pictures like the ones in them; later asked it to make the Alpine Meadow and Misty Forest scenes look nicer | UI | 4 vector scenes (Sunset Lake, Alpine Meadow, Misty Forest, Night Sky). Each campsite always gets the same scene, picked from its ID, shown whenever it has no photo. Two scenes redrawn after feedback. Matches the mockups. | `scene_sunset_lake.xml`, `scene_alpine_meadow.xml`, `scene_misty_forest.xml`, `scene_night_sky.xml`, `CampsiteComponents.kt`, `CampsiteSceneTest.kt`, plus one line each in `HomeScreen.kt`, `CampsiteListScreen.kt`, `CampsiteDetailScreen.kt`, `MyCampsitesScreen.kt`, `AdminCampsitesScreen.kt`, `AvailableDatesScreen.kt`, `CampsiteReservationScreen.kt`, `ReservationConfirmationScreen.kt` |
| 31 | 2026-11-29 | Profile and admin screen redesign: asked Claude to redesign Profile to match page 7 of the mockups using the shared components, with colour blind mode as a dropdown row; then to redesign Admin images, App policy and "Admins only" screens without changing test tags | UI | New Profile layout (header with picture, name, role, trips booked; details card; settings card; Edit photo menu), trip count in the ViewModel, three admin/policy screens rebuilt with shared header and card components, image scaling changed so the whole picture shows, tests updated. All tests passed. | `ProfileScreen.kt`, `ProfileViewModel.kt`, `ColorBlindMode.kt`, `AdminImagesScreen.kt`, `PolicyScreen.kt`, `AdminAccess.kt`, `ProfileScreenTest.kt`, `ColorBlindModeTest.kt`, `AdminAccessTest.kt`, `AdminProfilesScreenTest.kt` |
| 32 | 2026-11-30 | "Add the missing KDoc to all functions, properties and tests" | Documentation | `@param`/`@return` tags and property KDoc (comments only, no code changes) | 48 files |
| 33 | 2026-11-30 | "Add ability for admin to review owner-to-entrant message logs" | #47 | Admin screen listing owner-to-entrant message logs, with the database query and tests | TODO: fill in |
| 34 | 2026-11-30 | "Fix unresolved references in the theme and CampsiteTheme colours" | UI / Theme | Fixed the default colour schemes in `Theme.kt`, hooked the custom colours object into the theme, added the `highlight` and `onHighlight` colours | `Theme.kt`, `Color.kt`, `CampsiteColors.kt` |
| 35 | 2026-11-30 | Manage Lottery redesign: told Claude the Manage Lottery page didn't match our theme and asked it to make it shorter and easier to read | UI | Maximum winners, Maximum entrants and Registration period in one compact card, calendar date pickers, entrant list as small name chips, "Message the waitlist" button, changed CSV button text. Page is shorter and matches the theme. All tests passed. | `LotteryManagementScreen.kt`, `ReservationConfirmationScreen.kt`, `CampsiteReservationScreen.kt` |
| 36 | 2026-11-30 | Alerts: Mark all read and Decline: asked Claude to add a "Mark all read" button and a "Decline" button on lottery win alerts, based on the mockups | UI / Alerts | "Mark all read" clears the "New" tags and the bell dot; "Pick dates" and "Decline" buttons on win alerts, with Decline asking for confirmation; 2 intent tests. Alerts page matches mockup page 6. | `NotificationScreen.kt`, `HomeScreen.kt`, `DatabaseController.kt`, `LotteryManagementScreen.kt`, `AlertsScreenTest.kt` |

## ChatGPT usage

| # | Date | Prompt / subject | User story / issue | What was produced / used | Main files |
|---|---|---|---|---|---|
| 1 | 2026-11-28 | Asked ChatGPT to help implement campsite QR codes that link to campsite details, and to integrate the generated QR code into the app | US 02.02.01 | QR code generation using campsite information, integration with campsite screens and navigation, and test-case assistance. The QR codes work when scanned on another device with the app installed. | `QRCode.kt`, `CampsiteDetailScreen.kt`, `MyCampsitesScreen.kt`, `clasiCampsiteApp.kt`, `QRCodeTest.kt` |
| 2 | 2026-11-28 | Asked ChatGPT to help owners update their campsite lottery listing and optionally set a maximum waitlist capacity, including help with tests | US 02.04.06, US 02.04.07 | Assistance with campsite data and Firestore logic for listing updates and optional capacity, plus tests for updating lottery information, setting/removing capacity, and validating capacity against current entrants. Helped debug test setup and Compose testing issues. | `Campsite.kt`, `DatabaseController.kt`, `LotteryManagementScreen.kt`, `LotteryCapacityTest.kt` |

## Google Gemini usage

**Estimated comprehensiveness:** Moderate for Part 4 user stories, bug fixes, tests, and meeting summary formatting. All generated code was reviewed, integrated, and tested by the team before committing.

| Date | Prompt / subject | Output used |
|---|---|---|
| 2026-11-30 | "I want to add notifications when campsite is won or lost (#5), owner booked dates (#25), and owner past/active/cancelled reservations (#26)" | Generated `OwnerCampsiteScheduleScreen.kt`, `NotificationScreen.kt` UI updates, `DatabaseController.kt` notification helpers, and `LotteryManagementScreen.kt` draw/notify button. |
| 2026-11-30 | "fix shared lottery draw/booking, post-draw/owner joins" | Generated `AdminCampsitesViewModel.kt` / `AdminCampsitesScreen.kt` removal flow, and shared lottery draw/winner booking methods. |
