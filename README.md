# Lasso Compose Multiplatform

## Desktop (Windows, macOS, Linux)

The desktop app uses the shared login, persisted session, calendar ViewModel, API,
appointment forms, calendar blocks, event cards, overlap placement and drag snapping.
Its shell lives in `composeApp/src/desktopMain`: a month/team sidebar, day and
three-day views, pinned column headers, scrollbars, and direct mouse dragging.
Login, calendar, point of sale, and subscription plans are available. Sign in with an existing
Lasso account; the app uses the same backend as the mobile app.

Open **Suscripción** from the calendar's account menu.
Calendar, point of sale, and subscription share the workspace navigation rail;
switching screens preserves the calendar filters and the current POS cart.
Trial usage comes from `sales/usage`; administrators can open Stripe Checkout or
the billing portal through the existing authenticated `billing` endpoints. Returning
from the browser refreshes membership; **Actualizar** also refreshes it manually.
The server must have its Stripe billing configuration enabled. No payment details
or Stripe secrets are stored in the desktop app.

Use JDK 17 (the repository's Gradle 8.13 wrapper does not support running on JDK 24):

```powershell
$env:JAVA_HOME = 'C:\Users\Diego\.jdks\ms-17.0.15' # or your installed JDK 17
.\gradlew.bat :composeApp:run
```

On macOS, run from the repository root:

```sh
./gradlew :composeApp:run
```

This builds and launches the native `Lasso.app` bundle so the Dock icon and hover
name both identify Lasso. The first launch takes longer while Gradle prepares the
bundled runtime; subsequent launches reuse it when unchanged.

To build a macOS installer on a Mac:

```sh
./gradlew :composeApp:packageDmg
```

Find the `.dmg` in `composeApp/build/compose/binaries/main/dmg`. Open it, drag
`Lasso.app` into Applications, and launch Lasso from Applications. The app includes
its Java runtime, so installed users do not need Gradle or a separate JDK. Build
on the same Mac architecture as the target machines (Apple Silicon or Intel).

Run shared calendar and desktop mouse interaction tests:

```powershell
.\gradlew.bat :composeApp:desktopTest
```

Build an app image with `:composeApp:createDistributable`. Native installers use
`:composeApp:packageDistributionForCurrentOS` and must be built on their target OS
(Windows MSI packaging also needs WiX). Session data is stored in the user's
`LOCALAPPDATA/Lasso` on Windows, `Library/Application Support/Lasso` on macOS,
or `$XDG_DATA_HOME/lasso` (default `~/.local/share/lasso`) on Linux.

Dragging currently changes time within the same day and employee, matching mobile.
Calendar times follow the device's system timezone, also matching mobile.

Window styling uses the light `#F8F8FA` background on Windows 11 and macOS.
Windows uses native DWM caption colors. macOS uses a transparent native title bar
over the app background with a light appearance and reserved space for the title
and traffic-light controls. Verify native macOS appearance on a Mac; Windows
builds cannot exercise AppKit rendering or produce the macOS distribution.
