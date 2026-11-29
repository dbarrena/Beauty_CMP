# Signed macOS releases outside the App Store

Lasso uses the bundle ID `com.lasso.desktop` and the existing Compose Desktop
packager. The release script builds a Developer ID signed app with hardened
runtime and secure timestamps, signs its DMG, submits it to Apple's notary service,
checks acceptance, staples the DMG ticket, and verifies the mounted app with
Gatekeeper. It only copies the installer into the release directory after those
checks pass. Ordinary development builds do not require a certificate.

## One-time setup on your Mac

1. Install Xcode, open it once to finish installation and accept the license, and
   select it in Xcode Settings > Locations > Command Line Tools. Check:

   ```sh
   xcode-select -p
   xcrun --find notarytool
   xcrun --find stapler
   java -version
   ```

   Use a full JDK 17 or 21 matching the Mac's CPU architecture. Users receive the
   bundled Java runtime; they do not need Java installed. Use the same JDK for
   Gradle and packaging. If needed, select your installed JDK before the build:

   ```sh
   export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
   ```

2. Use your existing Apple Developer Program membership. In Keychain Access,
   choose Certificate Assistant > Request a Certificate from a Certificate
   Authority, and save the certificate signing request to disk. In
   [Certificates, Identifiers & Profiles](https://developer.apple.com/account/resources/certificates/add),
   create a **Developer ID Application** certificate using that request.
   Download and double-click the certificate to install it. You may need your
   team's Account Holder to create this certificate.

   In Keychain Access > My Certificates, the certificate must expand to show its
   private key. A certificate downloaded without its matching private key cannot
   sign. If it was created on another Mac, import its password-protected `.p12`
   export instead. Keep the private key and exports out of Git.

   Your iOS Apple Distribution certificate is a different certificate. A
   Developer ID Installer certificate is unnecessary for this drag-to-Applications
   DMG workflow.

3. Find the full signing identity:

   ```sh
   security find-identity -v -p codesigning
   ```

   Copy the complete name, including `Developer ID Application:` and the team ID:

   ```sh
   export MACOS_SIGNING_IDENTITY='Developer ID Application: Your Name or Company (TEAMID)'
   ```

   You can put this export in your local shell configuration; it is not a secret.
   Leave your login keychain unlocked while signing and allow `codesign` access
   to the private key when macOS prompts. If the certificate is in a different
   keychain, also set `MACOS_SIGNING_KEYCHAIN` to its absolute path.

4. At [account.apple.com](https://account.apple.com), generate an app-specific
   password under Sign-In and Security. Store notarization credentials in
   Keychain with the following command, replacing the Apple ID and team ID:

   ```sh
   xcrun notarytool store-credentials 'lasso-notary' \
     --apple-id 'you@example.com' \
     --team-id 'XQ962KH5F9'
   ```

   Enter the **app-specific password** at the secure prompt. Do not put your
   normal Apple Account password, app-specific password, or private keys in the
   repository. The team ID above comes from this repository's iOS configuration;
   confirm that it matches the team on your Developer ID certificate.

   Verify the stored profile:

   ```sh
   xcrun notarytool history --keychain-profile 'lasso-notary'
   ```

   To use an existing profile under another name, set
   `MACOS_NOTARY_PROFILE='your-profile-name'`.

The bundle ID is separate from the iOS app's `com.lasso.mobile`. This direct
distribution setup uses no restricted capabilities and does not require an
App Store Connect listing or Mac App Store provisioning profiles. Revisit
provisioning if you later add capabilities that require it.

## Build a release

From the repository root, with the signing identity exported:

```sh
bash scripts/release-macos.sh
```

The script uploads the built app inside its DMG to Apple for notarization and
waits for the result. It does not upload to the App Store or publish to a website.
Notarization and signing require an internet connection.

Successful installers are copied into:

```text
composeApp/build/releases/macos/arm64/Lasso-<version>.dmg
# or .../x86_64/... when built on an Intel Mac
```

The script prints the exact installer path and a separate build directory
containing `notarization.json` and `notarization-log.json`. Inspect Apple's log for
warnings even when the submission succeeds. A failed build or notarization exits
with an error and does not copy a new installer into the release directory; an
older successful installer may still be there.

Build separately on Apple Silicon and Intel Macs with matching JDKs if supporting
both architectures. These installers are not universal binaries. Use distinct
download names or folders for the two architectures. Test the final DMG by
downloading it through a browser on another Mac, installing it in Applications,
and exercising login, persisted sessions, calendar rendering and database access.
Gatekeeper assessment does not replace testing the signed JVM and native libraries.

Distribute the final **DMG** without altering its contents after signing. The
ticket is stapled to that DMG; if you later distribute a ZIP or standalone app,
you must prepare and staple that distribution separately. Repeat the release
workflow for every changed build. A normal first-open internet download
confirmation may still appear.

## Local signing without notarization

To build only a signed local DMG:

```sh
./gradlew :composeApp:packageDmg \
  -Pcompose.desktop.mac.sign=true \
  "-Pcompose.desktop.mac.signing.identity=$MACOS_SIGNING_IDENTITY"
```

Compose's `compose.desktop.mac.signing.keychain` property optionally selects a
keychain. Signing alone is not a complete public release; use the release script
for notarization, container signing, stapling and verification.

## Direct distribution versus the Mac App Store

For this JVM desktop app, direct distribution is the shorter initial route:
Developer ID signing plus automated notarization, followed by hosting the DMG.
Mac App Store distribution additionally requires sandboxing, store signing and
provisioning, an App Store Connect submission with metadata, and App Review.
Compose's App Store/TestFlight workflow also needs careful handling of JVM and
native library packaging under the sandbox. This repository is currently
configured for direct distribution.

The App Store provides managed installation, updates and discovery. With direct
distribution, you provide hosting and a way for users to get updates; this change
does not implement an automatic updater. Both options use your existing program
membership.

References:

- [Apple: Developer ID](https://developer.apple.com/developer-id/)
- [Apple: custom notarization workflow](https://developer.apple.com/documentation/security/customizing-the-notarization-workflow)
- [Apple: macOS distribution comparison](https://developer.apple.com/macos/distribution)
- [Compose: signing and notarization](https://github.com/JetBrains/compose-multiplatform/blob/master/tutorials/Signing_and_notarization_on_macOS/README.md)
