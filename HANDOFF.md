# Scribbletime: handover

*Status on 20 December 2026 (end of the first device-testing session). Read this first when continuing in VS Code (also useful as context for Claude Code).*

## In one paragraph

Scribbletime (working name) is a free, open-source, **offline** diary app for Android. You can write any number of notes per day, each with its own time, mood, tags and photos, and use filters and insights to spot patterns. The full feature set is written in Kotlin/Jetpack Compose, **including the approved light-vintage design** (colours, bundled fonts with a font picker, paper grain, the simplified calendar and Entries screens).

**Build status (20 Dec 2026):** the project **compiles** (debug and shrunk release build), and **all 17 unit tests pass**. Package ID: **`io.github.scribbletime`** (repository: `Scribbletime-Dev/Scribbletime`, see section 1). The built app has **no internet permission**. It has **not yet been run on a phone**, so on-device behaviour and the exact look still need checking.

---

## 1. Getting started

### Repository and test builds

**Done (20 Dec 2026):** the project is pushed to **https://github.com/Scribbletime-Dev/Scribbletime** (branch `main`) and the first GitHub Actions run is green.

- **Account:** `Scribbletime-Dev` is the project's own GitHub user account. Use only this account for Scribbletime.
- **Local git setup** (stored in `.git/config`, so other projects are not affected):
  - commits are made as `Scribbletime authors <371590985+Scribbletime-Dev@users.noreply.github.com>`;
  - `credential.https://github.com.username = Scribbletime-Dev` and the remote URL `https://Scribbletime-Dev@github.com/Scribbletime-Dev/Scribbletime.git` make Git Credential Manager push as that account.
- **Not in the repo** (see `.gitignore`): APK files, `Sounds/`, `Artwork/`, `Handoff/`.
- **Organization:** none. An earlier `ScribbleTime` organization was deleted on 20 Dec 2026; decision: **the repository stays at `Scribbletime-Dev/Scribbletime` for good** (mainly a personal app).
- **Package ID** `io.github.scribbletime` stays. It does not match the account name; that only matters if F-Droid asks for proof of ownership, which can be handled then.
- Actions runs the unit tests and builds a debug APK on every push to `main`: repository → **Actions** → latest run → download **scribbletime-debug-apk**, unzip, open `app-debug.apk` on the phone and allow installing from that source.
- **Debug signing:** `app/debug.keystore` is a shared debug key, committed on purpose (passwords `android`). Every debug build, local or from Actions, installs over the previous one without uninstalling. It is not the release key.
- When committing from Windows, keep `gradlew` executable: `git update-index --chmod=+x gradlew`.

### Build locally in VS Code (faster while tweaking)

1. Install **Android Studio** once, only to get the Android SDK (API 35) and JDK 17. Open it, let the setup wizard install the SDK, then close it.
2. If Gradle can't find the SDK, create `local.properties` in the project root:
   `sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk`
3. In VS Code, install a Kotlin extension for syntax highlighting.
4. Phone: Settings → About phone → tap **Build number** 7×, then turn on **USB debugging** in Developer options. Connect by USB.
5. **Terminal → Run Task**:
   - *Build debug APK*
   - *Install on phone (USB)*: builds, installs and starts the app
   - *Run unit tests*

### Package ID

Set to `io.github.scribbletime` (code under `app/src/main/java/io/github/scribbletime/`). Kept on purpose although the repository lives under `Scribbletime-Dev` (see section 1). It can never change after the first public release.

---

## 2. What the app does (all implemented in code)

### Writing
- **Multiple notes per day.** A day opens as a **timeline**: all notes in time order, note count and average mood at the top, **+ Note** to add one.
- **Note editor**: editable **time**, autosave, **delete** (with confirmation).
- **Mood per note**: Awful, Bad, Okay, Good, Great (stored as 1–5; 0 = no mood).
- **Tags** (activities), per note. Defaults: Work, Sport, Friends, Family, **Partner**, Music, Outdoors, Relaxed, Good sleep, Bad sleep, Productive. Add new ones from the editor; rename, reorder and delete in Settings → Manage tags.
- **Photos**, up to 5 per pick. Copied into private app storage, scaled to max 2048 px and re-encoded as JPEG, which also strips EXIF/GPS data.
- **Light Markdown**: headings, **bold**, *italic*, bullet lists, checklists; toolbar buttons and a preview mode. Stored as plain text.
- **Writing prompts** (20) and **templates** (Gratitude, Daily review, Three good things, Morning pages), in English and Dutch.
- **On this day**: notes from the same date in earlier years, shown on the day timeline.

### Patterns
- **Entries tab**: text search plus filters for **period** (7 days, 30 days, 3 months, year, all), **mood** and **tags** (a note needs all selected tags), in any combination. Matches are highlighted.
- **Insights tab** (follows the active filter): note count, current and longest **streak** (counted in days), average mood, mood distribution, **mood by tag**, average mood per weekday, last 30 days chart, **year in pixels**, and words that appear on better or tougher days.
- The calendar, the 30-day chart and year in pixels use the **average mood per day**. Filters, distribution, tags and words count **per note**.

### Habit and privacy
- **Daily reminder** at a chosen time; skipped if a note already exists that day.
  - Expanded: **five mood buttons** (each saves a note with that mood for the current time, without opening the app), **Write note** (opens a new note) and **Remind me in 1 hour** (one-off snooze; the daily time stays the same).
- **App lock** with fingerprint, face or the phone's PIN; relocks after 30 s in the background; also hides the app from screenshots and recent apps.
- **Home-screen widget**: today's average mood, note count and latest note; tap to open today.
- **Offline guarantee**: the manifest explicitly removes the INTERNET permission, even if a library adds it. Android cloud backup is off. No accounts, no analytics.

### Your data
- **Backup** as ZIP (notes + photos) or JSON; import merges notes by date + creation time and keeps the most recent edit.
- **Automatic daily backup** to a folder you choose (local or any cloud app that offers a folder); keeps the last 14.
- **Export** to PDF and Markdown, grouped per day with times; uses the active filter.
- **Import from Daylio** (CSV export): every row becomes a note with time, mood and tags.

### Languages
- English and Dutch.
- **First launch**: welcome screen with a language list (the phone's language preselected if available; names in their own language).
- **Settings → Language**: "Phone language" or any shipped language. On Android 13+ the choice also appears in Android's own per-app language setting.
- Adding a language: copy `res/values/strings.xml` and `arrays.xml` to `res/values-xx/`, translate, then add the locale to `res/xml/locales_config.xml` and `ui/Languages.kt`. About 10–20 KB per language. Big diary apps support 25–30.

---

## 3. Approved design (in `design/scribbletime-demo.html`, ported to the app)

### Look
- **Light vintage diary**: beige paper, a soft red margin line, blue-grey ruled lines in the editor, top and tab bar as light linen with a thin gold-brown **double line**.
- **Fine paper grain** (texture option A) over all paper surfaces: generated noise, so no image files needed.
- Active tab: small **wax-red ribbon**. Primary buttons: wax red.

### Colours (light mode)
| Use | Colour |
|---|---|
| Page paper | `#FBF7EE` |
| Darker paper (fields, bar tracks) | `#F2EADB` |
| Top / tab bar gradient | `#F4ECDB` → `#ECE2CD` |
| Background around the "book" (large screens) | `#E9E0CF` |
| Text (blue-black ink) | `#2C2A33` |
| Labels, chips, tags (sepia) | `#7A6649` |
| Secondary text | `#8A7A62` |
| Gold-brown (bar text, double lines) | `#6F5A3A` |
| Wax red (buttons, today's ring, active tab) | `#A8423A` |
| Lines / dividers | `rgb(122 102 73 / 28%)` |
| Ruled lines | `rgb(120 140 170 / 22%)` |
| Margin line | `rgb(196 90 80 / 35%)` |

Dark mode: paper `#26221C`, darker paper `#2F2A22`, bars `#3A3227` → `#332C22`, text `#ECE3CF`, sepia `#CBB894`, gold `#DCC79C`.

### Mood colours (red → green, vintage ink tones; same in demo, app, widget and notification)
| Mood | Colour |
|---|---|
| 1 Awful | `#A8322F` |
| 2 Bad | `#C46A32` |
| 3 Okay | `#C39A2E` |
| 4 Good | `#748F45` |
| 5 Great | `#2F6E45` |

Text on a mood circle is `#FBF3DE`.

### Fonts
- Default **Literata** (clear book serif) for all UI and note text.
- App title "Scribbletime" in **IM Fell English** (old print letter).
- **Settings → Font**: Clear (Literata), Classic (EB Garamond), Handwriting (Caveat, shown 35% larger), Typewriter (Courier Prime), Modern (Nunito Sans).
- **Settings → Text size**: Small, Medium, Large.
- Ruled lines in the editor follow the font and size, so text always sits on the lines. They are drawn from the measured text layout (`onTextLayout`, `LineHeightStyle.Trim.None`), so they also follow the phone's own font size; checked on the device on 25 Dec 2026 with several fonts and sizes.
- All are free Google Fonts (OFL), **bundled** in `res/font/` as subsetted static files (Latin + Latin Extended, about 1 MB together). Licence: `THIRD_PARTY_NOTICES.md`.

### Where it lives in the code
- `ui/theme/Theme.kt`: colour schemes (light/dark), `VintageColors` (paper, ink, sepia, gold, wax, lines), bundled fonts, `vintageTypography(font, size)`. Material You wallpaper colours are **off by default** (Settings → Wallpaper colours).
- `ui/theme/Vintage.kt`: `Modifier.paper()` (paper + grain), `Modifier.linenBar()` (bars with gold double line), `Modifier.dashedBottom()`, `VintageTopBar`.
- Grain tiles: `res/drawable-nodpi/paper_grain_light.png` and `paper_grain_dark.png` (256 px, regenerate with any noise tool if you want it stronger or softer).

### Screens
- **Calendar**
  - Month grid is the main element; month name without a note count.
  - Day circles are filled with that day's average mood colour, about **76% of the cell** so neighbours don't touch.
  - **Today**: thick (**5 px**) hand-drawn-style wax-red ring and a red, bold number; no "today" label.
  - Below the grid: one **Today** line (full date + note count, opens the day), with a full-width wax-red **+ Note** button directly under it.
  - No "On this day" line here (it lives on the day timeline), no colour legend.
- **Entries**
  - One search bar plus a **Filter** button with a count badge.
  - Period, mood and tags live in a **bottom sheet** whose button says "Show N notes".
  - Active filters appear as removable chips.
  - One summary line (count, average mood, thin colour bar).
  - Notes **grouped under one date heading per day**.
- **Notes in lists**: dated passages separated by dashed lines (not cards); photos look like small pasted prints.
- **Note editor** (changed on request, 20 Dec 2026): one compact row under the top bar with **Select mood** (opens a sheet with the five moods and "No mood"; the button then shows the chosen mood), the chosen tags as removable chips, **+ Add tag** (opens a sheet with all tags and **+ Tag** for a custom one) and a photo button. The ruled writing area starts right below (at least 60 % of the screen height); photos are shown below the text. Possible next step: move the photo button to the bottom as well.
- **Day timeline / insights / settings**: as in the demo.

---

## 4. Project map

```
scribbletime/
├── HANDOFF.md                this file
├── README.md                 public readme (features, building, signing, translations)
├── design/                   approved HTML design reference
├── .github/workflows/build.yml   CI: tests + debug APK; signed release on tags v*
├── .vscode/tasks.json        build / install / test tasks
├── gradle/libs.versions.toml dependency versions
└── app/src/
    ├── main/AndroidManifest.xml
    ├── main/res/             strings (values, values-nl), arrays (prompts, templates),
    │                         notification layout, icons, widget + locale config
    ├── main/java/io/github/scribbletime/
    │   ├── ScribbletimeApp.kt     app singletons; schedules reminder + auto-backup
    │   ├── MainActivity.kt   language gate, lock, deep links (notification, widget)
    │   ├── data/             Entry (one row per note), DAO, Room DB, repository,
    │   │                     settings, backup JSON/ZIP, PDF/Markdown export, Daylio import
    │   ├── domain/Insights.kt   filters, daily averages, streaks, tag/word stats (pure Kotlin)
    │   ├── system/           reminder + notification actions, auto-backup worker, widget
    │   └── ui/               navigation, ViewModel, moods, Markdown, languages, theme,
    │                         screens: Calendar, Day, NoteEditor, Entries, Insights,
    │                         Settings, Tags, Lock, Language
    └── test/                 unit tests: insights, Daylio import, backup JSON
```

**Stack**: Kotlin 2.1, Compose (BOM 2024.12), Material 3, Room 2.6 (KSP), Navigation Compose, WorkManager, Glance (widget), AndroidX Biometric, AppCompat (per-app language). Min SDK 26, target 35.

---

## 5. Next steps, in order

1. ~~**Push** to GitHub and check that Actions is green.~~ Done 20 Dec 2026 (`Scribbletime-Dev/Scribbletime`).
2. **Install and test on your phone** (checklist below). **In progress since 20 Dec 2026**: the maintainer is using the app for a few days and will come back with tweaks.
   - Test phone: Samsung Galaxy S10 (SM-G973F), Android 12, USB debugging on.
   - Install loop on the Windows PC (no Android SDK yet, so CI builds the APK): push → wait for the Actions run → `gh run download <run-id> -R Scribbletime-Dev/Scribbletime -n scribbletime-debug-apk` (**always pass the run id**, otherwise gh may fetch an older build) → `adb install -r app-debug.apk`.
   - Tools on that PC (since 25 Dec 2026 local builds work): Android SDK in `%LOCALAPPDATA%\Android\Sdk` (platform 35, build-tools 35.0.0, adb; installed with the new `android` CLI, always pass `--no-metrics`), portable JDK 17 in `%LOCALAPPDATA%\Programs\jdk17` (set `JAVA_HOME` to it), `local.properties` points at the SDK. CI also runs `assembleRelease` (unsigned) on every push.
   - Play Protect blocks the APK when opened from Files ("App geblokkeerd"); tap **Toch installeren**, or install over USB.
   - Fixed after the first device run: dark text in dark mode (default content colour is now the ink colour), light theme by default, live language preview on the first-launch screen, year in pixels as dots with ring for empty days, default tags translated, note editor redesigned (see section 3, "Note editor").
3. **Check the design on the phone** against `design/scribbletime-demo.html` (grain strength, circle sizes, today's ring, fonts, dark mode) and tweak.
4. **App icon: done 26 Dec 2026** (smiley with mood-coloured rays on a ruled page). The first version used Canva elements, which may not be used as a logo, so the maintainer redrew it themselves. Current logo (26 Dec 2026): `tools/icon/scribbletime-logo-transparent.png`, drawn on a generated ruled page; generator `tools/icon/make_icon.py`. On the four main tabs the top bar shows logo (`logo_mark`, 34dp) + "Scribbletime" on the left and the page title on the right (`VintageTopBar(showLogo = true)`); the Calendar tab now has its own title. Still open: screenshots.
5. **Release prep** (27 Dec 2026): release keystore made (`D:\Projects\Scribbletime\signing\`, outside the repo: `scribbletime-release.jks`, alias `scribbletime`, password in `README-BEWAAR-DIT.txt`; SHA-256 `9C:5F:58:42:…:9D:3F`). The maintainer backs it up in two places. The four secrets are set on `Scribbletime-Dev/Scribbletime`; a local signed build was verified with apksigner. `gh` has two accounts: use `gh auth switch` (Scribbletime-Dev for this repo). Release notes live in `release-notes/<tag>.md` (the workflow needs the file). **v0.1.0 published 27 Dec 2026** (https://github.com/Scribbletime-Dev/Scribbletime/releases/tag/v0.1.0; signed APK verified, same key fingerprint, no INTERNET permission). Next release: bump `versionCode` and `versionName` in `app/build.gradle.kts`, add `release-notes/<tag>.md`, push the tag. The maintainer's phone has a debug-signed build: moving to the release build needs ZIP backup → uninstall → install → restore. Then optionally **F-Droid** (the build already leaves out Google's dependency blob).
6. **Database migrations: required from now on**, not only after release, because the maintainer keeps a real diary in the app. Database is at version 2 (26 Dec 2026: `starred` added, `MIGRATION_1_2`). Every change to `Entry` needs a version bump and a Room migration (schemas are exported to `app/schemas/`); never a destructive fallback. Before installing a build that migrates, copy the phone database to `Backups/` (git-ignored) with `adb exec-out run-as io.github.scribbletime cat databases/<file>`.
7. **Starred notes** (26 Dec 2026): star in the editor top bar, star on note cards, star toggle next to the filter button on Entries plus a chip in the filter sheet. Backup format version 4 stores `starred`; exports show ★.

### Test checklist
- [ ] First launch shows the language screen; switching language in Settings works
- [ ] Add, edit, re-time and delete notes; several notes on one day; autosave when leaving
- [ ] Mood, tags, photos (add, view, remove), Markdown toolbar and preview, prompt, template
- [ ] Calendar colours = daily average; day timeline; "On this day" (needs a note dated a year ago)
- [ ] Entries search + each filter + combinations; Insights change with the filter
- [ ] Reminder fires (set the time a few minutes ahead); mood buttons save a note; Write note; snooze
- [ ] App lock (enable, background > 30 s, unlock); widget on the home screen
- [ ] Export ZIP → delete all → import ZIP restores notes and photos
- [ ] Automatic backup to a folder; PDF and Markdown export
- [ ] Daylio import with a real Daylio CSV
- [ ] Dark mode; Dutch texts; every font option and text size (editor lines follow the text)

### Known risks and open points
- **Not yet run on a device**: it compiles and the logic tests pass, but screens, notifications, widget, lock and backups have only been checked in code. Spacing and sizes may need tuning compared with the demo.
- **Daylio import** follows Daylio's documented CSV columns but hasn't been tested with a real export.
- **Notification mood buttons** use a custom layout (Android allows only three normal action buttons). Check how it looks on your phone's Android version.
- **Default tags** are translated (`default_tags` in `res/values*/arrays.xml`, same order in every language). Choosing a language, on first launch or in Settings, renames default tags that are still unchanged, also in existing notes; tags the person made or renamed stay as they are. A new language needs its own `default_tags` list.
- **Word patterns in Insights** (since 25 Dec 2026, design in `docs/superpowers/specs/2026-12-25-insight-words-design.md`): curated Dutch and English stop words always apply (`domain/StopWords.kt`); bundled stopwords-iso lists for 56 more languages (`assets/stopwords/`, MIT) apply when the notes are written in that language (≥ 10 % of the words) or it is a phone or app language; mood words (`goed`, `leuk`, `good`, `gut`, …) are never blocked; words in ≥ 40 % of mood notes are skipped; a word needs ≥ 3 notes and ≥ 5 %, a mood difference ≥ 0.3, and the section needs ≥ 10 mood notes. Tap a word to hide it; Settings → Hidden words restores it. Hidden words are not in the backup. **A new UI language**: add its curated list to `StopWords.kt` only if the bundled one is poor, and check its mood words are in `StopWords.moodWords`.
- **Name** "Scribbletime" is a working name. Check Play Store/F-Droid availability before the final choice.

---

## 6. Decisions log

| Decision | Choice |
|---|---|
| Platform / stack | Native Android, Kotlin + Compose, offline, open source (MIT) |
| UI language | English default; Dutch included; chosen on first launch |
| Notes per day | Multiple; mood, tags, photos and time **per note**; daily average for calendar views |
| Adding notes | Day opens as a timeline with **+ Note** |
| Mood colours | Red (bad) → green (good) |
| Style | Light vintage diary, beige, less brown; clearer default font with a font picker |
| Paper texture | Option A, fine grain |
| Mood colours | Vintage ink tones (red → green) |
| Theme | **Light by default** (does not follow the phone's dark mode); dark is an option in Settings → Theme |
| Wallpaper colours (Material You) | Off by default, so the paper look stays |
| Calendar | Grid first, smaller circles, thick wax ring for today, Today line + **+ Note** button, no month count, no "On this day" |
| Entries | Search + Filter sheet, removable chips, grouped by day |
| Reminder | Expanded notification with mood buttons, Write note, 1-hour snooze |
| Default tags | Includes **Partner** |
| Name | Scribbletime (working name) |
| Brand | Own brand, separate from the maintainer's other projects (never mention them in the repo); GitHub account **Scribbletime-Dev**, repository stays there (no organization); package ID `io.github.scribbletime`; license "The Scribbletime authors" |

## Folders and the Windows version (1 Jan 2027)

- Everything lives under one head folder, `D:\Projects\Scribbletime\`:
  - `android\`: this repository (`Scribbletime-Dev/Scribbletime`).
  - `desktop\`: the Windows version, its own repository `Scribbletime-Dev/Scribbletime-Desktop` (Compose Desktop, five languages, PIN encryption). v0.1.0 released 29 Dec 2026 as an MSI.
  - `signing\`: the Android release keystore and its password. Never commit or upload it.
- The two apps are separate diaries. Notes move between them with the backup ZIP (same format, v4).
- The Android code was not changed for the Windows version. Later features are added to both apps by hand.
