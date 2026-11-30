# Clasic-events (clasiCampsite)

## Project Description
**Clasic-events** (clasiCampsite) is an Android app for booking popular campsites through a fair lottery. Campers join a campsite's waiting list during its registration period, winners are drawn at random, and winners pick their nights and reserve. Campsite owners register their campsites and run the lotteries, and administrators keep the app safe by removing content that breaks app policy.

## Features
**Entrants (campers)**
- Search and filter campsites by location, dates, and number of guests
- Scan a campsite's QR code to open its details
- View campsite details, photos, map location, rules, ratings and reviews
- Join or leave a campsite's lottery waiting list
- Get alerts when they win or lose a lottery, and mark all alerts as read
- Pick dates and reserve after winning, or decline the spot
- View active and past trips, cancel a reservation, and download confirmations as CSV
- Rate and review campsites, and message campsite owners
- Manage their profile and turn notifications on or off

**Campsite Owners**
- Register campsites with name, location, description, occupancy, price, tags, rules, a photo and a map location
- View and edit their campsites from a "My Campsites" list, and share each one with its own QR code
- Set a registration period, a booking period, the number of winners and an optional waiting list capacity
- Have lotteries drawn automatically when registration closes, or draw them by hand
- List several campsites, including other owners' campsites, together in a shared lottery
- View the entrants on their waiting list, send them notifications, and see every notification they have sent
- See booked dates and active, past and cancelled reservations, message guests, and reject a reservation with a reason

**Administrators**
- Browse and remove campsites, profiles, images and reviews that break app policy (removing an owner also removes their campsites)
- Review notification logs and owner-to-entrant message logs
- View the app as a regular user

## WOW Factor: Colour Blind Mode
Users can choose a colour blind mode in their Profile: **Protanopia**, **Deuteranopia** or **Tritanopia**. The whole app switches to a colour palette that is easier to tell apart for that type of colour blindness. The choice is saved to their profile and is used every time they open the app.

## Team Members

| Name | GitHub Username | CCID | Main Area (Part 4) |
| :--- | :--- | :--- | :--- |
| Emery Theroux | [emery-collab](https://github.com/emery-collab) | eptherou | Owner lotteries, campsite QR codes, lottery capacity |
| Evan Rosenblood | [EvanRosenblood](https://github.com/EvanRosenblood) | ewrosenb | Setup, profile, admin roles and profiles, admin images, colour blind mode |
| Keya Modi | [Keya_M](https://github.com/KeyaModi) | kmodi1 | Lottery engine and automatic draw, messaging, reviews, admin notification and message logs |
| Dhavanil Patel | [dhavanilp](https://github.com/dhavanilp) | dhavanil | Finding campsites, win/lose notifications, owner bookings, shared lotteries, admin campsite and review removal |
| Manush Patel | [Manush10](https://github.com/Manush10) | manush | Booking and reservations, cancellations, campsite rules, rejecting reservations, QR scanner, UI redesign |
| Steve Thomas | [SteveThomas3269](https://github.com/SteveThomas3269) | ssthoma1 | Owner campsites (register, view/edit, My Campsites, photo and map), notifying the waitlist, sent notifications, campsite scenes |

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

## Third-Party Libraries
Our app uses the following third-party libraries and services. Their source code is not copied into this repository; Gradle downloads them when the app is built.

| Library | Version | What we use it for | Main files | License |
| :--- | :--- | :--- | :--- | :--- |
| [ZXing core](https://github.com/zxing/zxing) | 3.5.3 | Creates the QR code for each campsite | `QRCode.kt` | Apache License 2.0 |
| [Google code scanner](https://developers.google.com/ml-kit/vision/barcode-scanning/code-scanner) (ML Kit, Google Play services) | 16.1.0 | Scans campsite QR codes inside the app | `QRScanner.kt` | [ML Kit Terms of Service](https://developers.google.com/ml-kit/terms) |
| [Firebase Cloud Firestore](https://firebase.google.com/docs/firestore) | Firebase BoM 35.1.0 | Stores all app data (campsites, lotteries, reservations, notifications, profiles) | `DatabaseController.kt` | Apache License 2.0 |
| [kotlinx-coroutines-play-services](https://github.com/Kotlin/kotlinx.coroutines) | 1.10.2 | Lets the app wait for Firestore results with `await()` | `DatabaseController.kt` | Apache License 2.0 |
| [Jetpack Compose](https://developer.android.com/develop/ui/compose) and [Navigation Compose](https://developer.android.com/develop/ui/compose/navigation) | Compose BoM 2026.02.01, Navigation 2.9.8 | Builds the screens and moves between them | All screens, `clasiCampsiteApp.kt` | Apache License 2.0 |

# AI Usage Log

## AI tools used

| AI model | Used for | Used by |
|---|---|---|
| Gemini | Refining code, planning | Dhavanil |
| Claude | Refined Kotlin code, error checks, pre-marking against the rubric, documentation, Git troubleshooting | Keya, Manush, Dhavanil, Steve, Evan, Emery |
| Copilot | Tiny errors, adding imports | Keya, Manush, Dhavanil, Steve, Evan, Emery |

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
| 8 | 2026-11-03 | "Show a lottery winner the dates they can reserve" | US 01.04.01 | Help refining the available-dates logic and screen, and drafting early lottery unit tests | `AvailableDatesScreen.kt`, `Lottery.kt`, `DatabaseController.kt`, `LotteryTest.kt` |
| 9 | 2026-11-06 | "Let a winner of a multi-campsite lottery choose a campsite and dates and reserve them" | US 01.04.02 (#7) | Help refining campsite and date picking and saving the reservation, plus test suggestions | `AvailableDatesScreen.kt`, `Reservation.kt`, `BookingTest.kt`, `ReservationTest.kt` |
| 10 | 2026-11-06 | "Let a winner decline their reservation" | US 01.04.03 (#8) | Help refining the decline button and how the decline is saved, plus test suggestions | `AvailableDatesScreen.kt`, `Lottery.kt`, `BookingTest.kt` |
| 11 | 2026-11-06 | "Write UI tests for joining a lottery and fix the admin profile tests" | #4, admin tests | Help refining instrumented tests and debugging test failures | `JoinLotteryTest.kt`, `AdminProfilesScreenTest.kt` |
| 12 | 2026-11-24 | "Show a user their active and past reservations" | US 01.06.01, 01.06.02 (#27) | Help refining the My Trips lists and active/past rules, plus test suggestions | `CampsiteReservationScreen.kt`, `Reservation.kt`, `MyReservationsTest.kt` |
| 13 | 2026-11-24 | "Let a user cancel a reservation" | US 01.07.01 (#28) | Help refining the cancel button, confirm dialog and Firestore update, plus test suggestions | `CampsiteReservationScreen.kt`, `DatabaseController.kt`, `ReservationTest.kt` |
| 14 | 2026-11-24 | "Confirm a cancellation by notification and CSV" | US 01.07.02 (#29) | Help refining the cancellation message and CSV download, plus test suggestions | `CampsiteReservationScreen.kt`, `Reservation.kt`, `MyReservationsTest.kt` |
| 15 | 2026-11-24 | Campsite photo and map location: asked Claude to help finish #17 by adding a promotional photo and a map location to the register campsite form, with step-by-step code to type in myself | #17 | Help refining the photo picker (image resizing), the "Find from location" button and the coordinate checks, plus test suggestions. Owners can add or remove a photo and set a map location when registering or editing a campsite. All tests passed. | `CampsiteForm.kt`, `CampsiteFormViewModel.kt`, `CampsiteFormScreen.kt`, `Campsite.kt`, `DatabaseController.kt`, `CampsiteFormTest.kt`, `OwnerCampsiteScreenTest.kt` |
| 16 | 2026-11-25 | "Make entrants accept the campsite rules before reserving" | US 02.11.01 (#35) | Help refining the rules checkbox/dialog required before Reserve, plus test suggestions | `AvailableDatesScreen.kt`, `Reservation.kt`, `BookingTest.kt` |
| 17 | 2026-11-25 | Admin roles and View as: asked Claude to help add admin roles (admins set by a boolean in Firebase) so admin buttons on Home only show for admins, plus a Profile dropdown to view the app as a regular user; asked for pastable code and git commands | US 03.11.01 | Help refining the `AdminAccess` check (device ID and admin flag in Firestore), the in-memory "View as" setting, the "Admins only" message, and intent tests. Only admins see admin buttons and can switch to viewing as a user. All tests passed. | `AdminAccess.kt`, `HomeScreen.kt`, `ProfileScreen.kt`, `ProfileViewModel.kt`, `User.kt`, `AdminAccessTest.kt` |
| 18 | 2026-11-26 | Removing owners and admin images: asked Claude to help make removing an owner's profile also remove their campsites, and to build an admin screen to browse every uploaded image and remove one after confirming | US 03.07.01, 03.06.01, 03.03.01 | Help refining the function that deletes an owner's campsites, the admin images screen and ViewModel, the confirm dialog, and intent tests. All tests passed. | `AdminProfilesViewModel.kt`, `DatabaseController.kt`, `AdminImagesScreen.kt`, `AdminImagesViewModel.kt`, `HomeScreen.kt`, `clasiCampsiteApp.kt`, `AdminProfilesScreenTest.kt`, `AdminImagesScreenTest.kt` |
| 19 | 2026-11-27 | "Let an owner reject a reservation with a reason" | US 02.08.01 (#32) | Help refining the reject sheet, Firestore update and camper notification, plus test suggestions | `OwnerCampsiteScheduleScreen.kt`, `DatabaseController.kt`, `OwnerRejectReservationTest.kt` |
| 20 | 2026-11-27 | "Let an owner see the notifications they have sent" | US 02.10.02 (#34) | Help refining the Sent Notifications screen, view model and grouping model, plus test suggestions | `SentNotificationsScreen.kt`, `SentNotificationsViewModel.kt`, `SentNotice.kt`, `SentNoticeTest.kt`, `SentNotificationsScreenTest.kt` |
| 21 | 2026-11-27 | "Fix the browse list and lottery flow, add missing KDoc and user-story labels to tests, and fix merge conflicts" | Part 3 feedback | Bug fixes, KDoc, US test labels, merge-conflict fixes | Many files (commits `5dd2986`, `61a4df8`) |
| 22 | 2026-11-27 | Owner notifies the waitlist: asked Claude to help with US 02.10.01, where an owner sends a notification to everyone on their campsite's lottery waitlist, with step-by-step code to type myself | US 02.10.01 | Help refining the notify waitlist screen and the sending logic (skips anyone with notifications off), plus test suggestions. Entrants see it in Alerts. All tests passed. | `WaitlistNotice.kt`, `NotifyWaitlistViewModel.kt`, `NotifyWaitlistScreen.kt`, `CampsiteFormScreen.kt`, `NotificationScreen.kt`, `DatabaseController.kt`, `clasiCampsiteApp.kt`, `WaitlistNoticeTest.kt`, `NotifyWaitlistScreenTest.kt` |
| 23 | 2026-11-27 | Colour blind mode (WOW factor): asked Claude to help add a Profile dropdown with Regular and the 3 types, change the app's colours for each, and save the choice | WOW factor | Help refining the `ColorBlindMode` object, the protanopia/deuteranopia/tritanopia palettes, saving and loading the chosen mode, test suggestions, and user story text for the board. All tests passed. | `ColorBlindMode.kt`, `Theme.kt`, `MainActivity.kt`, `User.kt`, `ProfileScreen.kt`, `ProfileViewModel.kt`, `ColorBlindModeTest.kt` |
| 24 | 2026-11-28 | "Fix the leftover merge errors and add the Campsite UI theme" | UI | Merge error fixes, plus help refining the colour theme, shapes, type, shared components and icons | `ui/theme/` files, `CampsiteComponents.kt`, `res/drawable/ic_` icon XML files |
| 25 | 2026-11-29 | "Add an in-app QR scanner and a lottery start date, and write tests for reviews, messaging and logs" | US 01.12.01, 02.02.01, 02.04.03; tests for 01.13.02, 01.14.01, 02.12.01, 03.08.01, 03.12.01 | Help refining the QR scanner and QR code helpers and the registration start date, plus test suggestions | `QRScanner.kt`, `QRCode.kt`, `QRCodeTest.kt`, `ReviewsMessagesAndLogsTest.kt`, `LotteryPeriodTest.kt` |
| 26 | 2026-11-29 | "Finish the remaining user stories: admin ratings/reviews/photos, shared lotteries with other owners, campsite rules, map and calendar" | US 03.03.01, 03.06.01, 03.09.01, 03.10.01, 02.04.08, 02.01.02, 02.06.01 | Help refining the admin images and reviews screens, shared lottery with other owners, map button and availability calendar, plus test suggestions | `AdminImagesScreen.kt`, `AdminReviewsScreen.kt`, `SharedLotteryScreen.kt`, `ViewOnMapButton.kt`, `SharedLotteryTest.kt` |
| 27 | 2026-11-29 | "Fix the failing instrumented tests" | All tests (PR #100) | Help debugging scrolling and tap issues so tests pass on small screens | 11 test files, `LotteryManagementScreen.kt` |
| 28 | 2026-11-29 | "Make every screen match the full-design mockups" | UI (all screens) | Help refining the Home, Browse, Campsite details, Alerts, My trips, Profile, My Campsites, Bookings, Admin Profiles, Reservation confirmation and Sent notifications screens to match the mockups, plus the nav bar, icons and campsite scenes; tests updated to match | 13 screen/component files, 10 icons, 9 test files (commit `c73c14b`) |
| 29 | 2026-11-29 | Cartoon campsite pictures: showed Claude our UI mockups and asked for cartoon campsite pictures like the ones in them; later asked it to make the Alpine Meadow and Misty Forest scenes look nicer | UI | Help drafting 4 vector scenes (Sunset Lake, Alpine Meadow, Misty Forest, Night Sky). Each campsite always gets the same scene, picked from its ID, shown whenever it has no photo. Two scenes were redrawn after our feedback. | `scene_sunset_lake.xml`, `scene_alpine_meadow.xml`, `scene_misty_forest.xml`, `scene_night_sky.xml`, `CampsiteComponents.kt`, `CampsiteSceneTest.kt`, plus one line each in `HomeScreen.kt`, `CampsiteListScreen.kt`, `CampsiteDetailScreen.kt`, `MyCampsitesScreen.kt`, `AdminCampsitesScreen.kt`, `AvailableDatesScreen.kt`, `CampsiteReservationScreen.kt`, `ReservationConfirmationScreen.kt` |
| 30 | 2026-11-29 | Profile and admin screen redesign: asked Claude to help redesign Profile to match page 7 of the mockups using the shared components, with colour blind mode as a dropdown row; then to redesign Admin images, App policy and "Admins only" screens without changing test tags | UI | Help refining the Profile layout (header, details card, settings card, Edit photo menu), the trip count in the ViewModel, and the admin/policy screens using shared components; image scaling adjusted so the whole picture shows; tests updated. All tests passed. | `ProfileScreen.kt`, `ProfileViewModel.kt`, `ColorBlindMode.kt`, `AdminImagesScreen.kt`, `PolicyScreen.kt`, `AdminAccess.kt`, `ProfileScreenTest.kt`, `ColorBlindModeTest.kt`, `AdminAccessTest.kt`, `AdminProfilesScreenTest.kt` |
| 31 | 2026-11-30 | "Add the missing KDoc to all functions, properties and tests" | Documentation | `@param`/`@return` tags and property KDoc (comments only, no code changes) | 48 files |
| 32 | 2026-11-30 | "Add ability for admin to review owner-to-entrant message logs" | #47 | Help refining the admin screen listing owner-to-entrant message logs, the database query, and test suggestions | `AdminNotificationLogscreen.kt`, `Notificationlog.kt`, `DatabaseController.kt`, `clasiCampsiteApp.kt`, `ReviewsMessagesAndLogsTest.kt` |
| 33 | 2026-11-30 | "Fix unresolved references in the theme and CampsiteTheme colours" | UI / Theme | Fixed the default colour schemes in `Theme.kt`, hooked the custom colours object into the theme, added the `highlight` and `onHighlight` colours | `Theme.kt`, `Color.kt`, `CampsiteColors.kt` |
| 34 | 2026-11-30 | Manage Lottery redesign: told Claude the Manage Lottery page didn't match our theme and asked it to help make it shorter and easier to read | UI | Help refining the layout: Maximum winners, Maximum entrants and Registration period in one compact card, calendar date pickers, entrant list as small name chips, "Message the waitlist" button, changed CSV button text. Page is shorter and matches the theme. All tests passed. | `LotteryManagementScreen.kt`, `ReservationConfirmationScreen.kt`, `CampsiteReservationScreen.kt` |
| 35 | 2026-11-30 | Alerts: Mark all read and Decline: asked Claude to help add a "Mark all read" button and a "Decline" button on lottery win alerts, based on the mockups | UI / Alerts | Help refining "Mark all read" (clears the "New" tags and the bell dot) and the "Pick dates" and "Decline" buttons on win alerts (Decline asks for confirmation), plus 2 intent tests. Alerts page matches mockup page 6. | `NotificationScreen.kt`, `HomeScreen.kt`, `DatabaseController.kt`, `LotteryManagementScreen.kt`, `AlertsScreenTest.kt` |
| 36 | 2026-11-30 | Campsite form redesign: asked Claude to group the campsite form into cards to match the app's design | UI | Help regrouping the register/edit campsite form into cards | `CampsiteFormScreen.kt` |
| 37 | 2026-11-30 | Shared lottery redesign: asked Claude to restyle the shared lottery screen to match the app's design | UI | Help restyling the shared lottery screen | `SharedLotteryScreen.kt` |
| 38 | 2026-11-03 | Prompt not recorded: help writing tests for registering and editing a campsite | US 02.01.01 to 02.01.04 | Help drafting parts of the campsite form unit tests and owner campsite intent tests | `CampsiteFormTest.kt`, `OwnerCampsiteScreenTest.kt` |

## ChatGPT usage

| # | Date | Prompt / subject | User story / issue | What was produced / used | Main files |
|---|---|---|---|---|---|
| 1 | 2026-11-28 | Asked ChatGPT to help implement campsite QR codes that link to campsite details, and to integrate the generated QR code into the app | US 02.02.01 | QR code generation using campsite information, integration with campsite screens and navigation, and test-case assistance. The QR codes work when scanned on another device with the app installed. | `QRCode.kt`, `CampsiteDetailScreen.kt`, `MyCampsitesScreen.kt`, `clasiCampsiteApp.kt`, `QRCodeTest.kt` |
| 2 | 2026-11-28 | Asked ChatGPT to help owners update their campsite lottery listing and optionally set a maximum waitlist capacity, including help with tests | US 02.04.06, US 02.04.07 | Assistance with campsite data and Firestore logic for listing updates and optional capacity, plus tests for updating lottery information, setting/removing capacity, and validating capacity against current entrants. Helped debug test setup and Compose testing issues. | `Campsite.kt`, `DatabaseController.kt`, `LotteryManagementScreen.kt`, `LotteryCapacityTest.kt` |
| 3 | 2026-11-06 | "Write me test cases for campsites in my database" | US 02.01.01 | Draft test cases for saving and loading campsites in Firestore | `CampsiteDatabaseTest.kt` |
| 4 | 2026-11-06 | "Write me test cases for my lottery management" | US 02.04.05, US 02.09.01 | Draft intent tests for the lottery management screen | `LotteryManagementScreenTest.kt` |
| 5 | 2026-11-06 | "Provide a layout for my lotterymanagementscreen" | US 02.09.01 | UI and function layout for the lottery management screen | `LotteryManagementScreen.kt` |

## Google Gemini usage

**Estimated comprehensiveness:** Moderate for Part 4 user stories, bug fixes, tests, and meeting summary formatting. All generated code was reviewed, integrated, and tested by the team before committing.

| Date | Prompt / subject | Output used |
|---|---|---|
| 2026-11-30 | "I want to add notifications when campsite is won or lost (#5), owner booked dates (#25), and owner past/active/cancelled reservations (#26)" | Generated `OwnerCampsiteScheduleScreen.kt`, `NotificationScreen.kt` UI updates, `DatabaseController.kt` notification helpers, and `LotteryManagementScreen.kt` draw/notify button. |
