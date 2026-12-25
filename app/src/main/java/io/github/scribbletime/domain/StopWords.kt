package io.github.scribbletime.domain

/**
 * Words that say nothing about mood, skipped in Insights → "words on better / tougher days".
 *
 * The curated Dutch and English lists always apply, whatever the app language, because notes
 * can be written in another language than the app's. Lists for other languages are bundled in
 * assets/stopwords (stopwords-iso, MIT) and added through [blocked]'s `extra`.
 * [moodWords] are never blocked, so a bundled list cannot hide words like "good" or "gut".
 * See docs/superpowers/specs/2026-12-25-insight-words-design.md.
 */
object StopWords {

    val dutch: Set<String> = setOf(
        // Articles and demonstratives
        "de", "het", "een", "'t", "die", "dat", "deze", "dit", "zo'n", "zulke", "zulk",
        // Personal and possessive pronouns
        "ik", "me", "mij", "mijn", "m'n", "je", "jij", "jou", "jouw", "jullie", "u", "uw", "hij", "hem",
        "zijn", "z'n", "zij", "ze", "haar", "d'r", "wij", "we", "ons", "onze", "hun", "hen", "men",
        "zich", "zichzelf", "mezelf", "jezelf", "elkaar",
        // Prepositions
        "aan", "achter", "bij", "binnen", "boven", "buiten", "door", "in", "langs", "met", "na", "naar",
        "naast", "om", "onder", "op", "over", "per", "rond", "sinds", "te", "tegen", "tijdens", "tot",
        "tussen", "uit", "van", "vanaf", "vanuit", "via", "voor", "voorbij", "zonder",
        // Conjunctions
        "en", "of", "maar", "want", "dus", "omdat", "doordat", "als", "toen", "terwijl", "nadat",
        "voordat", "zodat", "hoewel", "ofschoon", "tenzij", "mits", "noch",
        // Auxiliary and linking verbs, all forms
        "ben", "bent", "is", "was", "waren", "geweest", "wezen",
        "heb", "hebt", "heeft", "hebben", "had", "hadden", "gehad",
        "word", "wordt", "worden", "werd", "werden", "geworden",
        "zal", "zult", "zullen", "zou", "zouden",
        "kan", "kun", "kunt", "kunnen", "kon", "konden", "gekund",
        "moet", "moeten", "moest", "moesten", "gemoeten",
        "wil", "wilt", "willen", "wilde", "wilden", "wou", "gewild",
        "mag", "mogen", "mocht", "mochten",
        "blijkt", "blijken", "bleek", "lijkt", "lijken", "leek", "blijf", "blijft", "blijven", "bleef",
        // Adverbs and filler words
        "er", "daar", "hier", "waar", "nu", "dan", "al", "nog", "ook", "wel", "niet", "geen", "nooit",
        "altijd", "soms", "vaak", "even", "eens", "heel", "erg", "zeer", "best", "echt", "gewoon",
        "nogal", "vrij", "beetje", "wat", "weer", "toch", "juist", "net", "pas", "zelfs", "alleen",
        "vooral", "ongeveer", "misschien", "eigenlijk", "natuurlijk", "inderdaad", "trouwens", "verder",
        "daarna", "eerst", "later", "straks", "zometeen", "meteen", "gelijk", "ineens", "opeens",
        "steeds", "zeker",
        // Question words
        "wie", "wanneer", "waarom", "hoe", "welk", "welke", "waarmee", "waarover", "waardoor",
        // Quantities and indefinite words
        "alle", "alles", "allemaal", "iedereen", "ieder", "elk", "elke", "iets", "niets", "niks",
        "iemand", "niemand", "sommige", "veel", "weinig", "meer", "minder", "meest", "meeste",
        "genoeg", "ander", "andere", "anders", "zelfde", "beide", "allebei",
        // Contractions and chat words
        "'n", "'s", "effe", "ff", "ofzo", "enzo", "nou", "hè", "oké", "ok", "ja", "nee", "haha",
        // Time words
        "vandaag", "gisteren", "morgen", "ochtend", "middag", "avond", "nacht", "week", "dag",
        // Vague verbs, common forms
        "ga", "gaat", "gaan", "ging", "gingen", "gegaan",
        "doe", "doet", "doen", "deed", "deden", "gedaan",
        "maak", "maakt", "maken", "maakte", "maakten", "gemaakt",
        "kom", "komt", "komen", "kwam", "kwamen", "gekomen",
        "krijg", "krijgt", "krijgen", "kreeg", "kregen", "gekregen",
        "zeg", "zegt", "zeggen", "zei", "zeiden", "gezegd",
        "vind", "vindt", "vinden", "vond", "vonden", "gevonden",
        "denk", "denkt", "denken", "dacht", "dachten", "gedacht",
        "weet", "weten", "wist", "wisten", "geweten",
        "zie", "ziet", "zien", "zag", "zagen", "gezien",
        // Vague nouns
        "ding", "dingen", "keer", "tijd", "stuk", "manier", "kant",
    )

    val english: Set<String> = setOf(
        // Articles and demonstratives
        "a", "an", "the", "this", "that", "these", "those", "such",
        // Pronouns
        "i", "me", "my", "mine", "myself", "you", "your", "yours", "yourself", "he", "him", "his",
        "himself", "she", "her", "hers", "herself", "it", "its", "itself", "we", "us", "our", "ours",
        "ourselves", "they", "them", "their", "theirs", "themselves", "one", "each", "other",
        // Prepositions
        "about", "above", "across", "after", "against", "along", "among", "around", "at", "before",
        "behind", "below", "beside", "between", "beyond", "by", "down", "during", "for", "from", "in",
        "inside", "into", "near", "of", "off", "on", "onto", "out", "outside", "over", "past", "since",
        "through", "to", "toward", "towards", "under", "until", "up", "upon", "with", "within", "without",
        // Conjunctions
        "and", "or", "but", "nor", "so", "yet", "because", "although", "though", "while", "whereas",
        "if", "unless", "whether", "than", "as", "once",
        // Auxiliary verbs, all forms
        "be", "am", "is", "are", "was", "were", "been", "being",
        "have", "has", "had", "having", "do", "does", "did", "done", "doing",
        "will", "would", "shall", "should", "can", "could", "may", "might", "must",
        // Contractions
        "i'm", "i've", "i'd", "i'll", "you're", "you've", "you'd", "you'll", "he's", "he'd", "he'll",
        "she's", "she'd", "she'll", "it's", "it'd", "it'll", "we're", "we've", "we'd", "we'll",
        "they're", "they've", "they'd", "they'll", "that's", "there's", "here's", "what's", "let's",
        "isn't", "aren't", "wasn't", "weren't", "haven't", "hasn't", "hadn't", "don't", "doesn't",
        "didn't", "won't", "wouldn't", "can't", "couldn't", "shouldn't", "mustn't",
        // Adverbs and filler words
        "not", "no", "never", "always", "sometimes", "often", "just", "very", "really", "too", "also",
        "quite", "rather", "pretty", "still", "already", "again", "even", "only", "now", "then",
        "here", "there", "where", "maybe", "perhaps", "actually", "basically", "probably", "anyway",
        "though", "almost", "soon", "later", "first", "finally", "suddenly", "right", "well", "kind",
        "sort", "okay", "ok", "yes", "yeah", "haha", "lol",
        // Question words
        "what", "who", "whom", "whose", "which", "when", "why", "how",
        // Quantities and indefinite words
        "all", "any", "both", "few", "many", "much", "more", "most", "less", "least", "some", "several",
        "enough", "every", "everyone", "everything", "someone", "something", "anyone", "anything",
        "nobody", "nothing", "none", "another", "same", "own", "lot", "lots",
        // Time words
        "today", "yesterday", "tomorrow", "morning", "afternoon", "evening", "night", "tonight", "week",
        "day", "days",
        // Vague verbs, common forms
        "go", "goes", "going", "went", "gone",
        "make", "makes", "making", "made",
        "come", "comes", "coming", "came",
        "get", "gets", "getting", "got", "gotten",
        "say", "says", "saying", "said",
        "think", "thinks", "thinking", "thought",
        "know", "knows", "knowing", "knew", "known",
        "see", "sees", "seeing", "saw", "seen",
        "find", "finds", "finding", "found",
        // Vague nouns
        "thing", "things", "time", "times", "way", "ways", "bit", "stuff",
    )

    /** Never blocked, even when a stop list contains them: these words are about mood. */
    val moodWords: Set<String> = setOf(
        // English
        "good", "bad", "nice", "fun", "great", "happy", "sad", "tired",
        // Dutch
        "goed", "leuk",
        // German, French, Spanish, Polish, Italian, Portuguese
        "gut", "schlecht", "bien", "bon", "mal", "bueno", "dobrze", "źle", "bene", "male", "bem", "bom",
        // Found in the bundled lists (checked 25 Dec 2026): es, it, pt, sv/da/no, fi, tr, ru, cs, hu,
        // ro, id/ms, ca, sl, bg. Galician "ben" is left out: it is a Dutch stop word ("ik ben").
        "buena", "buono", "boa", "bra", "god", "godt", "hyvä", "iyi", "хорошо", "хороший", "dobrý",
        "jó", "bine", "baik", "bé", "dobro", "добре",
    )

    /**
     * The words to skip: curated Dutch and English plus [extra] (bundled lists of detected
     * languages), minus [moodWords], plus [hidden] (the person's own choice wins over everything).
     */
    fun blocked(extra: Set<String> = emptySet(), hidden: Set<String> = emptySet()): Set<String> =
        (dutch + english + extra) - moodWords + hidden

    /**
     * Languages the notes are written in: every language in [lists] whose words make up at least
     * [minShare] of the word tokens (3+ letters) in [texts], plus the codes in [always] that
     * [lists] contains (the phone's languages and the app language).
     * Words in the curated Dutch and English lists do not count as a hit: short shared words
     * ("was", "man", "die") would otherwise make Dutch or English notes look German, Afrikaans, ….
     */
    fun detect(
        texts: List<String>,
        lists: Map<String, Set<String>>,
        always: Set<String>,
        minShare: Double = 0.10,
    ): Set<String> {
        val tokens = texts.flatMap(InsightsCalculator::tokens).filter { it.length >= 3 }
        val candidates = tokens.filter { it !in dutch && it !in english }
        val detected = if (tokens.isEmpty()) emptySet() else lists.filter { (_, words) ->
            candidates.count { it in words }.toDouble() / tokens.size >= minShare
        }.keys
        return detected + always.filter { it in lists }
    }
}
