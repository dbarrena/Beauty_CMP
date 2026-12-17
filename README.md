# Lasso Compose Multiplatform

## Desktop (Windows, macOS, Linux)

The desktop app uses the shared login, persisted session, calendar ViewModel, API,
appointment forms, calendar blocks, event cards, overlap placement and drag snapping.
Its shell lives in `composeApp/src/desktopMain`: a month/team sidebar, day and
three-day views, pinned column headers, scrollbars, and direct mouse dragging.
Login, calendar, point of sale, and subscription plans are available. Sign in with an existing
Lasso account; the app uses the same backend as the mobile app.

Open **Suscripción** using the Lasso double-S icon in the navigation rail.
Trial accounts see a dismissible startup notice on desktop with their remaining
sales and a link to the Premium plan.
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

For public downloads, follow [macOS signing and notarization](docs/macos-distribution.md).
The ordinary `packageDmg` command above is for local testing; distribution builds
must explicitly enable Developer ID signing and then notarize and staple the DMG.

Run shared calendar and desktop mouse interaction tests:

```powershell
.\gradlew.bat :composeApp:desktopTest
```

Build an app image with `:composeApp:createDistributable`. Native installers use
`:composeApp:packageDistributionForCurrentOS` and must be built on their target OS
(Windows MSI packaging uses the WiX tools downloaded by Compose). Session data is stored in the user's
`LOCALAPPDATA/Lasso` on Windows, `Library/Application Support/Lasso` on macOS,
or `$XDG_DATA_HOME/lasso` (default `~/.local/share/lasso`) on Linux.

Build the Spanish Windows installer with JDK 17 and `:composeApp:packageMsi`.
It uses the existing Lasso artwork and offers **Crear un acceso directo en el
escritorio** and **Iniciar Lasso** on the completion page; both are checked by
default and run only when clicking **Finalizar** after a successful installation.
The app installs for the current Windows user under `%LOCALAPPDATA%\LassoDesktop`,
separate from its existing data folder. Remove an older all-users install
before switching to this per-user installer. Uninstall removes the desktop shortcut;
silent installs do not launch Lasso or create that optional desktop shortcut.
The MSI is written to `composeApp/build/compose/binaries/main/msi/`.
Windows installer sources and its isolated verification script are in
`composeApp/installer/windows/`.

To build the Microsoft Store MSIX on Windows with JDK 17:

```powershell
.\gradlew.bat :composeApp:packageMsix
```

Install the Windows SDK's MSIX packaging tools first, or set `MAKEAPPX_PATH` to
the SDK's x64 `makeappx.exe` (with `makepri.exe` in the same directory).
The package includes scaled and transparent unplated icon variants and a resource
index so Windows does not add a colored plate behind the taskbar/app-list logo.
The script also discovers SDK tools extracted under
`composeApp/build/tools/windows-sdk/`. It packages the desktop app and bundled
Java runtime directly, without running the MSI installer. The output is
`composeApp/build/compose/binaries/main/msix/Lasso-<version>.0-x64.msix`.
The Store version follows the desktop version with a final zero component.
This package targets x64 Windows 10 version 2004 and later.

The manifest in `composeApp/installer/msix/` uses the reserved `Lasso App` display
name, `Lasso.LassoApp` Store identity and publisher. Upload the unsigned `.msix` to that product's
**Packages** section in Partner Center; Microsoft signs Store distribution.
Local installation needs a separate test signing or developer registration step.
Before submitting, test the packaged app's login, calendar, POS, subscription
checkout and saved session. In the submission's restricted capability explanation,
describe `runFullTrust` as required to run the Kotlin/JVM desktop app and its bundled
Java runtime as the current user. Store certification and listing requirements
still apply.

Dragging currently changes time within the same day and employee, matching mobile.
Calendar times follow the device's system timezone, also matching mobile.

Window styling uses the light `#F8F8FA` background on Windows 11 and macOS.
Windows uses native DWM caption colors. macOS uses a transparent native title bar
over the app background with a light appearance and reserved space for the title
and traffic-light controls. Verify native macOS appearance on a Mac; Windows
builds cannot exercise AppKit rendering or produce the macOS distribution.
