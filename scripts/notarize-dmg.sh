#!/bin/bash
# Sign the outer DMG and submit using credentials stored in macOS Keychain.
set -euo pipefail

if [[ $# -ne 1 || "$1" != *.dmg || ! -f "$1" ]]; then
    echo "Usage: bash scripts/notarize-dmg.sh /path/to/Lasso.dmg" >&2
    exit 1
fi
if [[ "$(uname -s)" != Darwin ]]; then
    echo "Notarization requires macOS and Xcode command-line tools." >&2
    exit 1
fi

dmg="$(cd "$(dirname "$1")" && pwd)/$(basename "$1")"
profile="${LASSO_NOTARY_PROFILE:-lasso-notary}"
result="$dmg.notarization.json"

xcrun --find notarytool >/dev/null
xcrun --find stapler >/dev/null
command -v python3 >/dev/null
if [[ -n "${LASSO_MAC_SIGNING_IDENTITY:-}" ]]; then
    # Compose 1.9.3 signs the app bundle but leaves the outer disk image unsigned.
    codesign --force --timestamp --sign "$LASSO_MAC_SIGNING_IDENTITY" "$dmg"
fi
codesign --verify --verbose=2 "$dmg"
signature="$(codesign --display --verbose=4 "$dmg" 2>&1)"
if [[ "$signature" != *"Authority=Developer ID Application:"* ]]; then
    echo "The DMG must be signed with a Developer ID Application certificate." >&2
    echo "Build with -Pcompose.desktop.mac.sign=true and LASSO_MAC_SIGNING_IDENTITY set." >&2
    exit 1
fi

# notarytool can finish successfully even when Apple's verdict is Invalid.
xcrun notarytool submit "$dmg" --keychain-profile "$profile" \
    --wait --output-format json > "$result"
status="$(python3 -c 'import json, sys; print(json.load(open(sys.argv[1]))["status"])' "$result")"
if [[ "$status" != Accepted ]]; then
    echo "Apple notarization status: $status. Submission details: $result" >&2
    submission_id="$(python3 -c 'import json, sys; print(json.load(open(sys.argv[1]))["id"])' "$result")"
    xcrun notarytool log "$submission_id" --keychain-profile "$profile" "$dmg.notarization-log.json"
    exit 1
fi

xcrun stapler staple "$dmg"
xcrun stapler validate "$dmg"
spctl --assess --type open --context context:primary-signature --verbose=2 "$dmg"
echo "Signed, notarized, and stapled DMG ready: $dmg"
