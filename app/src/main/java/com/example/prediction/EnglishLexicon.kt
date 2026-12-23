package com.example.prediction

/**
 * Bundled offline English dictionary, context bigrams, and typo auto-correction table.
 */
object EnglishLexicon {

    val coreWords: List<String> = listOf(
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "I",
        "it", "for", "not", "on", "with", "he", "as", "you", "do", "at",
        "this", "but", "his", "by", "from", "they", "we", "say", "her", "she",
        "or", "an", "will", "my", "one", "all", "would", "there", "their", "what",
        "so", "up", "out", "if", "about", "who", "get", "which", "go", "me",
        "when", "make", "can", "like", "time", "no", "just", "him", "know", "take",
        "people", "into", "year", "your", "good", "some", "could", "them", "see", "other",
        "than", "then", "now", "look", "only", "come", "its", "over", "think", "also",
        "back", "after", "use", "two", "how", "our", "work", "first", "well", "way",
        "even", "new", "want", "because", "any", "these", "give", "day", "most", "us",
        "hello", "hi", "hey", "thanks", "thank", "please", "sorry", "morning", "night", "today",
        "tomorrow", "meeting", "message", "awesome", "great", "amazing", "happy", "birthday",
        "welcome", "friend", "family", "home", "phone", "number", "email", "address", "location",
        "keyboard", "theme", "effect", "battery", "update", "ready", "coming", "going", "call",
        "later", "soon", "where", "here", "love", "care", "safe", "sure", "okay", "nice",
        "music", "video", "photo", "share", "send", "search", "open", "close", "save", "done",
        "weather", "coffee", "water", "lunch", "dinner", "weekend", "project", "android", "sinhala",
        "english", "mathra", "lanka", "colombo", "kandy", "galle",
    )

    val nextWordBigrams: Map<String, List<String>> = mapOf(
        "i" to listOf("am", "will", "have", "think", "love"),
        "good" to listOf("morning", "night", "afternoon", "job", "luck"),
        "thank" to listOf("you", "god"),
        "thanks" to listOf("for", "so", "a"),
        "how" to listOf("are", "is", "was", "about"),
        "are" to listOf("you", "we", "they"),
        "see" to listOf("you", "ya", "later"),
        "on" to listOf("my", "the", "time"),
        "my" to listOf("way", "friend", "phone", "home"),
        "happy" to listOf("birthday", "new", "to"),
        "let" to listOf("me", "us", "know"),
        "have" to listOf("a", "you", "to"),
        "want" to listOf("to", "some", "you"),
        "going" to listOf("to", "home", "out"),
        "call" to listOf("me", "you", "later"),
        "please" to listOf("send", "let", "check"),
    )

    val autoCorrectMap: Map<String, String> = mapOf(
        "teh" to "the",
        "adn" to "and",
        "taht" to "that",
        "hte" to "the",
        "thnaks" to "thanks",
        "thx" to "thanks",
        "recieve" to "receive",
        "beleive" to "believe",
        "definately" to "definitely",
        "seperate" to "separate",
        "occured" to "occurred",
        "untill" to "until",
        "wich" to "which",
        "becuase" to "because",
        "bcoz" to "because",
        "writting" to "writing",
        "dont" to "don't",
        "cant" to "can't",
        "wont" to "won't",
        "didnt" to "didn't",
        "im" to "I'm",
        "ive" to "I've",
        "youre" to "you're",
        "thats" to "that's",
        "whats" to "what's",
        "doesnt" to "doesn't",
        "isnt" to "isn't",
        "wasnt" to "wasn't",
        "msg" to "message",
        "pls" to "please",
        "plz" to "please",
        "tommorow" to "tomorrow",
        "beutiful" to "beautiful",
    )

    val defaultShortcuts: List<Pair<String, String>> = listOf(
        "omw" to "On my way!",
        "brb" to "Be right back",
        "ty" to "Thank you!",
        "gm" to "Good morning!",
        "gn" to "Good night!",
        "ay" to "ආයුබෝවන්!",
        "bs" to "බුදු සරණයි!",
    )
}
