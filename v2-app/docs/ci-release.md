# Releases: an installable APK on every tag

`.github/workflows/release-apk.yml` runs when **any tag is pushed**. It runs the tests, builds the APK and creates a GitHub Release with the files attached; install the APK on your phone from the release page and test what is implemented so far.

## Cut a release
```bash
git switch v2-app            # the tag must point at a commit that contains the workflow
git tag v0.1.0 && git push upstream v0.1.0
```
Then open **GitHub ▸ Releases** (the run takes ~10–15 min; progress under the **Actions** tab). Tags with a dash (`v0.2.0-beta1`) become *pre-releases*. You can also run it by hand: **Actions ▸ Release APK ▸ Run workflow** (uploads the files as a workflow artifact, no release).

## What is attached
| File | Purpose |
|---|---|
| `HitandFut-DataHub-<tag>.apk` | **Install this.** The native Data Hub (19 screens) on the real game engine with a generated demo studio. |
| `hitandfut-plugin-<tag>.aar`, `hitandfut-datahub-<tag>.aar` | For the Unity project (bridge + Data Hub). |
| `SHA256SUMS.txt` | Checksums. |

Version name = the tag without `v`; version code = the workflow run number (always increasing).

## One-time setup: a stable signing key (strongly recommended)
Android only installs an update over an existing app when both APKs are signed with the **same key**. Without secrets the workflow signs with a throw-away debug key, so every release has a different signature and you must uninstall the old app first (the release notes say so).

```bash
v2-app/tools/make-keystore.sh          # creates ~/hitandfut-release.jks and prints four values
```
Add them under **GitHub ▸ Settings ▸ Secrets and variables ▸ Actions ▸ New repository secret**: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`. Keep the `.jks` file (and its password) somewhere safe; if it is lost, future builds cannot update installed copies.

## Also included
`ci.yml` runs the content checks, all Kotlin tests and a debug APK build on every push to `v2-app` / `v2/**` and on pull requests (the APK is kept as a 14-day artifact).

## Verified / not verified
* ✔ Both workflows are valid YAML; the exact build commands were run locally for the signed path (version 0.3.1-beta1 / code 42, signature verified with `apksigner`) and the unsigned path (debug key).
* ✘ **Not yet run on GitHub** (the runner is not available from here). The first tag is the real test. If the first run fails, send me the failing step's log.
* Pushing a workflow file needs a GitHub token with the **workflow** scope; if the push is rejected for that reason, push from a terminal logged in with such a token or add the file in the GitHub web UI.

## Later: the Unity app
When Unity builds exist the same workflow gets a second job using [GameCI](https://game.ci) (`unity-builder`) with the repository secrets `UNITY_LICENSE`, `UNITY_EMAIL`, `UNITY_PASSWORD`, producing a Unity APK that is attached to the same release. That needs your Unity licence and the Unity project in the repo, so it is deferred.

## "Same as LeaderApp"
I could not see that project from here. If you want identical behaviour (naming, release notes layout, signing, extra steps), paste its workflow file and I will align this one.
