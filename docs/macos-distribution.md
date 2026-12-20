# Signed and notarized macOS downloads

Lasso's direct-download bundle ID is `com.lasso.lassoapp`. This workflow uses
Compose's Developer ID signing, hardened runtime, secure timestamp, and default
JVM entitlements for the app and bundled native code. It does not enable App Sandbox;
the Mac App Store requires a separate configuration and review.

## One-time certificate setup

Use the Mac that will build releases and an active Apple Developer Program membership.
Creating a Developer ID certificate in the developer portal requires the Account Holder role.

1. Open **Keychain Access**, then **Keychain Access > Certificate Assistant >
   Request a Certificate From a Certificate Authority**.
2. Enter your email and a common name (your name or organization). Leave the CA
   email empty, choose **Saved to disk**, and save the `.certSigningRequest` file.
   Keychain Access keeps the corresponding private key on this Mac.
3. Open [Apple Developer Certificates](https://developer.apple.com/account/resources/certificates/add).
   Select **Developer ID Application** (under Developer ID if grouped), continue,
   upload the request, and download the `.cer`. Use the current/default certificate
   authority option if Apple asks. A Developer ID Installer certificate is not needed
   for this DMG workflow.
4. Double-click the `.cer` to install it in your login keychain. In **My Certificates**,
   expand it and confirm a private key appears underneath. Keep the default trust settings.
5. Confirm the signing identity:

   ```sh
   security find-identity -v -p codesigning
   ```

   It should list `Developer ID Application: Your Name (TEAMID)`. If it lists zero
   identities, check that the certificate and private key are together in an unlocked
   keychain and that the certificate is valid. A `.cer` by itself on another Mac
   does not contain the private key.

Keep an encrypted `.p12` backup of the certificate **and private key** in a secure
location if you need recovery or another build Mac. Never commit it or share it in chat.

Apple's reference: [Create Developer ID certificates](https://developer.apple.com/help/account/certificates/create-developer-id-certificates/).

## One-time notarization credentials

Find your Team ID in [Developer membership details](https://developer.apple.com/account).
At [Apple Account](https://account.apple.com), open **Sign-In and Security >
App-Specific Passwords** and generate a password named `Lasso notarization`.

In your own Terminal, run:

```sh
xcrun notarytool store-credentials "lasso-notary" \
  --apple-id "you@example.com" \
  --team-id "YOURTEAMID"
```

Enter the **app-specific password** when prompted. The tool validates the credentials
and saves them in Keychain; the password does not go in the repository or shell command.
Do not use your normal Apple Account password. The release script reads this Keychain
profile. To use another profile name, export `LASSO_NOTARY_PROFILE`.

## Build, notarize, and validate a release

Run these commands from the repository root on macOS with a compatible JDK
(the current Gradle wrapper supports JDK 17 or 21):

```sh
export LASSO_MAC_SIGNING_IDENTITY='Developer ID Application: Your Name (TEAMID)'
./gradlew :composeApp:packageDmg -Pcompose.desktop.mac.sign=true
```

Replace the identity with the exact quoted name printed by `security find-identity`.
Approve Keychain access for Apple's signing tools if prompted. The full signing
identity is public information, not a password. Alternatively, configure
`compose.desktop.mac.signing.identity` in your user-level `~/.gradle/gradle.properties`.
Compose also supports `compose.desktop.mac.signing.keychain` for a specific keychain.

Find the newly built DMG under `composeApp/build/compose/binaries/main/dmg/`, then pass
its exact filename (including any architecture suffix) to the script:

```sh
bash scripts/notarize-dmg.sh "/absolute/path/to/the/newly-built/Lasso.dmg"
```

Keep `LASSO_MAC_SIGNING_IDENTITY` exported for this step: Compose signs the app
bundle, and the script uses that identity to sign the outer DMG. If it is unset,
the script requires a DMG that has already been signed.

The script signs and verifies the DMG, submits it to Apple, waits for an **Accepted**
verdict, staples the ticket, validates the ticket, and checks Gatekeeper's assessment.
It writes the submission result beside the DMG; if Apple rejects it, it also retrieves
the diagnostic log. Do not distribute a rejected build. For a network error or interrupted
submission, consult the saved result and `xcrun notarytool history --keychain-profile lasso-notary`
before resubmitting. If a submission is still processing, use `notarytool info` or `wait`
with its submission ID and the same profile.

Open the final DMG and verify the contained app (adjust the mount path if necessary):

```sh
codesign --verify --deep --strict --verbose=2 "/Volumes/Lasso/Lasso.app"
codesign --display --verbose=4 "/Volumes/Lasso/Lasso.app"
spctl --assess --type execute --verbose=2 "/Volumes/Lasso/Lasso.app"
```

Confirm the Developer ID authority, `com.lasso.lassoapp` identifier, timestamp, and
`runtime` flag. Test login, network requests, calendar, POS, subscription browser links,
and PDF/file features from the installed app. Also download the final DMG through a
browser on a clean Mac or user account to exercise Gatekeeper with download quarantine.
A normal first-open confirmation can still appear.

Upload the **stapled DMG** to your download host without modifying its contents.
Repeat build, signing, notarization, and stapling for every release and each architecture.

References: [Compose signing](https://github.com/JetBrains/compose-multiplatform/blob/master/tutorials/Signing_and_notarization_on_macOS/README.md)
and [Apple notarization](https://developer.apple.com/documentation/security/notarizing-macos-software-before-distribution).
