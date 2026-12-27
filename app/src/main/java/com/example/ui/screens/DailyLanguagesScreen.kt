package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.data.languages.ConversationScenario
import com.example.data.languages.DailyLanguagesState
import com.example.data.languages.LanguageCatalog
import com.example.data.languages.LanguageEnrollment
import com.example.data.languages.LearningObjective
import com.example.data.languages.ProficiencyLevel
import com.example.data.languages.SupportedLanguage
import com.example.data.languages.VocabItem

private enum class LanguageSubMode(val label: String) {
    DASHBOARD("Overview"),
    FLASHCARDS("Flashcards"),
    QUIZ("Quiz & Practice"),
    SCENARIOS("Scenarios")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyLanguagesScreen(
    state: DailyLanguagesState,
    onSelectLanguage: (String) -> Unit,
    onAddEnrollment: (LanguageEnrollment) -> Unit,
    onSetExplanationLanguage: (String) -> Unit,
    onRecordVocabReview: (VocabItem, Int) -> Unit,
    onCompleteLesson: (languageCode: String, minutes: Int, correct: Int, total: Int, words: Int) -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: (() -> Unit)? = null
) {
    if (onDismiss != null) BackHandler(onBack = onDismiss)

    val context = LocalContext.current
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
        engine
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
        }
    }

    val activeLang = SupportedLanguage.fromCode(state.activeLanguageCode)
    val vocabList = remember(activeLang) { LanguageCatalog.vocabFor(activeLang.code) }
    val wordOfDay = remember(activeLang) { LanguageCatalog.wordOfTheDay(activeLang.code, DateUtils.todayKey()) }
    val phrases = remember(activeLang) { LanguageCatalog.everydayPhrasesFor(activeLang.code) }
    val scenarios = remember(activeLang) { LanguageCatalog.scenariosFor(activeLang.code) }
    val dueWords = remember(state, activeLang) { state.dueForReview(activeLang.code) }

    fun speakWord(text: String) {
        val engine = tts ?: return
        if (!ttsReady) {
            onNotify("Audio voice is initializing—try tapping again.")
            return
        }
        engine.language = activeLang.toLocale()
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "dayleaf_lang_${System.currentTimeMillis()}")
    }

    // On-device Pronunciation Practice via Android SpeechRecognizer intent
    var pronunciationTarget by remember { mutableStateOf<VocabItem?>(null) }
    var pronunciationResult by remember { mutableStateOf<String?>(null) }
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val target = pronunciationTarget
        if (res.resultCode == Activity.RESULT_OK && target != null) {
            val heard = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            val normHeard = heard.lowercase().trim()
            val normTarget = target.word.lowercase().trim()
            val matched = normHeard.contains(normTarget) || normTarget.contains(normHeard)
            pronunciationResult = if (matched) {
                "Great pronunciation! Heard \"$heard\" ✓"
            } else {
                "Heard \"$heard\" — target was \"${target.word}\" (${target.phonetic}). Try again!"
            }
        }
    }

    fun launchPronunciation(item: VocabItem) {
        pronunciationTarget = item
        pronunciationResult = null
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, activeLang.bcp47Tag)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say: ${item.word} (${item.phonetic})")
        }
        val ok = runCatching { speechLauncher.launch(intent); true }.getOrDefault(false)
        if (!ok) onNotify("Speech recognition is unavailable on this device.")
    }

    var subMode by remember { mutableStateOf(LanguageSubMode.DASHBOARD) }
    var showAddLangDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.background, tonalElevation = 1.dp) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (onDismiss != null) {
                                IconButton(onClick = onDismiss) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                                }
                            }
                            Column {
                                Text("DAILY LANGUAGES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    "${activeLang.flagEmoji} ${activeLang.displayName} (${activeLang.nativeName})",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = { showAddLangDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("lang_add_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Languages")
                        }
                    }

                    // Enrolled Language Switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.enrollments.forEach { enr ->
                            val lang = SupportedLanguage.fromCode(enr.languageCode)
                            FilterChip(
                                selected = lang.code == activeLang.code,
                                onClick = { onSelectLanguage(lang.code) },
                                label = { Text("${lang.flagEmoji} ${lang.displayName}") }
                            )
                        }
                    }

                    // Sub-mode tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LanguageSubMode.entries.forEach { m ->
                            FilterChip(
                                selected = subMode == m,
                                onClick = { subMode = m },
                                label = { Text(m.label) },
                                modifier = Modifier.testTag("lang_tab_${m.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        when (subMode) {
            LanguageSubMode.DASHBOARD -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Streak & Mastery Overview Row
                    item {
                        val streak = state.currentStreakDays()
                        val mastered = state.wordsMasteredCount(activeLang.code)
                        val accuracy = state.overallAccuracyPercent(activeLang.code)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LangStatCard(
                                label = "Streak",
                                value = "${streak}d",
                                sub = "Daily rhythm",
                                modifier = Modifier.weight(1f)
                            )
                            LangStatCard(
                                label = "Mastered",
                                value = "$mastered/${vocabList.size}",
                                sub = "${dueWords.size} due",
                                modifier = Modifier.weight(1f)
                            )
                            LangStatCard(
                                label = "Quiz Acc.",
                                value = if (accuracy != null) "$accuracy%" else "—",
                                sub = "${state.lessonLogs.count { it.languageCode == activeLang.code }} lessons",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Word of the Day Editorial Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth().testTag("lang_word_of_day_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "WORD OF THE DAY · ${wordOfDay.partOfSpeech.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row {
                                        IconButton(onClick = { speakWord(wordOfDay.word) }) {
                                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Listen pronunciation")
                                        }
                                        IconButton(onClick = { launchPronunciation(wordOfDay) }) {
                                            Icon(Icons.Rounded.Mic, contentDescription = "Practice pronunciation")
                                        }
                                    }
                                }
                                Text(
                                    text = wordOfDay.word,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "/${wordOfDay.phonetic}/  ·  ${wordOfDay.translation}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(wordOfDay.exampleSentence, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(wordOfDay.exampleTranslation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Text(
                                    text = "Grammar tip: ${wordOfDay.grammarNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    wordOfDay.relatedWords.forEach { rel ->
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        ) {
                                            Text(
                                                rel,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                                if (!pronunciationResult.isNullOrBlank()) {
                                    Text(
                                        text = pronunciationResult!!,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { subMode = LanguageSubMode.FLASHCARDS },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("5-Min Flashcards")
                                    }
                                    FilledTonalButton(
                                        onClick = { subMode = LanguageSubMode.QUIZ },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Daily Quiz")
                                    }
                                }
                            }
                        }
                    }

                    // Everyday Useful Phrases
                    item {
                        Text("USEFUL EVERYDAY PHRASES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    items(phrases) { ph ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(ph.phrase, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("/${ph.phonetic}/", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text("${ph.translation} · ${ph.context}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { speakWord(ph.phrase) }) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speak phrase")
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }

            LanguageSubMode.FLASHCARDS -> {
                FlashcardsSpacedRepetitionPane(
                    vocabList = (dueWords + vocabList).distinctBy { it.id },
                    onSpeak = ::speakWord,
                    onPracticeSpeech = ::launchPronunciation,
                    pronunciationFeedback = pronunciationResult,
                    onRateWord = { item, quality -> onRecordVocabReview(item, quality) },
                    onFinishDeck = { count ->
                        onCompleteLesson(activeLang.code, 5, count, count, count)
                        onNotify("Completed spaced repetition review (+5 min ${activeLang.displayName})!")
                        subMode = LanguageSubMode.DASHBOARD
                    },
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }

            LanguageSubMode.QUIZ -> {
                InteractiveLanguageQuizPane(
                    vocabList = vocabList,
                    onSpeak = ::speakWord,
                    onFinishedQuiz = { correct, total ->
                        onCompleteLesson(activeLang.code, 7, correct, total, vocabList.size)
                        onNotify("Lesson complete: $correct/$total correct in ${activeLang.displayName}!")
                        subMode = LanguageSubMode.DASHBOARD
                    },
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }

            LanguageSubMode.SCENARIOS -> {
                ConversationScenariosPane(
                    scenarios = scenarios,
                    onSpeak = ::speakWord,
                    onCompletedScenario = { title ->
                        onCompleteLesson(activeLang.code, 6, 1, 1, 3)
                        onNotify("Completed scenario \"$title\"!")
                    },
                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                )
            }
        }
    }

    if (showAddLangDialog) {
        var pickedLang by remember { mutableStateOf(SupportedLanguage.FRENCH) }
        var pickedLevel by remember { mutableStateOf(ProficiencyLevel.BEGINNER) }
        var pickedObjective by remember { mutableStateOf(LearningObjective.CONVERSATION) }
        AlertDialog(
            onDismissRequest = { showAddLangDialog = false },
            title = { Text("Add or Configure Language") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Choose a language:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SupportedLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = pickedLang == lang,
                                onClick = { pickedLang = lang },
                                label = { Text("${lang.flagEmoji} ${lang.displayName}") }
                            )
                        }
                    }
                    Text("Proficiency level:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ProficiencyLevel.entries.forEach { lvl ->
                            FilterChip(selected = pickedLevel == lvl, onClick = { pickedLevel = lvl }, label = { Text(lvl.label) })
                        }
                    }
                    Text("Goal:", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LearningObjective.entries.forEach { obj ->
                            FilterChip(selected = pickedObjective == obj, onClick = { pickedObjective = obj }, label = { Text(obj.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddEnrollment(LanguageEnrollment(pickedLang.code, pickedLevel, pickedObjective))
                    onSelectLanguage(pickedLang.code)
                    showAddLangDialog = false
                }) { Text("Save Language") }
            },
            dismissButton = {
                TextButton(onClick = { showAddLangDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LangStatCard(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FlashcardsSpacedRepetitionPane(
    vocabList: List<VocabItem>,
    onSpeak: (String) -> Unit,
    onPracticeSpeech: (VocabItem) -> Unit,
    pronunciationFeedback: String?,
    onRateWord: (VocabItem, Int) -> Unit,
    onFinishDeck: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var index by remember { mutableIntStateOf(0) }
    var flipped by remember { mutableStateOf(false) }
    val item = vocabList.getOrNull(index)

    Column(
        modifier = modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (item == null) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
            Text("Review Deck Complete!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Spaced repetition intervals have been updated for each word.", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            Button(onClick = { onFinishDeck(vocabList.size) }) { Text("Log Lesson & Return") }
        } else {
            LinearProgressIndicator(
                progress = { (index + 1).toFloat() / vocabList.size.coerceAtLeast(1).toFloat() },
                modifier = Modifier.fillMaxWidth()
            )
            Text("Card ${index + 1} of ${vocabList.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .clickable { flipped = !flipped }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(item.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(item.word, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    Text("/${item.phonetic}/", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        FilledTonalButton(onClick = { onSpeak(item.word) }) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Listen")
                        }
                        OutlinedButton(onClick = { onPracticeSpeech(item) }) {
                            Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Speak")
                        }
                    }
                    if (flipped) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(item.translation, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(item.exampleSentence, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                        Text(item.exampleTranslation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    } else {
                        Spacer(modifier = Modifier.height(18.dp))
                        Text("Tap card to reveal translation & example", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (!pronunciationFeedback.isNullOrBlank()) {
                Text(pronunciationFeedback, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
            }
            if (flipped) {
                Text("How well did you recall it? (SM-2 Spaced Repetition)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onRateWord(item, 1); flipped = false; index++ }, modifier = Modifier.weight(1f)) { Text("Again") }
                    FilledTonalButton(onClick = { onRateWord(item, 4); flipped = false; index++ }, modifier = Modifier.weight(1f)) { Text("Good") }
                    Button(onClick = { onRateWord(item, 5); flipped = false; index++ }, modifier = Modifier.weight(1f)) { Text("Easy") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveLanguageQuizPane(
    vocabList: List<VocabItem>,
    onSpeak: (String) -> Unit,
    onFinishedQuiz: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // 3 exercise styles rotating across items: Multiple Choice, Listening, Sentence Construction / Translation
    var qIdx by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var answeredFeedback by remember { mutableStateOf<String?>(null) }
    var fillInput by remember { mutableStateOf("") }
    var builtWords by remember { mutableStateOf<List<String>>(emptyList()) }

    val current = vocabList.getOrNull(qIdx)
    val total = vocabList.size.coerceAtLeast(1)

    Column(
        modifier = modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (current == null) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                    Text("Daily Lesson Complete!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Accuracy: $score / $total", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Button(onClick = { onFinishedQuiz(score, total) }) { Text("Save Progress") }
                }
            }
            return
        }

        LinearProgressIndicator(progress = { (qIdx + 1).toFloat() / total.toFloat() }, modifier = Modifier.fillMaxWidth())
        val mode = qIdx % 3 // 0 = Multiple Choice, 1 = Listening + Translation, 2 = Sentence Builder / Fill-in-Blank

        when (mode) {
            0 -> {
                Text("MULTIPLE CHOICE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("What does \"${current.word}\" mean?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                val options = remember(current.id) {
                    (listOf(current.translation) + vocabList.filterNot { it.id == current.id }.map { it.translation }.take(3)).shuffled()
                }
                options.forEach { opt ->
                    OutlinedButton(
                        onClick = {
                            if (answeredFeedback == null) {
                                val ok = opt == current.translation
                                if (ok) score++
                                answeredFeedback = if (ok) "Correct! ${current.grammarNote}" else "Answer: ${current.translation}"
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(opt) }
                }
            }
            1 -> {
                Text("LISTENING PRACTICE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("Tap to hear the word, then type its English meaning or select below:", style = MaterialTheme.typography.bodyMedium)
                FilledTonalButton(onClick = { onSpeak(current.word) }) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Play Audio (${current.phonetic})")
                }
                OutlinedTextField(
                    value = fillInput,
                    onValueChange = { fillInput = it },
                    label = { Text("Type translation") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val ok = fillInput.trim().isNotEmpty() &&
                            current.translation.lowercase().contains(fillInput.trim().lowercase())
                        if (ok) score++
                        answeredFeedback = if (ok) "Well done! \"${current.word}\" = ${current.translation}" else "Correct meaning: ${current.translation}"
                    },
                    enabled = answeredFeedback == null
                ) { Text("Check Answer") }
            }
            else -> {
                Text("SENTENCE CONSTRUCTION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("Build the sentence for: \"${current.exampleTranslation}\"", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                val tokens = remember(current.id) { current.exampleSentence.split(" ").filter { it.isNotBlank() } }
                val shuffledTokens = remember(current.id) { tokens.shuffled() }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = builtWords.joinToString(" ").ifBlank { "Tap words below in order..." },
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    shuffledTokens.forEach { tok ->
                        FilterChip(
                            selected = tok in builtWords,
                            onClick = {
                                builtWords = if (tok in builtWords) builtWords - tok else builtWords + tok
                            },
                            label = { Text(tok) }
                        )
                    }
                }
                Button(
                    onClick = {
                        val ok = builtWords.joinToString(" ").equals(tokens.joinToString(" "), ignoreCase = true)
                        if (ok) score++
                        answeredFeedback = if (ok) "Perfect sentence! ✓" else "Target sentence: ${current.exampleSentence}"
                    },
                    enabled = answeredFeedback == null && builtWords.isNotEmpty()
                ) { Text("Verify Sentence") }
            }
        }

        if (answeredFeedback != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(answeredFeedback!!, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = {
                    answeredFeedback = null
                    fillInput = ""
                    builtWords = emptyList()
                    qIdx++
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Next") }
        }
    }
}

@Composable
private fun ConversationScenariosPane(
    scenarios: List<ConversationScenario>,
    onSpeak: (String) -> Unit,
    onCompletedScenario: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeScenario by remember { mutableStateOf<ConversationScenario?>(null) }
    var stepIndex by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val sc = activeScenario
    if (sc == null) {
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("REALISTIC CONVERSATION SCENARIOS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text("Practice real-life dialogues with instant phrasing tips.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(scenarios, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().clickable {
                        activeScenario = item
                        stepIndex = 0
                        feedback = null
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    } else {
        val step = sc.steps.getOrNull(stepIndex)
        Column(modifier = modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { activeScenario = null }) { Text("← Scenarios") }
                Text(sc.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (step == null) {
                Text("Scenario Completed!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Button(onClick = {
                    onCompletedScenario(sc.title)
                    activeScenario = null
                }) { Text("Save Practice & Return") }
            } else {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("SPEAKER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            IconButton(onClick = { onSpeak(step.speakerPrompt) }) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "Speak prompt")
                            }
                        }
                        Text(step.speakerPrompt, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (step.speakerPhonetic.isNotBlank()) {
                            Text("/${step.speakerPhonetic}/", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(step.speakerTranslation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text("Choose your response:", style = MaterialTheme.typography.labelMedium)
                step.options.forEach { opt ->
                    OutlinedButton(
                        onClick = {
                            onSpeak(opt.text)
                            feedback = opt.feedback
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(opt.text, fontWeight = FontWeight.Medium)
                            Text(opt.translation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (feedback != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(feedback!!, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = { feedback = null; stepIndex++ },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Continue") }
                }
            }
        }
    }
}
