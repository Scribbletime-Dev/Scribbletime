# Insights: meaningful words on better and tougher days

*Design, 25 Dec 2026. Status: waiting for approval.*

## Why

Insights → "Words on better days / Words on tougher days" is meant to show which **meaningful** words go with better or tougher moods: what you did, who you saw, what happened. On the device it mostly shows common words instead: `van`, `naar`, `haar`, `hebben`, `over`, `heb`. Those say nothing about mood, crowd out the useful words (`lekker`, `discussie`) and give a skewed picture. Causes found in `domain/Insights.kt`:

1. Only a small **English** stop-word list exists; Dutch common words pass through.
2. **Thresholds are too low**: a word shows after 3 notes and a mood difference of 0.05. `naar +0,1` is chance, not a pattern.
3. Verb forms are separate words (`heb`, `hebben`).
4. UI: the value (`+0,6`) wraps onto two lines with wide fonts.

The app is used by people who write in other languages than the app's UI languages (English, Dutch), and people may write in more than one language or change the app language later. The fix has to work for them too.

## Goals

- Common words never appear in the word lists, in Dutch and English, and as far as possible in other languages.
- Mood words stay, for example `goed`, `leuk`, `good`, `nice`, `fun`, and their equivalents in other languages.
- Only real patterns are shown, not chance.
- The person can hide any word that still slips through, and undo that.
- Everything stays offline; nothing leaves the phone.

## Non-goals

- No stemming or lemmatisation. Verb forms are covered by listing the forms.
- No handling of negation (`niet goed geslapen`). Single words lose that nuance, accepted.
- No sentiment analysis or language models.
- Hidden words are not part of the backup ZIP/JSON (settings are not backed up today).

## Anti-goals

- Hiding mood words would make the feature worse than now.
- Different results just because the app language changed, while the notes are the same.

## Approaches considered

| Approach | Trade-off | Decision |
|---|---|---|
| A. Only the stop list of the app language | Mixed-language notes and other languages get no clean-up; results change after a language switch | Rejected |
| B. Always all curated lists (Dutch + English) | Language-independent for nl/en; other languages get nothing; a few words lose meaning in the other language (`door`, `die`, `men`, `even`, `over`) | Kept, as part of the combination |
| 1. Bundle stop lists for ~58 languages (stopwords-iso, MIT), pick the ones the notes are written in | Works without UI translation; list quality varies per language; lists contain some mood words | Chosen |
| 2. Skip words that appear in most notes + stricter thresholds | Language-independent; needs enough notes to be reliable | Chosen |
| 3. Hide a word by tapping it in Insights | Works for any language and personal common words; manual | Chosen |

**Chosen (by the maintainer): all three, 1 + 2 + 3, with B for the curated Dutch and English lists.**

## Design

### 1. Stop words

- **Curated lists** in `domain/StopWords.kt` (pure Kotlin, unit-tested):
  - **Dutch**: articles and demonstratives; personal and possessive pronouns; prepositions; conjunctions; all forms of `zijn`, `hebben`, `worden`, `zullen`, `kunnen`, `moeten`, `willen`, `mogen`, `blijken`, `lijken`, `blijven`; adverbs and filler words; question words; quantities; contractions and chat words; time words (`vandaag`, `gisteren`, `morgen`, `ochtend`, `middag`, `avond`, `nacht`, `week`, `dag`); vague verbs in all common forms (`gaan`, `doen`, `maken`, `komen`, `krijgen`, `zeggen`, `vinden`, `denken`, `weten`, `zien`); vague nouns (`ding`, `dingen`, `keer`, `tijd`, `stuk`, `manier`, `kant`, `beetje`). The full list agreed in the conversation on 25 Dec 2026, **except `goed` and `leuk`**.
  - **English**: the same kinds of words: pronouns, prepositions, conjunctions, all forms of be/have/do/will/would/can/could/shall/should/may/might/must, filler words, question words, quantities, contractions, time words (today, yesterday, tomorrow, morning, afternoon, evening, night, week, day), vague verbs in all common forms (go/went/gone, do/did/done, make/made, come/came, get/got, say/said, think/thought, know/knew, see/saw, find/found), vague nouns (thing, things, time, way, bit, lot, stuff). **Kept: good, nice, fun.**
  - Both curated lists always apply (approach B), whatever the app language.
- **Bundled lists for other languages**: stopwords-iso, MIT, one text file per language in `app/src/main/assets/stopwords/<iso>.txt`, about 160 KB in total. Its `nl` and `en` lists are not used; the curated ones replace them. Credit and licence go in `THIRD_PARTY_NOTICES.md`.
- **Mood words are never blocked**: an allow list in `StopWords.kt` that wins over every stop list. For example: en `good`, `bad`, `nice`, `fun`, `great`, `happy`, `sad`, `tired`; nl `goed`, `leuk`; de `gut`, `schlecht`; fr `bien`, `bon`, `mal`; es `bien`, `bueno`, `mal`; pl `dobrze`, `źle`; it `bene`, `male`; pt `bem`, `bom`, `mal`. The builder checks each bundled list for mood words and fills in the rest.
- **Which bundled lists apply**:
  - every language whose list covers at least 10% of the words in the person's notes (a simple, offline language detection);
  - plus the phone's own languages and the app language, if a bundled list exists for them.
  - Computed once per change of the notes, not on every recomposition.

### 2. Frequency and thresholds

- A word that appears in **40% or more** of the notes with a mood is skipped. It cannot tell days apart.
- A word needs at least **3 notes and 5%** of the notes with a mood, whichever is more.
- The mood difference must be at least **0.3** (was 0.05).
- The section only shows when there are at least **10** notes with a mood. Otherwise the existing hint text shows ("give more notes a mood …").
- The exact numbers are constants in `Insights.kt` and can be tuned after testing.

### 3. Hide a word

- In Insights, tapping a word opens a small dialog: **Hide "<word>"** / Cancel.
- Hidden words are stored in `SettingsStore` (`hiddenWords: Set<String>`, lower case) and skipped like stop words.
- Settings gets **Hidden words**: a list with a restore button per word, and an empty-state text.
- New UI strings go in `res/values/strings.xml` and `res/values-nl/strings.xml`.

### Fix: value wraps

- The delta (`+0,6`) never wraps: one line, no shrinking of the word column below its content.

### Data flow

`InsightsScreen` → `InsightsCalculator.compute(entries, today, stopWords = …)`. The stop-word set is built in the UI/app layer from: curated nl+en, plus the detected bundled lists (read from assets), plus the hidden words, minus the allow list. Passing the set in keeps `domain/` free of Android code and testable.

## Testing

Unit tests in `app/src/test`:
- Dutch and English stop words never appear in the word lists; `goed`, `leuk`, `good` do.
- The allow list wins over a bundled list that contains a mood word.
- The 40% frequency rule and the 0.3 / 5% / 10-notes thresholds.
- Language detection picks Spanish for Spanish notes and Dutch + English for mixed notes.
- Hidden words are skipped.

Then a device check on the S10 with the real notes. `assembleRelease` must still pass: assets must not be stripped, so check that the R8/resource shrinking keeps `assets/stopwords`.

## Left to the builder

- Exact final word lists (starting from the agreed Dutch list), the full allow list per bundled language, and the dialog and settings layout in the existing vintage style.
- Converted files are committed (Claude's call: simpler than converting at build time, and the source is no longer updated).
- Language detection counts word tokens (after the length filter) that appear in a language's list, divided by all word tokens in the notes.
