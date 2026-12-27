package com.example.data.languages

import com.example.data.DateUtils
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

enum class SupportedLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val bcp47Tag: String,
    val flagEmoji: String
) {
    SPANISH("es", "Spanish", "Español", "es-ES", "🇪🇸"),
    FRENCH("fr", "French", "Français", "fr-FR", "🇫🇷"),
    GERMAN("de", "German", "Deutsch", "de-DE", "🇩🇪"),
    ITALIAN("it", "Italian", "Italiano", "it-IT", "🇮🇹"),
    PORTUGUESE("pt", "Portuguese", "Português", "pt-BR", "🇧🇷"),
    JAPANESE("ja", "Japanese", "日本語", "ja-JP", "🇯🇵"),
    KOREAN("ko", "Korean", "한국어", "ko-KR", "🇰🇷"),
    MANDARIN("zh", "Mandarin", "中文", "zh-CN", "🇨🇳");

    fun toLocale(): Locale = Locale.forLanguageTag(bcp47Tag)

    companion object {
        fun fromCode(code: String): SupportedLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) || it.name.equals(code, ignoreCase = true) } ?: SPANISH
    }
}

enum class ProficiencyLevel(val label: String) {
    BEGINNER("Beginner (A1)"),
    ELEMENTARY("Elementary (A2)"),
    INTERMEDIATE("Intermediate (B1)"),
    ADVANCED("Advanced (B2+)")
}

enum class LearningObjective(val label: String) {
    TRAVEL("Travel & Culture"),
    CONVERSATION("Everyday Conversation"),
    WORK("Work & Career"),
    READING("Reading & Media"),
    BRAIN("Daily Mindful Practice")
}

data class LanguageEnrollment(
    val languageCode: String,
    val proficiency: ProficiencyLevel = ProficiencyLevel.BEGINNER,
    val objective: LearningObjective = LearningObjective.CONVERSATION,
    val dailyGoalMinutes: Int = 10
)

data class VocabItem(
    val id: String,
    val languageCode: String,
    val word: String,
    val phonetic: String,
    val translation: String,
    val partOfSpeech: String,
    val exampleSentence: String,
    val exampleTranslation: String,
    val grammarNote: String,
    val relatedWords: List<String>,
    val category: String
)

data class EverydayPhrase(
    val phrase: String,
    val phonetic: String,
    val translation: String,
    val context: String
)

data class ConversationStep(
    val speakerPrompt: String,
    val speakerPhonetic: String,
    val speakerTranslation: String,
    val options: List<ConversationOption>
)

data class ConversationOption(
    val text: String,
    val translation: String,
    val isNatural: Boolean,
    val feedback: String
)

data class ConversationScenario(
    val id: String,
    val title: String,
    val subtitle: String,
    val languageCode: String,
    val steps: List<ConversationStep>
)

data class VocabReviewProgress(
    val vocabId: String,
    val languageCode: String,
    val easeFactor: Double = 2.5,
    val intervalDays: Int = 1,
    val repetitions: Int = 0,
    val nextReviewDateKey: String = DateUtils.todayKey(),
    val correctCount: Int = 0,
    val totalReviews: Int = 0,
    val lastReviewedDateKey: String = ""
) {
    val isMastered: Boolean get() = repetitions >= 3 && intervalDays >= 6
}

data class LanguageLessonLog(
    val dateKey: String,
    val languageCode: String,
    val minutesSpent: Int,
    val quizCorrect: Int,
    val quizTotal: Int,
    val wordsPracticed: Int
)

data class DailyLanguagesState(
    val explanationLanguage: String = "English",
    val enrollments: List<LanguageEnrollment> = listOf(LanguageEnrollment(SupportedLanguage.SPANISH.code)),
    val activeLanguageCode: String = SupportedLanguage.SPANISH.code,
    val vocabProgress: List<VocabReviewProgress> = emptyList(),
    val lessonLogs: List<LanguageLessonLog> = emptyList(),
    val customWords: List<VocabItem> = emptyList()
) {
    fun currentStreakDays(todayKey: String = DateUtils.todayKey()): Int {
        val activeDates = lessonLogs.map { it.dateKey }.toSet()
        if (activeDates.isEmpty()) return 0
        var cursor = if (todayKey in activeDates) todayKey else DateUtils.shiftDateKey(todayKey, -1)
        var streak = 0
        while (cursor in activeDates) {
            streak++
            cursor = DateUtils.shiftDateKey(cursor, -1)
        }
        return streak
    }

    fun wordsMasteredCount(langCode: String? = null): Int =
        vocabProgress.count { (langCode == null || it.languageCode == langCode) && it.isMastered }

    fun wordsLearnedCount(langCode: String? = null): Int =
        vocabProgress.count { (langCode == null || it.languageCode == langCode) && it.totalReviews > 0 }

    fun overallAccuracyPercent(langCode: String? = null): Int? {
        val relevant = lessonLogs.filter { langCode == null || it.languageCode == langCode }
        val total = relevant.sumOf { it.quizTotal }
        if (total <= 0) return null
        val correct = relevant.sumOf { it.quizCorrect }
        return ((correct.toDouble() / total.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
    }

    fun dueForReview(langCode: String, todayKey: String = DateUtils.todayKey()): List<VocabItem> {
        val allVocab = LanguageCatalog.vocabFor(langCode) + customWords.filter { it.languageCode == langCode }
        val byId = vocabProgress.associateBy { it.vocabId }
        return allVocab.filter { item ->
            val prog = byId[item.id]
            prog != null && prog.nextReviewDateKey <= todayKey
        }
    }
}

object SpacedRepetitionSm2 {
    /**
     * Standard SM-2 algorithm:
     * quality: 1 = Again (forgot), 3 = Hard, 4 = Good, 5 = Easy
     */
    fun applyReview(existing: VocabReviewProgress?, vocab: VocabItem, quality: Int, todayKey: String): VocabReviewProgress {
        val q = quality.coerceIn(0, 5)
        val prevEf = existing?.easeFactor ?: 2.5
        val prevReps = existing?.repetitions ?: 0
        val prevInterval = existing?.intervalDays ?: 0

        val nextReps: Int
        val nextInterval: Int
        if (q < 3) {
            nextReps = 0
            nextInterval = 1
        } else {
            nextReps = prevReps + 1
            nextInterval = when (nextReps) {
                1 -> 1
                2 -> 6
                else -> (prevInterval * prevEf).roundToInt().coerceAtLeast(1)
            }
        }
        val nextEf = (prevEf + (0.1 - (5 - q) * (0.08 + (5 - q) * 0.02))).coerceAtLeast(1.3)
        val nextReview = DateUtils.shiftDateKey(todayKey, nextInterval)
        return VocabReviewProgress(
            vocabId = vocab.id,
            languageCode = vocab.languageCode,
            easeFactor = nextEf,
            intervalDays = nextInterval,
            repetitions = nextReps,
            nextReviewDateKey = nextReview,
            correctCount = (existing?.correctCount ?: 0) + if (q >= 3) 1 else 0,
            totalReviews = (existing?.totalReviews ?: 0) + 1,
            lastReviewedDateKey = todayKey
        )
    }
}

object LanguageCatalog {
    private val allVocab: List<VocabItem> = listOf(
        // SPANISH
        VocabItem("es_1", "es", "Amanecer", "ah-mah-neh-SEHR", "Sunrise / Dawn", "Noun", "El amanecer sobre el mar es tranquilo.", "The sunrise over the sea is peaceful.", "Masculine noun ('el amanecer'); also used as a verb meaning 'to dawn'.", listOf("Atardecer (sunset)", "Mañana (morning)", "Luz (light)"), "Daily Life"),
        VocabItem("es_2", "es", "Café con leche", "kah-FEH kohn LEH-cheh", "Coffee with milk", "Phrase", "Quisiera un café con leche, por favor.", "I would like a coffee with milk, please.", "'Quisiera' is the polite conditional form of 'querer', ideal for ordering.", listOf("Té (tea)", "Agua (water)", "Azúcar (sugar)"), "Dining"),
        VocabItem("es_3", "es", "Agradecido", "ah-grah-deh-SEE-doh", "Grateful", "Adjective", "Hoy me siento muy agradecido.", "Today I feel very grateful.", "Matches gender: 'agradecido' (masc.) / 'agradecida' (fem.).", listOf("Gracias (thank you)", "Feliz (happy)", "Calma (calm)"), "Wellbeing"),
        VocabItem("es_4", "es", "Izquierda", "ees-KYEHR-dah", "Left", "Noun / Direction", "Gira a la izquierda en la esquina.", "Turn left at the corner.", "Pair with 'a la' for directions: 'a la izquierda' / 'a la derecha'.", listOf("Derecha (right)", "Recto (straight)", "Esquina (corner)"), "Travel"),
        VocabItem("es_5", "es", "Reunión", "reh-oo-NYOHN", "Meeting", "Noun", "Tengo una reunión a las diez.", "I have a meeting at ten.", "Feminine noun ('la reunión'); plural drops the accent: 'reuniones'.", listOf("Trabajo (work)", "Proyecto (project)", "Horario (schedule)"), "Work"),
        VocabItem("es_6", "es", "Pasear", "pah-seh-AHR", "To stroll / walk", "Verb", "Me gusta pasear por el parque.", "I like to stroll through the park.", "Regular -ar verb: yo paseo, tú paseas, nosotros paseamos.", listOf("Caminar (to walk)", "Parque (park)", "Aire (air)"), "Daily Life"),
        // FRENCH
        VocabItem("fr_1", "fr", "Sérénité", "seh-reh-nee-TEH", "Serenity", "Noun", "Je cherche un moment de sérénité.", "I am looking for a moment of serenity.", "Words ending in -té are almost always feminine in French ('la sérénité').", listOf("Calme (calm)", "Paix (peace)", "Repos (rest)"), "Wellbeing"),
        VocabItem("fr_2", "fr", "L'addition", "lah-dee-SYOHN", "The bill / check", "Noun", "L'addition, s'il vous plaît.", "The bill, please.", "Always pair requests in cafés with 's'il vous plaît' for natural politeness.", listOf("Serveur (waiter)", "Menu (menu)", "Merci (thank you)"), "Dining"),
        VocabItem("fr_3", "fr", "Flâner", "flah-NEH", "To wander leisurely", "Verb", "J'aime flâner dans les ruelles.", "I love to wander through the small streets.", "Regular -er verb expressing unhurried, observant walking.", listOf("Promenade (walk)", "Ville (city)", "Découvrir (discover)"), "Travel"),
        VocabItem("fr_4", "fr", "Boulangerie", "boo-lahn-zhuh-REE", "Bakery", "Noun", "La boulangerie ouvre à sept heures.", "The bakery opens at seven o'clock.", "Feminine noun; use 'à la boulangerie' for 'at the bakery'.", listOf("Pain (bread)", "Croissant", "Matin (morning)"), "Daily Life"),
        VocabItem("fr_5", "fr", "Rendez-vous", "rahn-deh-VOO", "Appointment / Meetup", "Noun", "J'ai un rendez-vous cet après-midi.", "I have an appointment this afternoon.", "Used for both professional meetings and friendly catch-ups.", listOf("Bureau (office)", "Équipe (team)", "Heure (hour)"), "Work"),
        // GERMAN
        VocabItem("de_1", "de", "Gemütlich", "guh-MOOT-likh", "Cozy / Pleasant", "Adjective", "Das Café hier ist sehr gemütlich.", "The café here is very cozy.", "Describes warmth, comfort, and unhurried atmosphere.", listOf("Warm (warm)", "Ruhig (quiet)", "Zuhause (home)"), "Daily Life"),
        VocabItem("de_2", "de", "Entschuldigung", "ent-SHOOL-dee-goong", "Excuse me / Sorry", "Noun / Expression", "Entschuldigung, wo ist der Bahnhof?", "Excuse me, where is the train station?", "Polite way to get someone's attention before asking directions.", listOf("Bahnhof (station)", "Bitte (please)", "Danke (thanks)"), "Travel"),
        VocabItem("de_3", "de", "Spaziergang", "shpah-TSEER-gahng", "A leisurely walk", "Noun", "Wir machen einen Spaziergang am Abend.", "We are taking an evening walk.", "Masculine noun ('der Spaziergang'); pairs with 'machen'.", listOf("Park (park)", "Abend (evening)", "Natur (nature)"), "Wellbeing"),
        VocabItem("de_4", "de", "Besprechung", "beh-SHPREH-khoong", "Meeting / Discussion", "Noun", "Die Besprechung beginnt um neun Uhr.", "The meeting starts at nine o'clock.", "Nouns ending in -ung are always feminine ('die Besprechung').", listOf("Arbeit (work)", "Projekt (project)", "Termin (appointment)"), "Work"),
        // ITALIAN
        VocabItem("it_1", "it", "Passeggiata", "pahs-sehd-JAH-tah", "Evening stroll", "Noun", "Facciamo una passeggiata dopo cena.", "Let's take a stroll after dinner.", "Feminine noun; a cherished daily Italian ritual of walking and chatting.", listOf("Cena (dinner)", "Piazza (square)", "Amici (friends)"), "Daily Life"),
        VocabItem("it_2", "it", "Un caffè", "oon kahf-FEH", "An espresso", "Noun", "Vorrei un caffè, per favore.", "I would like an espresso, please.", "'Vorrei' is the polite conditional of 'volere' (to want).", listOf("Cornetto (pastry)", "Acqua (water)", "Grazie (thank you)"), "Dining"),
        VocabItem("it_3", "it", "Meraviglioso", "meh-rah-veel-YOH-zoh", "Wonderful / Marvelous", "Adjective", "Che giornata meravigliosa!", "What a wonderful day!", "Changes to 'meravigliosa' for feminine nouns like 'giornata'.", listOf("Bello (beautiful)", "Felice (happy)", "Sole (sun)"), "Wellbeing"),
        VocabItem("it_4", "it", "Quanto costa?", "KWAHN-toh KOH-stah", "How much does it cost?", "Phrase", "Scusi, quanto costa questo libro?", "Excuse me, how much is this book?", "Use 'quanto costano?' for plural items.", listOf("Libro (book)", "Negozio (shop)", "Prezzo (price)"), "Shopping"),
        // PORTUGUESE
        VocabItem("pt_1", "pt", "Saudade", "sow-DAH-jee", "Fond longing / Nostalgia", "Noun", "Tenho saudade daquela viagem.", "I feel fond nostalgia for that trip.", "Expresses bittersweet affection for a cherished person, place, or time.", listOf("Viagem (trip)", "Memória (memory)", "Carinho (affection)"), "Wellbeing"),
        VocabItem("pt_2", "pt", "Por favor", "pohr fah-VOHR", "Please", "Expression", "Um suco de laranja, por favor.", "An orange juice, please.", "Works at either the beginning or end of any request.", listOf("Obrigado (thank you)", "Água (water)", "Café (coffee)"), "Dining"),
        VocabItem("pt_3", "pt", "Caminhar", "kah-mee-NYAHR", "To walk", "Verb", "Gosto de caminhar pela manhã.", "I like to walk in the morning.", "Regular -ar verb: eu caminho, você caminha.", listOf("Manhã (morning)", "Praia (beach)", "Saúde (health)"), "Daily Life"),
        VocabItem("pt_4", "pt", "Onde fica?", "OHN-jee FEE-kah", "Where is (located)?", "Phrase", "Com licença, onde fica o museu?", "Excuse me, where is the museum?", "'Ficar' is used for fixed locations of buildings and places.", listOf("Museu (museum)", "Rua (street)", "Perto (near)"), "Travel"),
        // JAPANESE
        VocabItem("ja_1", "ja", "木漏れ日", "ko-mo-re-bi", "Sunlight through leaves", "Noun", "森の木漏れ日がきれいです。", "The sunlight through the forest leaves is beautiful.", "A poetic compound noun combining tree (木), leak (漏れ), and sun (日).", listOf("森 (mori - forest)", "光 (hikari - light)", "静か (shizuka - quiet)"), "Wellbeing"),
        VocabItem("ja_2", "ja", "お願いします", "o-ne-ga-i-shi-ma-su", "Please (polite request)", "Expression", "コーヒーを一つお願いします。", "One coffee, please.", "Essential polite expression for ordering food or asking for help.", listOf("ありがとう (thank you)", "すみません (excuse me)", "水 (mizu - water)"), "Dining"),
        VocabItem("ja_3", "ja", "駅", "e-ki", "Train station", "Noun", "駅はどこですか。", "Where is the train station?", "Place 'wa doko desu ka' after any place noun to ask where it is.", listOf("電車 (densha - train)", "切符 (kippu - ticket)", "右 (migi - right)"), "Travel"),
        VocabItem("ja_4", "ja", "おはようございます", "o-ha-you go-za-i-ma-su", "Good morning (polite)", "Greeting", "おはようございます。いい天気ですね。", "Good morning. It's lovely weather, isn't it?", "Drop 'gozaimasu' with close friends or family ('ohayou').", listOf("こんにちは (hello)", "こんばんは (good evening)", "天気 (weather)"), "Daily Life"),
        // KOREAN
        VocabItem("ko_1", "ko", "소확행", "so-hwak-haeng", "Small certain happiness", "Noun", "따뜻한 차 한 잔이 나의 소확행이에요.", "A warm cup of tea is my small certain happiness.", "Popular Korean expression celebrating everyday mindful joys.", listOf("행복 (haengbok - happiness)", "차 (cha - tea)", "오늘 (oneul - today)"), "Wellbeing"),
        VocabItem("ko_2", "ko", "주세요", "ju-se-yo", "Please give me", "Verb ending", "아이스 아메리카노 한 잔 주세요.", "One iced Americano, please.", "Attach directly after the item and counter when ordering or shopping.", listOf("감사합니다 (thank you)", "커피 (coffee)", "물 (mul - water)"), "Dining"),
        VocabItem("ko_3", "ko", "어디예요?", "eo-di-ye-yo", "Where is it?", "Phrase", "지하철역이 어디예요?", "Where is the subway station?", "Polite everyday question form using '어디' (where).", listOf("지하철 (subway)", "왼쪽 (left)", "오른쪽 (right)"), "Travel"),
        VocabItem("ko_4", "ko", "반갑습니다", "ban-gap-seum-ni-da", "Nice to meet you", "Greeting", "처음 뵙겠습니다. 반갑습니다.", "Pleased to meet you for the first time.", "Formal polite greeting ideal for introductions and work.", listOf("안녕하세요 (hello)", "이름 (name)", "친구 (friend)"), "Social"),
        // MANDARIN
        VocabItem("zh_1", "zh", "慢慢来", "màn màn lái", "Take your time", "Expression", "没关系，慢慢来。", "It's okay, take your time.", "Reduplicating '慢' (slow) softens the tone into warm encouragement.", listOf("休息 (xiūxi - rest)", "平静 (píngjìng - calm)", "加油 (jiāyóu - keep going)"), "Wellbeing"),
        VocabItem("zh_2", "zh", "请问", "qǐng wèn", "Excuse me / May I ask", "Expression", "请问，地铁站在哪里？", "Excuse me, where is the subway station?", "Polite opener before any question, especially directions.", listOf("谢谢 (xièxie - thanks)", "哪里 (nǎlǐ - where)", "地铁 (dìtiě - subway)"), "Travel"),
        VocabItem("zh_3", "zh", "一杯咖啡", "yī bēi kā-fēi", "A cup of coffee", "Phrase", "我想要一杯热咖啡。", "I would like a cup of hot coffee.", "'杯' (bēi) is the measure word for cups and glasses.", listOf("茶 (chá - tea)", "水 (shuǐ - water)", "热 (rè - hot)"), "Dining"),
        VocabItem("zh_4", "zh", "很高兴认识你", "hěn gāo-xìng rèn-shi nǐ", "Nice to meet you", "Greeting", "你好！很高兴认识你。", "Hello! Nice to meet you.", "Standard friendly greeting when meeting someone new.", listOf("你好 (nǐ hǎo - hello)", "朋友 (péngyou - friend)", "工作 (gōngzuò - work)"), "Social")
    )

    fun vocabFor(langCode: String): List<VocabItem> =
        allVocab.filter { it.languageCode.equals(langCode, ignoreCase = true) }

    fun wordOfTheDay(langCode: String, dateKey: String): VocabItem {
        val list = vocabFor(langCode).ifEmpty { allVocab }
        val idx = kotlin.math.abs((langCode + dateKey).hashCode()) % list.size
        return list[idx]
    }

    fun everydayPhrasesFor(langCode: String): List<EverydayPhrase> = when (langCode.lowercase()) {
        "es" -> listOf(
            EverydayPhrase("¿Cómo estás hoy?", "KOH-moh ehs-TAHS oy", "How are you today?", "Greeting"),
            EverydayPhrase("¿Cuánto cuesta esto?", "KWAHN-toh KWEHS-tah EHS-toh", "How much is this?", "Shopping"),
            EverydayPhrase("La cuenta, por favor.", "lah KWEHN-tah pohr fah-VOHR", "The check, please.", "Dining"),
            EverydayPhrase("¿Dónde está la estación?", "DOHN-deh ehs-TAH lah ehs-tah-SYOHN", "Where is the station?", "Travel")
        )
        "fr" -> listOf(
            EverydayPhrase("Bonjour, comment allez-vous ?", "bohn-ZHOOR koh-mahn tah-leh VOO", "Hello, how are you?", "Greeting"),
            EverydayPhrase("Je voudrais un café, s'il vous plaît.", "zhuh voo-DREH uhn kah-FEH seel voo PLEH", "I would like a coffee, please.", "Dining"),
            EverydayPhrase("Où est le métro ?", "oo eh luh meh-TROH", "Where is the metro?", "Travel"),
            EverydayPhrase("C'est combien ?", "seh kohm-BYEHN", "How much is it?", "Shopping")
        )
        "de" -> listOf(
            EverydayPhrase("Guten Morgen! Wie geht es dir?", "GOO-ten MOR-gen vee gayt es deer", "Good morning! How are you?", "Greeting"),
            EverydayPhrase("Ich hätte gern einen Kaffee.", "ikh HEH-teh gehrn EYE-nen KAH-feh", "I would like a coffee.", "Dining"),
            EverydayPhrase("Die Rechnung, bitte.", "dee REKH-noong BIT-teh", "The bill, please.", "Dining"),
            EverydayPhrase("Wo ist die U-Bahn?", "voh ist dee OO-bahn", "Where is the subway?", "Travel")
        )
        "it" -> listOf(
            EverydayPhrase("Buongiorno, come stai?", "bwohn-JOR-noh KOH-meh STAH-ee", "Good morning, how are you?", "Greeting"),
            EverydayPhrase("Il conto, per favore.", "eel KOHN-toh pehr fah-VOH-reh", "The check, please.", "Dining"),
            EverydayPhrase("Dov'è la stazione?", "doh-VEH lah stah-TSYOH-neh", "Where is the station?", "Travel")
        )
        "pt" -> listOf(
            EverydayPhrase("Bom dia! Tudo bem?", "bohm JEE-ah TOO-doo behm", "Good morning! All good?", "Greeting"),
            EverydayPhrase("A conta, por favor.", "ah KOHN-tah pohr fah-VOHR", "The check, please.", "Dining"),
            EverydayPhrase("Quanto custa isso?", "KWAHN-too KOOS-tah EE-soo", "How much is this?", "Shopping")
        )
        "ja" -> listOf(
            EverydayPhrase("すみません、メニューをお願いします。", "sumimasen, menyuu o onegaishimasu", "Excuse me, a menu please.", "Dining"),
            EverydayPhrase("いくらですか？", "ikura desu ka", "How much is it?", "Shopping"),
            EverydayPhrase("ありがとうございます。", "arigatou gozaimasu", "Thank you very much.", "Polite")
        )
        "ko" -> listOf(
            EverydayPhrase("안녕하세요, 잘 지냈어요?", "annyeonghaseyo, jal jinaesseoyo", "Hello, have you been well?", "Greeting"),
            EverydayPhrase("얼마예요?", "eolmayeyo", "How much is it?", "Shopping"),
            EverydayPhrase("계산해 주세요.", "gyesanhae juseyo", "Check, please.", "Dining")
        )
        else -> listOf(
            EverydayPhrase("你好，今天怎么样？", "nǐ hǎo, jīntiān zěnmeyàng", "Hello, how is today going?", "Greeting"),
            EverydayPhrase("这个多少钱？", "zhège duōshǎo qián", "How much is this?", "Shopping"),
            EverydayPhrase("买单，谢谢。", "mǎidān, xièxie", "The bill, thank you.", "Dining")
        )
    }

    fun scenariosFor(langCode: String): List<ConversationScenario> {
        val lang = SupportedLanguage.fromCode(langCode)
        return when (lang) {
            SupportedLanguage.SPANISH -> listOf(
                ConversationScenario(
                    id = "es_coffee", title = "Ordering Coffee", subtitle = "Morning stop at a neighbourhood café", languageCode = "es",
                    steps = listOf(
                        ConversationStep(
                            "¡Buenos días! ¿Qué desea tomar?", "BWEH-nohs DEE-ahs! keh deh-SEH-ah toh-MAHR?", "Good morning! What would you like to drink?",
                            listOf(
                                ConversationOption("Quisiera un café con leche, por favor.", "I'd like a coffee with milk, please.", true, "Natural and polite! 'Quisiera' sounds warm and fluent."),
                                ConversationOption("Dame café ahora.", "Give me coffee now.", false, "A bit abrupt in Spanish—try 'Quisiera...' or 'Me pone...' with 'por favor'.")
                            )
                        ),
                        ConversationStep(
                            "¿Para tomar aquí o para llevar?", "PAH-rah toh-MAHR ah-KEE oh PAH-rah yeh-VAHR?", "For here or to go?",
                            listOf(
                                ConversationOption("Para llevar, gracias.", "To go, thank you.", true, "Spot on! Clear and idiomatic."),
                                ConversationOption("Yo llevo afuera.", "I carry outside.", false, "Cafés always use 'para tomar aquí' (for here) or 'para llevar' (to go).")
                            )
                        )
                    )
                ),
                ConversationScenario(
                    id = "es_directions", title = "Asking for Directions", subtitle = "Finding the train station politely", languageCode = "es",
                    steps = listOf(
                        ConversationStep(
                            "Hola, ¿en qué le puedo ayudar?", "OH-lah, ehn keh leh PWEH-doh ah-yoo-DAHR?", "Hello, how can I help you?",
                            listOf(
                                ConversationOption("Disculpe, ¿dónde está la estación?", "Excuse me, where is the station?", true, "Great! 'Estar' is always used for physical locations."),
                                ConversationOption("¿Dónde es la estación?", "Where is the station? (using ser)", false, "Remember: use 'está' (estar) for places and locations, not 'es'.")
                            )
                        )
                    )
                ),
                ConversationScenario(
                    id = "es_work", title = "Talking About Work", subtitle = "Sharing your week with a colleague", languageCode = "es",
                    steps = listOf(
                        ConversationStep(
                            "¿Cómo va tu proyecto esta semana?", "KOH-moh vah too proh-YEHK-toh EHS-tah seh-MAH-nah?", "How is your project going this week?",
                            listOf(
                                ConversationOption("Va muy bien, tengo una reunión mañana.", "Going well, I have a meeting tomorrow.", true, "Excellent phrasing and natural rhythm!"),
                                ConversationOption("Es bueno, yo soy una reunión.", "It is good, I am a meeting.", false, "Use 'tengo una reunión' (I have a meeting) rather than 'soy'.")
                            )
                        )
                    )
                )
            )
            SupportedLanguage.FRENCH -> listOf(
                ConversationScenario(
                    id = "fr_coffee", title = "Ordering at a Café", subtitle = "Parisian morning espresso & croissant", languageCode = "fr",
                    steps = listOf(
                        ConversationStep(
                            "Bonjour ! Qu'est-ce que je vous sers ?", "bohn-ZHOOR! kehs-kuh zhuh voo sehr?", "Hello! What can I get you?",
                            listOf(
                                ConversationOption("Bonjour, je voudrais un café et un croissant, s'il vous plaît.", "Hello, I'd like a coffee and a croissant, please.", true, "Perfect French etiquette—starting with 'Bonjour' and using 'je voudrais'."),
                                ConversationOption("Je veux un café.", "I want a coffee.", false, "'Je veux' sounds demanding in French—prefer 'Je voudrais' (I would like).")
                            )
                        )
                    )
                ),
                ConversationScenario(
                    id = "fr_meet", title = "Meeting Someone New", subtitle = "Warm introduction at a gathering", languageCode = "fr",
                    steps = listOf(
                        ConversationStep(
                            "Enchanté ! Comment vous appelez-vous ?", "ahn-shahn-TEH! koh-mahn voo zah-pleh VOO?", "Delighted! What is your name?",
                            listOf(
                                ConversationOption("Enchanté, je m'appelle Alex. Et vous ?", "Nice to meet you, my name is Alex. And you?", true, "Polite and natural!"),
                                ConversationOption("Mon nom est faire Alex.", "My name is make Alex.", false, "Always use 'Je m'appelle...' to introduce yourself.")
                            )
                        )
                    )
                )
            )
            else -> listOf(
                ConversationScenario(
                    id = "${lang.code}_coffee", title = "Ordering Coffee", subtitle = "Practising polite everyday ordering in ${lang.displayName}", languageCode = lang.code,
                    steps = listOf(
                        ConversationStep(
                            everydayPhrasesFor(lang.code).firstOrNull()?.phrase ?: "Hello!",
                            everydayPhrasesFor(lang.code).firstOrNull()?.phonetic ?: "",
                            "Warm greeting from the barista",
                            listOf(
                                ConversationOption(
                                    everydayPhrasesFor(lang.code).getOrNull(1)?.phrase ?: "One coffee, please.",
                                    everydayPhrasesFor(lang.code).getOrNull(1)?.translation ?: "One coffee, please.",
                                    true,
                                    "Polite and natural expression in ${lang.displayName}!"
                                ),
                                ConversationOption(
                                    "Coffee.",
                                    "Single word without polite phrase",
                                    false,
                                    "Adding a polite opener or 'please' makes everyday conversations much warmer."
                                )
                            )
                        )
                    )
                ),
                ConversationScenario(
                    id = "${lang.code}_travel", title = "Travelling & Directions", subtitle = "Navigating stations and shops confidently", languageCode = lang.code,
                    steps = listOf(
                        ConversationStep(
                            everydayPhrasesFor(lang.code).lastOrNull()?.phrase ?: "Can I help?",
                            everydayPhrasesFor(lang.code).lastOrNull()?.phonetic ?: "",
                            "Asking for help while travelling",
                            listOf(
                                ConversationOption(
                                    vocabFor(lang.code).firstOrNull()?.exampleSentence ?: "Thank you very much!",
                                    vocabFor(lang.code).firstOrNull()?.exampleTranslation ?: "Thank you very much!",
                                    true,
                                    "Great sentence structure using today's vocabulary!"
                                ),
                                ConversationOption(
                                    "Where?",
                                    "Too brief",
                                    false,
                                    "Try using a complete polite phrase from your language dashboard."
                                )
                            )
                        )
                    )
                )
            )
        }
    }
}

object DailyLanguagesCodec {
    fun encode(state: DailyLanguagesState): String {
        val root = JSONObject()
        root.put("explanationLanguage", state.explanationLanguage)
        root.put("activeLanguageCode", state.activeLanguageCode)
        val enrolls = JSONArray()
        state.enrollments.forEach { e ->
            enrolls.put(JSONObject().apply {
                put("code", e.languageCode)
                put("proficiency", e.proficiency.name)
                put("objective", e.objective.name)
                put("dailyGoalMinutes", e.dailyGoalMinutes)
            })
        }
        root.put("enrollments", enrolls)

        val prog = JSONArray()
        state.vocabProgress.forEach { p ->
            prog.put(JSONObject().apply {
                put("vocabId", p.vocabId)
                put("lang", p.languageCode)
                put("ef", p.easeFactor)
                put("int", p.intervalDays)
                put("reps", p.repetitions)
                put("next", p.nextReviewDateKey)
                put("ok", p.correctCount)
                put("tot", p.totalReviews)
                put("last", p.lastReviewedDateKey)
            })
        }
        root.put("vocabProgress", prog)

        val logs = JSONArray()
        state.lessonLogs.forEach { l ->
            logs.put(JSONObject().apply {
                put("dateKey", l.dateKey)
                put("lang", l.languageCode)
                put("mins", l.minutesSpent)
                put("ok", l.quizCorrect)
                put("tot", l.quizTotal)
                put("words", l.wordsPracticed)
            })
        }
        root.put("lessonLogs", logs)
        return root.toString()
    }

    fun decode(raw: String?): DailyLanguagesState {
        if (raw.isNullOrBlank()) return DailyLanguagesState()
        return runCatching {
            val root = JSONObject(raw)
            val enrolls = mutableListOf<LanguageEnrollment>()
            val ea = root.optJSONArray("enrollments")
            if (ea != null) {
                for (i in 0 until ea.length()) {
                    val o = ea.optJSONObject(i) ?: continue
                    enrolls += LanguageEnrollment(
                        languageCode = o.optString("code", "es"),
                        proficiency = ProficiencyLevel.entries.firstOrNull { it.name == o.optString("proficiency") } ?: ProficiencyLevel.BEGINNER,
                        objective = LearningObjective.entries.firstOrNull { it.name == o.optString("objective") } ?: LearningObjective.CONVERSATION,
                        dailyGoalMinutes = o.optInt("dailyGoalMinutes", 10)
                    )
                }
            }
            val prog = mutableListOf<VocabReviewProgress>()
            val pa = root.optJSONArray("vocabProgress")
            if (pa != null) {
                for (i in 0 until pa.length()) {
                    val o = pa.optJSONObject(i) ?: continue
                    prog += VocabReviewProgress(
                        vocabId = o.optString("vocabId", ""),
                        languageCode = o.optString("lang", "es"),
                        easeFactor = o.optDouble("ef", 2.5),
                        intervalDays = o.optInt("int", 1),
                        repetitions = o.optInt("reps", 0),
                        nextReviewDateKey = o.optString("next", DateUtils.todayKey()),
                        correctCount = o.optInt("ok", 0),
                        totalReviews = o.optInt("tot", 0),
                        lastReviewedDateKey = o.optString("last", "")
                    )
                }
            }
            val logs = mutableListOf<LanguageLessonLog>()
            val la = root.optJSONArray("lessonLogs")
            if (la != null) {
                for (i in 0 until la.length()) {
                    val o = la.optJSONObject(i) ?: continue
                    logs += LanguageLessonLog(
                        dateKey = o.optString("dateKey", DateUtils.todayKey()),
                        languageCode = o.optString("lang", "es"),
                        minutesSpent = o.optInt("mins", 5),
                        quizCorrect = o.optInt("ok", 0),
                        quizTotal = o.optInt("tot", 0),
                        wordsPracticed = o.optInt("words", 0)
                    )
                }
            }
            DailyLanguagesState(
                explanationLanguage = root.optString("explanationLanguage", "English"),
                enrollments = enrolls.ifEmpty { listOf(LanguageEnrollment(SupportedLanguage.SPANISH.code)) },
                activeLanguageCode = root.optString("activeLanguageCode", enrolls.firstOrNull()?.languageCode ?: "es"),
                vocabProgress = prog,
                lessonLogs = logs
            )
        }.getOrDefault(DailyLanguagesState())
    }
}
