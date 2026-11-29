---
name: bump-app-version
description: Bump this repository's LASSO app version and build number across Android, iOS, and the shared Settings label. Use for app release version changes.
---

# Bump the app version

Use the requested version and build number as a pair, such as `1.5.6 (17)`.
If only the version is supplied, increment the current synchronized build number
by one. If existing build numbers disagree, resolve the intended build number
before editing.

Update every location below in the same change. Paths are relative to the
repository root.

| File | Required values |
| --- | --- |
| `composeApp/build.gradle.kts` | `android.defaultConfig.versionName` = version; `versionCode` = integer build number |
| `composeApp/src/commonMain/kotlin/com/lasso/lassoapp/screens/configuration/ConfigurationScreen.kt` | Display label = `LASSO v<version> (<build>)` |
| `iosApp/iosApp.xcodeproj/project.pbxproj` | Every app-target `MARKETING_VERSION` = version; every `CURRENT_PROJECT_VERSION` = build number, including both Debug and Release |
| `iosApp/iosApp/Info.plist` | `CFBundleShortVersionString` = version; `CFBundleVersion` = build number, stored as plist strings |

Commit `47216bf6fbfc8a9cfbcaf7cdd57ec5b3195d3bc7` is the reference
for this four-file bump procedure. Inspect the current files rather than assuming
their old values or line numbers still match that commit.

## Verification

- Search tracked source and configuration for the previous version and for
  `versionCode`, `versionName`, `CURRENT_PROJECT_VERSION`, `MARKETING_VERSION`,
  `CFBundleShortVersionString`, `CFBundleVersion`, and `LASSO v`. Check any new
  app-version locations discovered by this search; leave dependency versions and
  historical release documentation alone.
- Confirm Android, the displayed label, both Xcode configurations, and the plist
  agree on the requested version and build. Parse the plist to confirm it remains
  valid XML.
- Run `git diff --check` and review the diff for unrelated edits. A version-only
  change needs consistency checks; a full app build is only needed if executable
  logic or build behavior also changes.

## Response after the bump

After completing and verifying the version bump, return a brief Spanish paragraph
summarizing the user-facing changes since the previous version bump. Use plain
prose without bullet points or headings, like release notes ready to copy.

Identify the commit for the version being replaced from Git history, then review
the subsequent commits through the release being prepared. Use commit messages
and relevant diffs to support the summary; exclude version-only changes and do not
present uncommitted work as committed changes. If there are no functional changes
in that range, say so briefly in Spanish. Mention verification failures separately
if any remain.

Example style (adapt the content to the actual commits):

Se agregó la edición de bloqueos de horario con nombres personalizados, la
visualización de citas y sus detalles en Inicio, y una nueva pantalla de
administración para gestionar socios, licencias y empleados. También se realizaron
ajustes visuales y de navegación en el calendario y formularios.
