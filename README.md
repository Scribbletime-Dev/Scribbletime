# Scribbletime

A free, open-source, offline diary for Android. Write as many notes per day as you like, each with its own time, mood, tags and photos, and use the insights to spot patterns.

**Writing**
- Any number of notes per day, autosaved. A day opens as a timeline; tap **+ Note** to add one, and set its time.
- Five moods (Awful → Great) per note; the calendar shows each day's average mood.
- Tags (activities such as Work, Sport, Friends), managed and ordered in Settings.
- Star the notes that matter and filter on starred notes.
- Up to 5 photos per pick; photos are scaled down and stripped of EXIF/GPS data.
- Light Markdown: headings, bold, italic, bullet lists, checklists, with a preview mode.
- Writing prompts and templates (gratitude, daily review, three good things, morning pages).
- "On this day": what you wrote on the same date in earlier years.

**Patterns**
- Filter by text, mood, tags and period (7 days → all time), in any combination.
- Filters and insights work per note; the calendar, the 30-day chart and the year in pixels use the daily average.
- Insights follow the active filter: mood distribution, mood by weekday, **mood by tag**, last 30 days, a **year in pixels**, streaks, and the words that show up on your better and tougher days.

**Habit and privacy**
- Daily reminder at a time you pick; skipped if you already wrote a note today. Expand it to log a mood with one tap (saved as a note for that moment), jump straight into a new note, or snooze it for an hour.
- App lock with fingerprint, face or the phone's PIN; hides the app from screenshots and recent apps.
- Home-screen widget with today's average mood, note count and latest note.
- No internet permission (explicitly removed in the manifest), no accounts, no analytics. Android cloud backup is off.

**Your data**
- Backups as ZIP (notes + photos) or JSON; import matches notes on date + creation time and keeps the most recent edit.
- Automatic daily backup to a folder you choose (keeps the last 14).
- Export to PDF or Markdown (respects the active filter).
- Import from Daylio (CSV export): every Daylio entry becomes a note with its time and mood; activities become tags.

A light vintage diary look: beige paper with fine grain, ruled pages, wax-red accents, and a choice of five bundled fonts and three text sizes.

English and Dutch UI. The app asks for a language on first launch and it can be changed any time in Settings (also via Android's per-app language setting on Android 13+).

## Install

1. On your phone, open the [latest release](https://github.com/Scribbletime-Dev/Scribbletime/releases/latest) and download `scribbletime-v….apk`.
2. Open the file. Android asks once to allow installs from your browser or file manager: allow it.
3. Google Play Protect may warn that it doesn't know the app, because it isn't from the Play Store. Choose *More details* → *Install anyway*.

Updates install over the previous version and keep your notes. Requires Android 8.0 or newer.

## Tech

Kotlin · Jetpack Compose (Material 3, Material You colours) · Room · Navigation Compose · WorkManager · Glance (widget) · AndroidX Biometric. Min SDK 26 (Android 8.0), target SDK 35.

```
app/src/main/java/io/github/scribbletime/
├── ScribbletimeApp.kt          app singletons (database + repository)
├── MainActivity.kt
├── data/                  Room entity, DAO, repository, settings, backup, PDF/Markdown export, Daylio import
├── domain/Insights.kt     filtering + pattern calculations (pure Kotlin, unit-tested)
├── system/                reminder, auto-backup worker, home-screen widget
└── ui/
    ├── ScribbletimeNav.kt      bottom navigation + routes
    ├── DiaryViewModel.kt  shared state, including the active filter
    ├── Mood.kt            the five moods, their labels and colours
    ├── Markdown.kt        the small Markdown subset used in entries
    ├── theme/
    └── screens/           Calendar, Day (timeline), NoteEditor, Entries, Insights, Settings, Tags, Lock
```

## Building

You need JDK 17 and the Android SDK (API 35).

### In VS Code

1. Install the Android command-line tools (or Android Studio, just for the SDK) and set `ANDROID_HOME`, or create `local.properties` with `sdk.dir=C:\\Users\\<you>\\AppData\\Local\\Android\\Sdk`.
2. Install a Kotlin extension for syntax highlighting and code navigation.
3. Use **Terminal → Run Task**:
   - *Build debug APK* → `app/build/outputs/apk/debug/app-debug.apk`
   - *Install on phone (USB)*: turn on USB debugging on the phone first
   - *Run unit tests*

### From the command line

```bash
./gradlew assembleDebug        # Windows: .\gradlew.bat assembleDebug
./gradlew installDebug
./gradlew testDebugUnitTest
```

### On GitHub

Every push to `main` runs the tests and uploads a debug APK as a workflow artifact (Actions tab → latest run → *scribbletime-debug-apk*).

If you commit from Windows, keep `gradlew` executable for the Linux runner:

```bash
git update-index --chmod=+x gradlew
```

## Signed releases

Push a tag like `v0.1.0` to publish a GitHub release with a signed APK. Add these repository secrets first:

| Secret | Value |
| --- | --- |
| `KEYSTORE_B64` | your release keystore, base64-encoded |
| `KEYSTORE_PASSWORD` | keystore password |
| `KEY_ALIAS` | key alias |
| `KEY_PASSWORD` | key password |

Create a keystore once with `keytool -genkeypair -v -keystore release.jks -keyalg RSA -keysize 4096 -validity 10000 -alias scribbletime`. Back it up: you can never update the app for existing users without it. Never commit it (`*.jks` is in `.gitignore`).

Locally, set `SCRIBBLETIME_KEYSTORE`, `SCRIBBLETIME_KEYSTORE_PASSWORD`, `SCRIBBLETIME_KEY_ALIAS` and `SCRIBBLETIME_KEY_PASSWORD`, then run `./gradlew assembleRelease`.

## Distribution

- **GitHub Releases**: free, done by the workflow above.
- **F-Droid**: free, and the natural home for open-source apps. The build already leaves out Google's dependency-info blob, which F-Droid requires.
- **Google Play**: one-time developer registration fee.

## Translations

All UI text is in `app/src/main/res/values/strings.xml` and `arrays.xml` (prompts, templates). Copy them to `values-xx/`, translate, then add the locale to `res/xml/locales_config.xml` and to `Languages.all` in `ui/Languages.kt`. Each language adds roughly 10–20 KB to the app. Default tag names are translated per language; the word patterns use bundled stop-word lists (`assets/stopwords/`, from stopwords-iso, MIT) for 58 languages.

## Keeping users' data safe

The package ID is `io.github.scribbletime` and can never change. Every change to `Entry` needs a database version bump plus a Room `Migration` (never a destructive fallback); the exported schemas in `app/schemas/` make that testable.

## License

MIT, see [LICENSE](LICENSE).
