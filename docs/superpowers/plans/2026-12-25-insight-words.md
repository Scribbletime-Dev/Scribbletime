# Meaningful Insight Words Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** "Words on better / tougher days" in Insights shows only meaningful words: no common words in Dutch, English or the languages the notes are written in, only real patterns, and words the person hid stay hidden.

**Architecture:** Pure Kotlin stop-word logic in `domain/` (curated nl+en lists, mood allow list, language detection, thresholds), fed a ready-made `Set<String>` of blocked words from the UI layer. Bundled stopwords-iso lists live in `assets/stopwords/` and are read once by a small loader. Hidden words are a new field in `SettingsStore`.

**Tech Stack:** Kotlin 2.1, Jetpack Compose (Material 3), JUnit 4 unit tests, Gradle (`gradlew.bat`).

**Spec:** `docs/superpowers/specs/2026-12-25-insight-words-design.md`

## Global Constraints

- Offline only: no INTERNET permission, nothing leaves the phone.
- Every UI string in `res/values/strings.xml` **and** `res/values-nl/strings.xml`.
- `goed`, `leuk`, `good`, `nice`, `fun` are never blocked; the mood allow list wins over every stop list.
- Thresholds: skip words in **≥ 40 %** of mood notes; a word needs **≥ max(3, 5 % of mood notes)** notes; |delta| **≥ 0.3**; section needs **≥ 10** mood notes.
- Language detection: a bundled list applies when its words make up **≥ 10 %** of the word tokens in the notes; phone languages and app language always apply if a list exists.
- stopwords-iso (MIT) credited in `THIRD_PARTY_NOTICES.md`; its `nl` and `en` files are not shipped.
- Database stays at version 1 (no `Entry` change).
- Run `testDebugUnitTest` after every change to `domain/` or `data/`; `assembleRelease` must still pass.

## Review Focus

1. Uppercase and accented words (`Goed`, `Één`, `ŹLE`) must match the lower-case lists: test that `words()` lower-cases before lookup and the allow list matches `źle`.
2. Words with apostrophes or punctuation (`m'n`, `don't`, `goed!`) must be blocked or kept the same as the bare word: test `words("Goed! m'n don't")` returns `{"goed"}`.
3. Very few notes (0–9 with a mood) must show the existing hint text, not an empty or crashing section: test `compute` with 9 mood notes gives empty word lists.
4. A hidden word that is also a mood word (`goed`) must still be hideable: the person's choice wins over the allow list. Test in Task 4.
5. Missing or unreadable asset files must not crash Insights: the loader returns an empty map. Test in Task 3.

---

### Task 0: Local Android SDK (so tests run on this PC)

**Files:** `local.properties` (git-ignored)

- [ ] **Step 1:** Download Android command-line tools for Windows into `%LOCALAPPDATA%\Android\Sdk\cmdline-tools\latest`, then with `JAVA_HOME=%LOCALAPPDATA%\Programs\jdk17` run `sdkmanager "platforms;android-35" "build-tools;35.0.0"` and accept the licences.
- [ ] **Step 2:** Write `local.properties` with `sdk.dir=C\:\\Users\\pittp\\AppData\\Local\\Android\\Sdk`.
- [ ] **Step 3:** Run `gradlew.bat testDebugUnitTest`. Expected: BUILD SUCCESSFUL, 17 tests pass.

### Task 1: Curated stop words and mood allow list

**Files:**
- Create: `app/src/main/java/io/github/scribbletime/domain/StopWords.kt`
- Test: `app/src/test/java/io/github/scribbletime/domain/StopWordsTest.kt`

**Interfaces:**
- Produces: `object StopWords { val dutch: Set<String>; val english: Set<String>; val moodWords: Set<String>; fun blocked(extra: Set<String> = emptySet(), hidden: Set<String> = emptySet()): Set<String> }`
  - `blocked` = `(dutch + english + extra) - moodWords + hidden` (hidden wins over the allow list, Review Focus 4).

- [ ] **Step 1: Write the failing tests** `StopWordsTest`:
  - `dutchCommonWordsBlocked`: `blocked()` contains `van`, `naar`, `haar`, `hebben`, `heb`, `over`, `vandaag`, `gaan`, `gedaan`, `dingen`, `m'n`.
  - `englishCommonWordsBlocked`: contains `the`, `have`, `had`, `went`, `gone`, `thing`, `today`, `don't`.
  - `moodWordsKept`: `blocked(extra = setOf("goed", "good", "gut", "źle"))` contains none of `goed`, `leuk`, `good`, `nice`, `fun`, `gut`, `źle`.
  - `hiddenWinsOverAllowList`: `blocked(hidden = setOf("goed"))` contains `goed`.
- [ ] **Step 2:** Run `gradlew.bat testDebugUnitTest --tests "*StopWordsTest"`. Expected: FAIL (unresolved `StopWords`).
- [ ] **Step 3:** Implement `StopWords.kt`. `dutch` = the agreed list, groups 1–10 (spec "Design → 1. Stop words"), all lower case, without `goed`, `leuk`. `english` = the same kinds of words (spec). `moodWords` = the spec's allow list: en good, bad, nice, fun, great, happy, sad, tired; nl goed, leuk; de gut, schlecht; fr bien, bon, mal; es bien, bueno, mal; pl dobrze, źle; it bene, male; pt bem, bom, mal.
- [ ] **Step 4:** Run the tests again. Expected: PASS.
- [ ] **Step 5:** Commit: `git commit -m "Insights: curated Dutch and English stop words, mood allow list"`.

### Task 2: Thresholds, frequency rule, injected stop words

**Files:**
- Modify: `app/src/main/java/io/github/scribbletime/domain/Insights.kt` (remove the old `stopWords` set at lines 83–92; `compute`, `words`, `wordStats`)
- Test: `app/src/test/java/io/github/scribbletime/domain/InsightsCalculatorTest.kt`

**Interfaces:**
- Consumes: `StopWords.blocked()`
- Produces:
  - `InsightsCalculator.compute(entries: List<Entry>, today: LocalDate, days: Int = 30, stopWords: Set<String> = StopWords.blocked()): Insights` (drops `minWordCount`).
  - `InsightsCalculator.words(text: String, stopWords: Set<String>): Set<String>`.
  - Constants in `InsightsCalculator`: `MIN_MOOD_NOTES = 10`, `MIN_WORD_NOTES = 3`, `MIN_WORD_SHARE = 0.05`, `MAX_WORD_SHARE = 0.40`, `MIN_DELTA = 0.3`.

- [ ] **Step 1: Write the failing tests:**
  - Update `wordStats_findsWordsOnBetterAndTougherDays` to 12 mood notes: 4× "studio …" with mood 5, 4× "office …" with mood 1–2, 4× neutral mood 3 notes with distinct words. Assert first better word `studio`, first tough word `office`.
  - `wordStats_skipsWordsInMostNotes`: 12 mood notes all containing `koffie` plus the studio/office pattern → `koffie` in neither list.
  - `wordStats_needsTenMoodNotes`: 9 mood notes with a clear pattern → both lists empty (Review Focus 3).
  - `wordStats_ignoresSmallDifferences`: a word whose average is overall + 0.2 → not listed.
  - `wordStats_blocksDutchCommonWords`: Dutch notes where `van` and `hebben` follow the mood pattern → not listed; `lekker` is.
  - `words_normalisesCaseAndPunctuation`: `words("Goed! m'n don't", StopWords.blocked())` == `setOf("goed")` (Review Focus 1, 2).
- [ ] **Step 2:** Run `gradlew.bat testDebugUnitTest --tests "*InsightsCalculatorTest"`. Expected: the new tests FAIL.
- [ ] **Step 3:** Implement: `words` uses the given set; `wordStats` skips words with `count / moodNotes >= MAX_WORD_SHARE`, requires `count >= max(MIN_WORD_NOTES, ceil(MIN_WORD_SHARE * moodNotes))` and `|delta| >= MIN_DELTA`, and returns empty lists below `MIN_MOOD_NOTES`. Keep the `limit = 8` and the sort order.
- [ ] **Step 4:** Run all unit tests. Expected: PASS.
- [ ] **Step 5:** Commit: `git commit -m "Insights: stricter word thresholds, skip words in most notes"`.

### Task 3: Bundled lists for other languages and detection

**Files:**
- Create: `app/src/main/assets/stopwords/<iso>.txt` (56 files from stopwords-iso, one word per line, UTF-8, lower case, without `nl` and `en`)
- Create: `app/src/main/java/io/github/scribbletime/system/StopWordAssets.kt`
- Modify: `app/src/main/java/io/github/scribbletime/domain/StopWords.kt` (add `detect`)
- Modify: `THIRD_PARTY_NOTICES.md`, `.github/workflows/build.yml`
- Test: `app/src/test/java/io/github/scribbletime/domain/StopWordsTest.kt`, `app/src/test/java/io/github/scribbletime/system/StopWordAssetsTest.kt`

**Interfaces:**
- Consumes: `StopWords.blocked(extra, hidden)`
- Produces:
  - `StopWords.detect(texts: List<String>, lists: Map<String, Set<String>>, always: Set<String>, minShare: Double = 0.10): Set<String>`: language codes whose list covers ≥ `minShare` of all word tokens (tokens as `words()` splits them, before stop filtering), plus every code in `always` that `lists` contains.
  - `StopWordAssets.parse(files: Map<String, String>): Map<String, Set<String>>` (pure: file name → content) and `StopWordAssets.load(context: Context): Map<String, Set<String>>` (reads `assets/stopwords`, returns empty map on any error, Review Focus 5).

- [ ] **Step 1: Write the failing tests:**
  - `detect_picksSpanishForSpanishNotes`: lists `es` = {de, la, que, el, en, y}, `de` = {der, die, und}; Spanish texts → `setOf("es")`.
  - `detect_includesAlwaysLanguages`: `always = setOf("de", "xx")` → result contains `de`, not `xx`.
  - `detect_emptyNotes`: no texts → only `always ∩ lists.keys`.
  - `parse_skipsBlankLinesAndLowercases`: `parse(mapOf("es.txt" to "De\n\nla\n"))` == `mapOf("es" to setOf("de", "la"))`.
  - `parse_emptyInput`: `parse(emptyMap())` is empty.
- [ ] **Step 2:** Run the two test classes. Expected: FAIL.
- [ ] **Step 3:** Implement `detect` and `StopWordAssets`. Convert `stopwords-iso.json` (MIT, github.com/stopwords-iso/stopwords-iso) to the asset files and commit them. Then check every file for mood words and add any missing ones to `StopWords.moodWords`.
- [ ] **Step 4:** Add the stopwords-iso credit and MIT text to `THIRD_PARTY_NOTICES.md`. Add a `./gradlew assembleRelease` step after "Debug APK" in `build.yml`; it builds unsigned without secrets.
- [ ] **Step 5:** Run all unit tests and `gradlew.bat assembleRelease`. Expected: PASS, and `app/build/outputs/apk/release/*.apk` contains `assets/stopwords/es.txt`.
- [ ] **Step 6:** Commit: `git commit -m "Insights: bundled stop lists for other languages, language detection"`.

### Task 4: Hide words, wire everything into Insights, fix value wrap

**Files:**
- Modify: `app/src/main/java/io/github/scribbletime/data/SettingsStore.kt` (`hiddenWords: Set<String> = emptySet()`, read/write as JSON array like `tags`)
- Modify: `app/src/main/java/io/github/scribbletime/ui/DiaryViewModel.kt`
- Modify: `app/src/main/java/io/github/scribbletime/ui/screens/InsightsScreen.kt` (word rows lines ~305–325, compute call line 76)
- Create: `app/src/main/java/io/github/scribbletime/ui/screens/HiddenWordsScreen.kt`
- Modify: `app/src/main/java/io/github/scribbletime/ui/screens/SettingsScreen.kt` (entry next to "Manage tags", line ~320), `app/src/main/java/io/github/scribbletime/ui/ScribbletimeNav.kt` (route `hidden_words`)
- Modify: `res/values/strings.xml`, `res/values-nl/strings.xml`
- Test: `app/src/test/java/io/github/scribbletime/domain/InsightsCalculatorTest.kt`

**Interfaces:**
- Consumes: `StopWords.blocked`, `StopWords.detect`, `StopWordAssets.load`, `InsightsCalculator.compute(..., stopWords)`
- Produces: `DiaryViewModel.hideWord(word: String)`, `DiaryViewModel.unhideWord(word: String)`, `DiaryViewModel.stopWords: StateFlow<Set<String>>` (built from curated + detected lists + `settings.hiddenWords`; asset lists loaded once on `Dispatchers.IO`; detection recomputed when entries change; `always` = phone languages from `Resources.getSystem().configuration.locales` + `Languages.current()`).

- [ ] **Step 1: Write the failing test** `wordStats_hiddenWordNotListed`: `compute(list, today, stopWords = StopWords.blocked(hidden = setOf("studio")))` → `studio` not in `betterDayWords`.
- [ ] **Step 2:** Run it. Expected: PASS already if Task 2 is right. If it fails, fix `compute` first.
- [ ] **Step 3:** Implement the settings field, the ViewModel functions and `stopWords`, and pass `stopWords` into the `compute` call (`remember(filtered, today, stopWords)`).
- [ ] **Step 4:** UI:
  - Tapping a word row opens an `AlertDialog`: title `hide_word_title` ("Hide \"%1$s\"?" / "\"%1$s\" verbergen?"), text `hide_word_text` ("It won't appear in word patterns any more. You can bring it back in Settings." / "Het verschijnt niet meer bij woordpatronen. Je kunt het terugzetten in Instellingen."), buttons `hide` (Hide / Verbergen) and `cancel`.
  - Settings entry `hidden_words` (Hidden words / Verborgen woorden) opens `HiddenWordsScreen`: one row per word with a `restore` button (Restore / Terugzetten), empty text `hidden_words_empty` ("No hidden words." / "Geen verborgen woorden.").
  - Delta text: `maxLines = 1`, `softWrap = false`, `widthIn(min = 40.dp)` instead of a fixed `width(40.dp)`.
- [ ] **Step 5:** Run `gradlew.bat testDebugUnitTest assembleDebug assembleRelease`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 6:** Install on the S10 with `adb install -r` and check: no `van`/`naar`/`hebben` in the lists, `goed`/`lekker` can appear, hiding a word removes it and Settings restores it, the delta stays on one line in Typewriter font.
- [ ] **Step 7:** Update `HANDOFF.md`: replace the "word patterns use an English stop-word list" risk with how it works now, and add a line for a new language (its stopwords file is already bundled; add its mood words to `StopWords.moodWords`). Commit: `git commit -m "Insights: hide words, Dutch/English/other-language stop words wired in"`, push, check that CI is green.
