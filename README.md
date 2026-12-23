# pebblehub

**English** | [Русский](README.ru.md)

A lightweight Material 3 + WebView Android app for browsing and downloading public GitHub releases of metevkaa projects. New public repositories and releases show up automatically.

**Open from a link:** <https://metevkaa.github.io/open/> (or `/pebblehub/`) - opens the installed app, otherwise redirects to this repository. Scheme: `pebblehub://open` (old `metevka://open` still works).

- Package: `org.metevka.releases` (same as miu installer)
- Version: `0.1.0` (versionCode 1)
- Android 8.0+ (`minSdk 26`), `targetSdk`/`compileSdk` 35
- Stack: Kotlin, Jetpack Compose, Material 3, Android WebView, `androidx.webkit`, `org.json`
- Build: Gradle 8.11.1, AGP 8.7.3, Kotlin 2.0.21, JDK 17+

## Features

- **Clean feed.** Each repository shows its latest release: title, one main file (release APK), a "Show more" description toggle, "Other files" with a counter and "Previous releases" with a counter.
- **Auto-refresh.** Releases refresh on launch, when the app returns to the foreground (at most once per 30 seconds) and on pull-to-refresh. A new release moves the previous one to "Previous releases" without an app update.
- **One-tap downloads.** Files are downloaded via system `DownloadManager` to `Downloads/MetevkaReleases/<repository>/<tag>/<file>`. The row shows a spinner while downloading, then "open" and, for an installed APK, a checkmark.
- **Open and re-download.** Tapping a downloaded file opens the package installer or the default app. If the file is missing or cannot be opened, it starts downloading again.
- **Installed APK checkmark.** The app reads package name and versionCode from the downloaded APK. Once installed, tapping the checkmark launches the app; after uninstall it turns back into "open".
- **Offline cache.** The last successful GitHub response is kept. Without network, saved releases and a refresh error banner are shown.
- **Material You.** Dynamic light/dark colors on Android 12+, rose-lilac fallback on older versions. Colors are shared with the WebView page.
- **Language.** English and Russian, picked on first launch and changeable in settings without restart.
- **Settings.** Language and App sections. The app repository is hidden from the mods feed.

## Update button

The app checks the latest `pebblehub` release on launch, on feed refresh and on opening settings. If the latest version differs from the installed one, settings show the update button. It uses the same download pipeline as file rows:

1. Tap **Update** - the release APK downloads to `Downloads/MetevkaReleases/pebblehub/<version>/`.
2. While downloading, the button shows a spinner.
3. When finished, it becomes **Open** - tap to install. If the file is missing or fails to open, the download starts again.
4. After installation, it becomes **Installed** with a checkmark - tap to launch the app.

If a release has no APK, the release page opens in the browser. Check errors do not affect the feed.

## Project structure

```
app/src/main/
├── AndroidManifest.xml             # permissions, queries, App Links
├── assets/www/                     # local page in WebView
│   ├── index.html
│   ├── style.css
│   ├── app.js                      # i18n, state, render, Markdown, gestures
│   ├── logo-paths.js
│   └── favicon.svg
├── java/org/metevka/releases/
│   ├── MainActivity.kt             # thin entry point
│   ├── ReleasesViewModel.kt        # feed, cache, refresh, update check
│   ├── SettingsStore.kt            # language
│   ├── data/                       # GitHub API, models, cache, version comparison
│   ├── download/                   # DownloadCoordinator, DownloadStore, Downloader, ApkInspector
│   ├── ui/                         # Compose shell, settings, theme, strings
│   └── web/                        # WebView setup, JS bridge
├── res/
└── test/                           # JUnit tests for version comparison
```

Key points:
- The WebView loads only local assets via `WebViewAssetLoader`; external links open in the browser. The page has no network access (`connect-src 'none'`).
- GitHub data is fetched in Kotlin from public endpoints (`/users/metevkaa/repos`, `/repos/.../releases`), with gzip and limited concurrency. Only public repositories of `metevkaa` are shown; forks, drafts and `pebblehub` itself are excluded.
- `DownloadCoordinator` owns permissions (Android 8-9), the download broadcast receiver and opening files. `DownloadStore` exposes one `DownloadStates` flow (`completed`, `installed`, `active`), shared by the feed and settings.
- State, language and palette are pushed to the page as a single JSON payload. The page does not rebuild the DOM when only downloads change.
- Release descriptions are converted to safe Markdown from escaped text; raw HTML from GitHub never reaches the DOM.
- Downloads are allowed only from GitHub HTTPS hosts.

## Building

Requires JDK 17+ and Android SDK with `platforms;android-35` and `build-tools;35.0.0`.

```bash
export JAVA_HOME=/path/to/jdk21
export ANDROID_HOME=$HOME/Android/Sdk

./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
```

`local.properties` (git-ignored) needs `sdk.dir=...`. Release signing reads `METEVKA_RELEASES_STORE_FILE`, `METEVKA_RELEASES_STORE_PASSWORD`, `METEVKA_RELEASES_KEY_ALIAS`, `METEVKA_RELEASES_KEY_PASSWORD` or matching `metevkaReleases.*` entries in `local.properties`. Without them the release build is unsigned.

## Installation

1. Download `pebblehub-0.1.0-release.apk` from **Releases**.
2. Allow installing from unknown sources for the app you open the APK from.
3. The APK uses the same package and signing key as miu installer 0.0.11.

## License

GNU General Public License v3.0 - see [`LICENSE`](LICENSE).

Written with AI assistants.
