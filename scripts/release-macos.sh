#!/bin/bash
# Build, sign, notarize and verify a DMG. Run with bash scripts/release-macos.sh.
set -euo pipefail

if [[ "$(uname -s)" != Darwin ]]; then
    echo "macOS releases must be built on a Mac." >&2
    exit 1
fi
: "${MACOS_SIGNING_IDENTITY:?Set MACOS_SIGNING_IDENTITY to Developer ID Application: Your Name (TEAMID)}"
if [[ "$MACOS_SIGNING_IDENTITY" != "Developer ID Application: "* ]]; then
    echo "Use a Developer ID Application certificate, including its full name." >&2
    exit 1
fi
profile="${MACOS_NOTARY_PROFILE:-lasso-notary}"
root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$root"
xcrun --find notarytool >/dev/null
xcrun --find stapler >/dev/null
# Validate the stored credentials before spending time on a build.
xcrun notarytool history --keychain-profile "$profile" --output-format json >/dev/null

mkdir -p "$root/composeApp/build"
release_dir="$(mktemp -d "$root/composeApp/build/macos-release.XXXXXX")"
gradle_args=(
    :composeApp:packageDmg
    "-Pcompose.desktop.mac.sign=true"
    "-Pcompose.desktop.mac.signing.identity=$MACOS_SIGNING_IDENTITY"
    "-Plasso.mac.releaseOutput=$release_dir"
)
if [[ -n "${MACOS_SIGNING_KEYCHAIN:-}" ]]; then
    gradle_args+=("-Pcompose.desktop.mac.signing.keychain=$MACOS_SIGNING_KEYCHAIN")
fi
./gradlew "${gradle_args[@]}"

app="$release_dir/main/app/Lasso.app"
codesign --verify --deep --strict --verbose=2 "$app"
signature="$(codesign --display --verbose=4 "$app" 2>&1)"
if [[ "$signature" != *"Authority=$MACOS_SIGNING_IDENTITY"* || "$signature" != *"runtime"* ]]; then
    echo "The app must have the requested Developer ID signature and hardened runtime." >&2
    exit 1
fi
shopt -s nullglob
dmgs=("$release_dir/main/dmg/"*.dmg)
if [[ ${#dmgs[@]} -ne 1 ]]; then
    echo "Expected exactly one DMG in $release_dir/main/dmg." >&2
    exit 1
fi
dmg="${dmgs[0]}"

# Sign the outer container as well as the app signed by Compose.
sign_args=(--force --timestamp --sign "$MACOS_SIGNING_IDENTITY")
if [[ -n "${MACOS_SIGNING_KEYCHAIN:-}" ]]; then
    sign_args+=(--keychain "$MACOS_SIGNING_KEYCHAIN")
fi
codesign "${sign_args[@]}" "$dmg"
codesign --verify --strict --verbose=2 "$dmg"
submission="$release_dir/notarization.json"
# Keep Apple's response even when submission is rejected or interrupted.
submit_exit=0
xcrun notarytool submit "$dmg" --keychain-profile "$profile" --wait --output-format json > "$submission" || submit_exit=$?
submission_id="$(plutil -extract id raw -o - "$submission" 2>/dev/null || true)"
if [[ -n "$submission_id" ]]; then
    xcrun notarytool log "$submission_id" --keychain-profile "$profile" "$release_dir/notarization-log.json"
fi
status="$(plutil -extract status raw -o - "$submission" 2>/dev/null || true)"
if [[ $submit_exit -ne 0 || "$status" != Accepted ]]; then
    echo "Notarization was not accepted. See $submission and any notarization-log.json beside it." >&2
    exit 1
fi
xcrun stapler staple "$dmg"
xcrun stapler validate "$dmg"
spctl --assess --type open --context context:primary-signature --verbose=2 "$dmg"

# Assess the actual app users receive, rather than only the local build bundle.
mount_dir="$(mktemp -d "$release_dir/mount.XXXXXX")"
cleanup() {
    hdiutil detach "$mount_dir" -quiet || true
}
trap cleanup EXIT
hdiutil attach "$dmg" -readonly -nobrowse -mountpoint "$mount_dir" -quiet
codesign --verify --deep --strict --verbose=2 "$mount_dir/Lasso.app"
spctl --assess --type execute --verbose=2 "$mount_dir/Lasso.app"
hdiutil detach "$mount_dir" -quiet
trap - EXIT
rmdir "$mount_dir"

destination="$root/composeApp/build/releases/macos/$(uname -m)"
mkdir -p "$destination"
cp "$dmg" "$destination/$(basename "$dmg")"
echo "Verified release: $destination/$(basename "$dmg")"
echo "Apple's submission and log: $release_dir"
