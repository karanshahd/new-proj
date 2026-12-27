package com.example.data.scrapbook

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.DailyEntry
import com.example.data.DateUtils
import com.example.ui.components.InkStroke
import com.example.ui.components.InkStrokeSerializer
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

enum class ScrapbookPenTool(val label: String, val defaultWidthDp: Float, val alpha: Float) {
    PEN("Pen", 2.8f, 1.0f),
    PENCIL("Pencil", 2.2f, 0.78f),
    FOUNTAIN("Fountain", 4.6f, 0.96f),
    HIGHLIGHTER("Highlighter", 15f, 0.32f),
    ERASER("Eraser", 18f, 1.0f),
    LASSO("Lasso", 2.0f, 0.9f)
}

enum class ScrapbookPaperBackground(
    val label: String,
    val baseLightArgb: Long,
    val baseDarkArgb: Long,
    val guideLightArgb: Long,
    val guideDarkArgb: Long
) {
    PLAIN_WHITE("Plain White", 0xFFFFFFFFL, 0xFF1A1D1BL, 0x00000000L, 0x00000000L),
    WARM_IVORY("Warm Ivory", 0xFFFAF6EEL, 0xFF211F1BL, 0xFFE6DEC9L, 0xFF34312BL),
    LINED("Lined", 0xFFFFFCF7L, 0xFF1E221FL, 0xFFE2D8C4L, 0xFF353A35L),
    DOTTED("Dotted", 0xFFFFFCF7L, 0xFF1E221FL, 0xFFD5CCB8L, 0xFF3B403BL),
    GRID("Grid", 0xFFFAF9F5L, 0xFF1D201EL, 0xFFE2DDD0L, 0xFF313733L),
    VINTAGE("Vintage", 0xFFF2E6D0L, 0xFF28221BL, 0xFFD8C5A5L, 0xFF43392CL),
    TEXTURED_LINEN("Linen", 0xFFF5EFE4L, 0xFF22201CL, 0xFFE4DAC8L, 0xFF38342EL),
    PASTEL_SAGE("Sage Wash", 0xFFEAF2ECL, 0xFF1B241EL, 0xFFD1E2D5L, 0xFF2F3D34L),
    PASTEL_BLUSH("Rose Clay", 0xFFF8ECE9L, 0xFF261D1CL, 0xFFE7D2CCL, 0xFF40312FL),
    PASTEL_SKY("Mist Blue", 0xFFEBF2F6L, 0xFF1A2228L, 0xFFD1DFE8L, 0xFF2E3B44L);

    companion object {
        fun fromRaw(raw: String): ScrapbookPaperBackground =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: WARM_IVORY
    }
}

enum class ScrapbookElementKind(val label: String) {
    TEXT_BOX("Text"),
    PHOTO("Photo"),
    STICKER("Sticker"),
    WASHI_TAPE("Tape"),
    SHAPE("Shape"),
    STAMP("Stamp"),
    STICKY_NOTE("Note")
}

enum class PhotoFrameStyle(val label: String) {
    CLEAN("Clean"),
    POLAROID("Polaroid"),
    DECKLE("Vintage"),
    TAPED("Taped"),
    ARCH("Arch")
}

enum class ScrapbookDecorativeKind(val label: String, val category: String, val defaultColorArgb: Long) {
    // Washi Tapes
    TAPE_SAGE("Botanical Sage Tape", "Tape", 0xCC7FA389L),
    TAPE_LINEN("Warm Linen Tape", "Tape", 0xCCD8C7A8L),
    TAPE_GOLD("Gold Foil Tape", "Tape", 0xCCD4A84EL),
    TAPE_TERRACOTTA("Terracotta Tape", "Tape", 0xCCCA7A62L),
    TAPE_GINGHAM("Checkered Sage", "Tape", 0xCC90AE98L),
    // Botanicals & Adult Scrapbook Stickers
    BOTANICAL_EUCALYPTUS("Eucalyptus Sprig", "Botanical", 0xFF3F6A52L),
    BOTANICAL_FERN("Pressed Fern", "Botanical", 0xFF4B7558L),
    BOTANICAL_OLIVE("Olive Branch", "Botanical", 0xFF596E47L),
    BOTANICAL_WILDFLOWER("Wildflower", "Botanical", 0xFFC27A4AL),
    PAPER_CLIP("Brass Paper Clip", "Paper", 0xFFB08D4EL),
    LABEL_TAG("Editorial Label", "Paper", 0xFFEFE6D5L),
    // Shapes & Doodles
    SHAPE_CIRCLE("Soft Circle", "Shape", 0x557FA389L),
    SHAPE_ARCH("Editorial Arch", "Shape", 0x55C78E6BL),
    SHAPE_STAR("Minimal Star", "Shape", 0xFFD4A03EL),
    SHAPE_HEART("Botanical Heart", "Shape", 0xFFC46D5EL),
    DOODLE_SPARKLE("Hand-drawn Sparkles", "Doodle", 0xFFC89B3CL),
    DOODLE_SWOOSH("Underline Flourish", "Doodle", 0xFF567963L),
    // Stamps
    STAMP_DATE("Date Postmark", "Stamp", 0xFF4C5F52L),
    STAMP_LOCATION("Location Stamp", "Stamp", 0xFF8C533EL),
    STAMP_TRAVEL("Passport Stamp", "Stamp", 0xFF395670L),
    STAMP_MOOD("Mood Seal", "Stamp", 0xFF6B5373L);

    companion object {
        fun fromRaw(raw: String): ScrapbookDecorativeKind =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BOTANICAL_EUCALYPTUS
    }
}

enum class ScrapbookTemplateType(val label: String, val subtitle: String, val paper: ScrapbookPaperBackground) {
    DAILY_JOURNAL("Daily Journal", "Date stamp, title header & lined writing area", ScrapbookPaperBackground.LINED),
    TRAVEL_JOURNAL("Travel Journal", "Polaroid photo frame, passport stamp & route note", ScrapbookPaperBackground.VINTAGE),
    GRATITUDE("Gratitude", "Botanical sprig, warm ivory paper & 3 gratitude boxes", ScrapbookPaperBackground.WARM_IVORY),
    FITNESS("Fitness Log", "Grid layout with workout stats card & sticky note", ScrapbookPaperBackground.GRID),
    FOOD_DIARY("Food Diary", "Taped meal photo slot, recipe card & tasting notes", ScrapbookPaperBackground.TEXTURED_LINEN),
    MOOD_REFLECTION("Mood Reflection", "Mood seal, soft sage wash & gentle check-in prompts", ScrapbookPaperBackground.PASTEL_SAGE),
    MEMORY_COLLECTION("Memory Collage", "Dual Polaroid frames, washi tape & caption strip", ScrapbookPaperBackground.PASTEL_BLUSH),
    WEEKLY_REVIEW("Weekly Review", "Dotted journal with highlights, wins & next focus", ScrapbookPaperBackground.DOTTED),
    MONTHLY_REFLECTION("Monthly Reflection", "Editorial cover layout with botanical art & milestones", ScrapbookPaperBackground.WARM_IVORY),
    FREEFORM("Freeform Creative", "Blank open canvas ready for S Pen & collage", ScrapbookPaperBackground.PLAIN_WHITE)
}

data class ScrapbookElement(
    val id: String = UUID.randomUUID().toString(),
    val kind: ScrapbookElementKind,
    val x: Float = 0.5f,          // normalized center X (0..1)
    val y: Float = 0.5f,          // normalized center Y (0..1)
    val width: Float = 0.42f,     // normalized width (0.08..0.95)
    val height: Float = 0.24f,    // normalized height (0.05..0.95)
    val rotationDeg: Float = 0f,
    val zIndex: Int = 0,
    val text: String = "",
    val caption: String = "",
    val photoPath: String = "",
    val frameStyle: PhotoFrameStyle = PhotoFrameStyle.POLAROID,
    val cropFill: Boolean = true,
    val decorativeKind: String = "",
    val colorArgb: Long = 0xFF1F2421L,
    val backgroundArgb: Long = 0x00000000L,
    val fontSizeSp: Float = 15f,
    val isBold: Boolean = false,
    val isSerif: Boolean = false,
    val textAlign: Int = 0        // 0=Start, 1=Center, 2=End
)

data class ScrapbookPage(
    val id: String = UUID.randomUUID().toString(),
    val dateKey: String = DateUtils.todayKey(),
    val collectionId: String = "",
    val pageOrder: Int = 0,
    val title: String = "",
    val paperBackground: ScrapbookPaperBackground = ScrapbookPaperBackground.WARM_IVORY,
    val customPaperColorHex: String = "",
    val elements: List<ScrapbookElement> = emptyList(),
    val inkStrokesJson: String = "",
    val sourceDiaryDateKey: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    fun searchableText(): String = buildString {
        append(title)
        elements.forEach { el ->
            if (el.text.isNotBlank()) append(" ").append(el.text)
            if (el.caption.isNotBlank()) append(" ").append(el.caption)
        }
    }.trim()

    fun photoPaths(): List<String> =
        elements.filter { it.kind == ScrapbookElementKind.PHOTO && it.photoPath.isNotBlank() }
            .map { it.photoPath }
            .distinct()
}

data class ScrapbookCollection(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val subtitle: String = "",
    val coverColorHex: String = "#355E4B",
    val coverPhotoPath: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ScrapbookWorkspaceState(
    val collections: List<ScrapbookCollection> = emptyList(),
    val pages: List<ScrapbookPage> = emptyList()
)

object ScrapbookTemplates {
    fun createPageFromTemplate(
        template: ScrapbookTemplateType,
        dateKey: String,
        collectionId: String = "",
        locationName: String = "",
        moodLabel: String = ""
    ): ScrapbookPage {
        val dateLabel = DateUtils.formatFullDate(dateKey)
        val elements = mutableListOf<ScrapbookElement>()
        when (template) {
            ScrapbookTemplateType.DAILY_JOURNAL -> {
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.STAMP,
                    x = 0.78f, y = 0.08f, width = 0.34f, height = 0.08f, rotationDeg = -4f,
                    decorativeKind = ScrapbookDecorativeKind.STAMP_DATE.name,
                    text = DateUtils.formatShortDate(dateKey),
                    colorArgb = 0xFF355E4BL
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.TEXT_BOX,
                    x = 0.42f, y = 0.11f, width = 0.68f, height = 0.10f,
                    text = dateLabel,
                    fontSizeSp = 19f, isBold = true, isSerif = true, colorArgb = 0xFF1F2421L
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.TEXT_BOX,
                    x = 0.50f, y = 0.36f, width = 0.84f, height = 0.32f,
                    text = "Today's moments, thoughts, and quiet wins...",
                    fontSizeSp = 15f, colorArgb = 0xFF3A423DL
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.STICKER,
                    x = 0.86f, y = 0.86f, width = 0.22f, height = 0.18f, rotationDeg = 12f,
                    decorativeKind = ScrapbookDecorativeKind.BOTANICAL_EUCALYPTUS.name,
                    colorArgb = 0xFF3F6A52L
                )
            }
            ScrapbookTemplateType.TRAVEL_JOURNAL -> {
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.WASHI_TAPE,
                    x = 0.50f, y = 0.06f, width = 0.46f, height = 0.055f, rotationDeg = -2f,
                    decorativeKind = ScrapbookDecorativeKind.TAPE_LINEN.name,
                    colorArgb = 0xCCD8C7A8L
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.TEXT_BOX,
                    x = 0.50f, y = 0.13f, width = 0.80f, height = 0.09f,
                    text = locationName.ifBlank { "Travel Story · ${DateUtils.formatShortDate(dateKey)}" },
                    fontSizeSp = 19f, isBold = true, isSerif = true, textAlign = 1, colorArgb = 0xFF2B2219L
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.STAMP,
                    x = 0.80f, y = 0.26f, width = 0.28f, height = 0.11f, rotationDeg = 9f,
                    decorativeKind = ScrapbookDecorativeKind.STAMP_TRAVEL.name,
                    text = locationName.ifBlank { "EXPLORED" }.uppercase(),
                    colorArgb = 0xFF395670L
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.STICKY_NOTE,
                    x = 0.36f, y = 0.68f, width = 0.58f, height = 0.26f, rotationDeg = -2.5f,
                    text = "Favourite place, taste, or conversation from this trip...",
                    backgroundArgb = 0xFFFBF3D5L, colorArgb = 0xFF332B1FL, fontSizeSp = 14f
                )
            }
            ScrapbookTemplateType.GRATITUDE -> {
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.STICKER,
                    x = 0.16f, y = 0.13f, width = 0.24f, height = 0.18f, rotationDeg = -14f,
                    decorativeKind = ScrapbookDecorativeKind.BOTANICAL_OLIVE.name,
                    colorArgb = 0xFF4F6B46L
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.TEXT_BOX,
                    x = 0.56f, y = 0.13f, width = 0.64f, height = 0.10f,
                    text = "Three Things I'm Grateful For",
                    fontSizeSp = 18f, isBold = true, isSerif = true, colorArgb = 0xFF26332AL
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.STICKY_NOTE,
                    x = 0.50f, y = 0.44f, width = 0.80f, height = 0.38f,
                    text = "1. \n\n2. \n\n3. ",
                    backgroundArgb = 0xFFF5EFE0L, colorArgb = 0xFF2C342EL, fontSizeSp = 15f
                )
            }
            ScrapbookTemplateType.FITNESS -> {
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.TEXT_BOX,
                    x = 0.48f, y = 0.10f, width = 0.82f, height = 0.09f,
                    text = "Movement & Energy · ${DateUtils.formatShortDate(dateKey)}",
                    fontSizeSp = 18f, isBold = true, colorArgb = 0xFF1F382EL
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.STICKY_NOTE,
                    x = 0.50f, y = 0.34f, width = 0.82f, height = 0.24f,
                    text = "Session:\nHow my body felt:\nRecovery & hydration:",
                    backgroundArgb = 0xFFEAF3ECL, colorArgb = 0xFF1F382EL, fontSizeSp = 14f
                )
            }
            ScrapbookTemplateType.FOOD_DIARY -> {
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.WASHI_TAPE,
                    x = 0.50f, y = 0.07f, width = 0.42f, height = 0.05f, rotationDeg = 1.5f,
                    decorativeKind = ScrapbookDecorativeKind.TAPE_TERRACOTTA.name,
                    colorArgb = 0xCCCA7A62L
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.TEXT_BOX,
                    x = 0.50f, y = 0.14f, width = 0.80f, height = 0.09f,
                    text = "Kitchen & Nourishment Notes",
                    fontSizeSp = 18f, isBold = true, isSerif = true, textAlign = 1, colorArgb = 0xFF3A241BL
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.STICKY_NOTE,
                    x = 0.50f, y = 0.64f, width = 0.80f, height = 0.28f,
                    text = "Meals I enjoyed today & favourite flavours...",
                    backgroundArgb = 0xFFF9F1E4L, colorArgb = 0xFF3A2B22L, fontSizeSp = 14f
                )
            }
            ScrapbookTemplateType.MOOD_REFLECTION -> {
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.STAMP,
                    x = 0.78f, y = 0.12f, width = 0.28f, height = 0.11f, rotationDeg = 7f,
                    decorativeKind = ScrapbookDecorativeKind.STAMP_MOOD.name,
                    text = moodLabel.ifBlank { "CHECK-IN" }.uppercase(),
                    colorArgb = 0xFF6B5373L
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.TEXT_BOX,
                    x = 0.38f, y = 0.12f, width = 0.56f, height = 0.10f,
                    text = "How My Mind Feels Today",
                    fontSizeSp = 18f, isBold = true, isSerif = true, colorArgb = 0xFF213026L
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.TEXT_BOX,
                    x = 0.50f, y = 0.44f, width = 0.82f, height = 0.38f,
                    text = "What lifted my mood:\n\nWhat I'm letting go of tonight:",
                    fontSizeSp = 15f, colorArgb = 0xFF2D3B32L
                )
            }
            ScrapbookTemplateType.MEMORY_COLLECTION -> {
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.WASHI_TAPE,
                    x = 0.30f, y = 0.14f, width = 0.32f, height = 0.05f, rotationDeg = -10f,
                    decorativeKind = ScrapbookDecorativeKind.TAPE_GOLD.name,
                    colorArgb = 0xCCD4A84EL
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.TEXT_BOX,
                    x = 0.50f, y = 0.84f, width = 0.82f, height = 0.14f,
                    text = "Keep this moment · $dateLabel",
                    fontSizeSp = 16f, isSerif = true, textAlign = 1, colorArgb = 0xFF3A2825L
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.STICKER,
                    x = 0.84f, y = 0.14f, width = 0.20f, height = 0.16f,
                    decorativeKind = ScrapbookDecorativeKind.BOTANICAL_WILDFLOWER.name,
                    colorArgb = 0xFFC27A4AL
                )
            }
            ScrapbookTemplateType.WEEKLY_REVIEW -> {
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.TEXT_BOX,
                    x = 0.50f, y = 0.10f, width = 0.84f, height = 0.09f,
                    text = "Weekly Review · Week of ${DateUtils.formatShortDate(dateKey)}",
                    fontSizeSp = 18f, isBold = true, isSerif = true, colorArgb = 0xFF1F2421L
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.STICKY_NOTE,
                    x = 0.50f, y = 0.34f, width = 0.84f, height = 0.22f,
                    text = "Highlights & Wins:",
                    backgroundArgb = 0xFFEBF3ECL, colorArgb = 0xFF1F2E25L, fontSizeSp = 14f
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.STICKY_NOTE,
                    x = 0.50f, y = 0.64f, width = 0.84f, height = 0.22f,
                    text = "Next Week's Focus:",
                    backgroundArgb = 0xFFF8F1E1L, colorArgb = 0xFF362C1EL, fontSizeSp = 14f
                )
            }
            ScrapbookTemplateType.MONTHLY_REFLECTION -> {
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.STICKER,
                    x = 0.50f, y = 0.13f, width = 0.28f, height = 0.16f,
                    decorativeKind = ScrapbookDecorativeKind.BOTANICAL_FERN.name,
                    colorArgb = 0xFF4B7558L
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.TEXT_BOX,
                    x = 0.50f, y = 0.27f, width = 0.84f, height = 0.10f,
                    text = "Chapter Reflection · ${dateKey.take(7)}",
                    fontSizeSp = 20f, isBold = true, isSerif = true, textAlign = 1, colorArgb = 0xFF232C25L
                )
                elements += ScrapbookElement(
                    kind = ScrapbookElementKind.TEXT_BOX,
                    x = 0.50f, y = 0.58f, width = 0.82f, height = 0.40f,
                    text = "What defined this month:\n\nProudest habit or lesson:\n\nIntention for next month:",
                    fontSizeSp = 15f, colorArgb = 0xFF343D37L
                )
            }
            ScrapbookTemplateType.FREEFORM -> Unit
        }
        return ScrapbookPage(
            dateKey = dateKey,
            collectionId = collectionId,
            title = template.label,
            paperBackground = template.paper,
            elements = elements
        )
    }

    /**
     * Non-destructively duplicates an existing DailyEntry diary into a ScrapbookPage,
     * preserving original diary text, title, photo, and all S Pen ink strokes intact.
     */
    fun duplicateFromDailyEntry(entry: DailyEntry): ScrapbookPage {
        val elements = mutableListOf<ScrapbookElement>()
        var z = 1
        elements += ScrapbookElement(
            kind = ScrapbookElementKind.STAMP,
            x = 0.80f, y = 0.08f, width = 0.30f, height = 0.08f, rotationDeg = -3f, zIndex = z++,
            decorativeKind = ScrapbookDecorativeKind.STAMP_DATE.name,
            text = DateUtils.formatShortDate(entry.dateKey),
            colorArgb = 0xFF355E4BL
        )
        if (entry.diaryTitle.isNotBlank()) {
            elements += ScrapbookElement(
                kind = ScrapbookElementKind.TEXT_BOX,
                x = 0.42f, y = 0.11f, width = 0.68f, height = 0.10f, zIndex = z++,
                text = entry.diaryTitle,
                fontSizeSp = 20f, isBold = true, isSerif = true, colorArgb = 0xFF1F2421L
            )
        }
        val bodyText = buildString {
            if (entry.diaryText.isNotBlank()) append(entry.diaryText.trim())
            if (entry.journalText.isNotBlank()) {
                if (isNotEmpty()) append("\n\n")
                append(entry.journalText.trim())
            }
        }
        if (bodyText.isNotBlank()) {
            elements += ScrapbookElement(
                kind = ScrapbookElementKind.TEXT_BOX,
                x = 0.50f, y = if (entry.photoPath.isNotBlank()) 0.38f else 0.46f,
                width = 0.86f, height = if (entry.photoPath.isNotBlank()) 0.34f else 0.54f,
                zIndex = z++,
                text = bodyText.take(4000),
                fontSizeSp = 14.5f, colorArgb = 0xFF222824L
            )
        }
        if (entry.photoPath.isNotBlank()) {
            elements += ScrapbookElement(
                kind = ScrapbookElementKind.PHOTO,
                x = 0.50f, y = 0.75f, width = 0.54f, height = 0.34f, rotationDeg = -1.5f, zIndex = z++,
                photoPath = entry.photoPath,
                caption = entry.photoCaption,
                frameStyle = PhotoFrameStyle.POLAROID
            )
        }
        return ScrapbookPage(
            dateKey = entry.dateKey,
            title = entry.diaryTitle.ifBlank { "Scrapbook · ${DateUtils.formatShortDate(entry.dateKey)}" },
            paperBackground = ScrapbookPaperBackground.WARM_IVORY,
            customPaperColorHex = entry.diaryBgColorHex,
            elements = elements,
            inkStrokesJson = entry.inkStrokesJson,
            sourceDiaryDateKey = entry.dateKey
        )
    }
}

object ScrapbookCodec {
    fun encode(state: ScrapbookWorkspaceState): String {
        val root = JSONObject()
        val cols = JSONArray()
        state.collections.forEach { c ->
            cols.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("subtitle", c.subtitle)
                    put("coverColorHex", c.coverColorHex)
                    put("coverPhotoPath", c.coverPhotoPath)
                    put("createdAtMillis", c.createdAtMillis)
                }
            )
        }
        root.put("collections", cols)

        val pages = JSONArray()
        state.pages.forEach { p ->
            pages.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("dateKey", p.dateKey)
                    put("collectionId", p.collectionId)
                    put("pageOrder", p.pageOrder)
                    put("title", p.title)
                    put("paperBackground", p.paperBackground.name)
                    put("customPaperColorHex", p.customPaperColorHex)
                    put("inkStrokesJson", p.inkStrokesJson)
                    put("sourceDiaryDateKey", p.sourceDiaryDateKey)
                    put("createdAtMillis", p.createdAtMillis)
                    put("updatedAtMillis", p.updatedAtMillis)
                    val els = JSONArray()
                    p.elements.forEach { e ->
                        els.put(
                            JSONObject().apply {
                                put("id", e.id)
                                put("kind", e.kind.name)
                                put("x", e.x.toDouble())
                                put("y", e.y.toDouble())
                                put("w", e.width.toDouble())
                                put("h", e.height.toDouble())
                                put("rot", e.rotationDeg.toDouble())
                                put("z", e.zIndex)
                                put("text", e.text)
                                put("caption", e.caption)
                                put("photoPath", e.photoPath)
                                put("frameStyle", e.frameStyle.name)
                                put("cropFill", e.cropFill)
                                put("dec", e.decorativeKind)
                                put("color", e.colorArgb)
                                put("bg", e.backgroundArgb)
                                put("fs", e.fontSizeSp.toDouble())
                                put("bold", e.isBold)
                                put("serif", e.isSerif)
                                put("align", e.textAlign)
                            }
                        )
                    }
                    put("elements", els)
                }
            )
        }
        root.put("pages", pages)
        return root.toString()
    }

    fun decode(raw: String?): ScrapbookWorkspaceState {
        if (raw.isNullOrBlank()) return ScrapbookWorkspaceState()
        return runCatching {
            val root = JSONObject(raw)
            val cols = mutableListOf<ScrapbookCollection>()
            val colsArr = root.optJSONArray("collections")
            if (colsArr != null) {
                for (i in 0 until colsArr.length()) {
                    val o = colsArr.optJSONObject(i) ?: continue
                    cols += ScrapbookCollection(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        name = o.optString("name", "Untitled"),
                        subtitle = o.optString("subtitle", ""),
                        coverColorHex = o.optString("coverColorHex", "#355E4B"),
                        coverPhotoPath = o.optString("coverPhotoPath", ""),
                        createdAtMillis = o.optLong("createdAtMillis", 0L)
                    )
                }
            }
            val pages = mutableListOf<ScrapbookPage>()
            val pagesArr = root.optJSONArray("pages")
            if (pagesArr != null) {
                for (i in 0 until pagesArr.length()) {
                    val o = pagesArr.optJSONObject(i) ?: continue
                    val els = mutableListOf<ScrapbookElement>()
                    val elsArr = o.optJSONArray("elements")
                    if (elsArr != null) {
                        for (j in 0 until elsArr.length()) {
                            val eo = elsArr.optJSONObject(j) ?: continue
                            val kind = ScrapbookElementKind.entries.firstOrNull {
                                it.name == eo.optString("kind")
                            } ?: ScrapbookElementKind.TEXT_BOX
                            val frame = PhotoFrameStyle.entries.firstOrNull {
                                it.name == eo.optString("frameStyle")
                            } ?: PhotoFrameStyle.POLAROID
                            els += ScrapbookElement(
                                id = eo.optString("id", UUID.randomUUID().toString()),
                                kind = kind,
                                x = eo.optDouble("x", 0.5).toFloat().coerceIn(0.02f, 0.98f),
                                y = eo.optDouble("y", 0.5).toFloat().coerceIn(0.02f, 0.98f),
                                width = eo.optDouble("w", 0.42).toFloat().coerceIn(0.06f, 0.96f),
                                height = eo.optDouble("h", 0.22).toFloat().coerceIn(0.04f, 0.96f),
                                rotationDeg = eo.optDouble("rot", 0.0).toFloat(),
                                zIndex = eo.optInt("z", j),
                                text = eo.optString("text", ""),
                                caption = eo.optString("caption", ""),
                                photoPath = eo.optString("photoPath", ""),
                                frameStyle = frame,
                                cropFill = eo.optBoolean("cropFill", true),
                                decorativeKind = eo.optString("dec", ""),
                                colorArgb = eo.optLong("color", 0xFF1F2421L),
                                backgroundArgb = eo.optLong("bg", 0L),
                                fontSizeSp = eo.optDouble("fs", 15.0).toFloat(),
                                isBold = eo.optBoolean("bold", false),
                                isSerif = eo.optBoolean("serif", false),
                                textAlign = eo.optInt("align", 0)
                            )
                        }
                    }
                    pages += ScrapbookPage(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        dateKey = o.optString("dateKey", DateUtils.todayKey()),
                        collectionId = o.optString("collectionId", ""),
                        pageOrder = o.optInt("pageOrder", i),
                        title = o.optString("title", ""),
                        paperBackground = ScrapbookPaperBackground.fromRaw(o.optString("paperBackground", "")),
                        customPaperColorHex = o.optString("customPaperColorHex", ""),
                        elements = els,
                        inkStrokesJson = o.optString("inkStrokesJson", ""),
                        sourceDiaryDateKey = o.optString("sourceDiaryDateKey", ""),
                        createdAtMillis = o.optLong("createdAtMillis", 0L),
                        updatedAtMillis = o.optLong("updatedAtMillis", 0L)
                    )
                }
            }
            ScrapbookWorkspaceState(collections = cols, pages = pages)
        }.getOrDefault(ScrapbookWorkspaceState())
    }
}

object ScrapbookAssetHelper {
    /**
     * Copies a photo chosen via zero-permission Android Photo Picker into private app storage
     * with sensible max-edge downscaling for crisp scrapbook rendering & fast backups.
     */
    fun copyPickedPhoto(context: Context, uri: Uri, subDir: String = "scrapbook"): String? {
        return runCatching {
            val dir = File(context.filesDir, subDir).apply { if (!exists()) mkdirs() }
            val outFile = File(dir, "img_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val maxEdge = 1600
            var sample = 1
            while ((bounds.outWidth / sample) > maxEdge || (bounds.outHeight / sample) > maxEdge) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
            }
            bmp.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    /**
     * Renders a ScrapbookPage at high resolution (1240 x 1754) to PNG in cache/exports and returns its File.
     */
    fun exportPageAsHighResPng(context: Context, page: ScrapbookPage): File? {
        return runCatching {
            val width = 1240
            val height = 1754
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bmp)
            val bgInt = runCatching {
                if (page.customPaperColorHex.isNotBlank()) android.graphics.Color.parseColor(page.customPaperColorHex)
                else page.paperBackground.baseLightArgb.toInt()
            }.getOrDefault(page.paperBackground.baseLightArgb.toInt())
            canvas.drawColor(bgInt)

            val guidePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = page.paperBackground.guideLightArgb.toInt()
                strokeWidth = 2f
            }
            when (page.paperBackground) {
                ScrapbookPaperBackground.LINED -> {
                    var y = 80f
                    while (y < height) {
                        canvas.drawLine(48f, y, width - 48f, y, guidePaint)
                        y += 64f
                    }
                }
                ScrapbookPaperBackground.DOTTED -> {
                    var y = 60f
                    while (y < height) {
                        var x = 60f
                        while (x < width) {
                            canvas.drawCircle(x, y, 2.5f, guidePaint)
                            x += 54f
                        }
                        y += 54f
                    }
                }
                ScrapbookPaperBackground.GRID -> {
                    var y = 60f
                    while (y < height) {
                        canvas.drawLine(0f, y, width.toFloat(), y, guidePaint)
                        y += 54f
                    }
                    var x = 60f
                    while (x < width) {
                        canvas.drawLine(x, 0f, x, height.toFloat(), guidePaint)
                        x += 54f
                    }
                }
                else -> Unit
            }

            // Render elements in z-order
            page.elements.sortedBy { it.zIndex }.forEach { el ->
                val cx = el.x * width
                val cy = el.y * height
                val ew = el.width * width
                val eh = el.height * height
                canvas.save()
                canvas.translate(cx, cy)
                canvas.rotate(el.rotationDeg)
                when (el.kind) {
                    ScrapbookElementKind.PHOTO -> {
                        val photoFile = File(el.photoPath)
                        val framePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = android.graphics.Color.WHITE
                            setShadowLayer(12f, 0f, 6f, 0x33000000)
                        }
                        canvas.drawRoundRect(-ew / 2f, -eh / 2f, ew / 2f, eh / 2f, 16f, 16f, framePaint)
                        if (photoFile.exists()) {
                            val src = BitmapFactory.decodeFile(photoFile.absolutePath)
                            if (src != null) {
                                val pad = if (el.frameStyle == PhotoFrameStyle.POLAROID) 22f else 8f
                                val bottomPad = if (el.frameStyle == PhotoFrameStyle.POLAROID) 64f else 8f
                                val dst = android.graphics.RectF(-ew / 2f + pad, -eh / 2f + pad, ew / 2f - pad, eh / 2f - bottomPad)
                                canvas.drawBitmap(src, null, dst, null)
                                src.recycle()
                            }
                        }
                        if (el.caption.isNotBlank()) {
                            val capPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                color = 0xFF3A3A3A.toInt()
                                textSize = 26f
                                textAlign = android.graphics.Paint.Align.CENTER
                            }
                            canvas.drawText(el.caption.take(40), 0f, eh / 2f - 20f, capPaint)
                        }
                    }
                    ScrapbookElementKind.TEXT_BOX, ScrapbookElementKind.STICKY_NOTE -> {
                        if (el.kind == ScrapbookElementKind.STICKY_NOTE || el.backgroundArgb != 0L) {
                            val bgP = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                                color = if (el.backgroundArgb != 0L) el.backgroundArgb.toInt() else 0xFFFBF3D5.toInt()
                            }
                            canvas.drawRoundRect(-ew / 2f, -eh / 2f, ew / 2f, eh / 2f, 20f, 20f, bgP)
                        }
                        val tp = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = el.colorArgb.toInt()
                            textSize = el.fontSizeSp * 2.4f
                            isFakeBoldText = el.isBold
                            typeface = if (el.isSerif) android.graphics.Typeface.SERIF else android.graphics.Typeface.SANS_SERIF
                        }
                        val lines = el.text.split("\n")
                        var ly = -eh / 2f + tp.textSize + 18f
                        lines.forEach { line ->
                            if (ly < eh / 2f - 10f) {
                                canvas.drawText(line.take(64), -ew / 2f + 20f, ly, tp)
                                ly += tp.textSize * 1.35f
                            }
                        }
                    }
                    ScrapbookElementKind.WASHI_TAPE -> {
                        val tp = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = el.colorArgb.toInt()
                        }
                        canvas.drawRect(-ew / 2f, -eh / 2f, ew / 2f, eh / 2f, tp)
                    }
                    ScrapbookElementKind.STAMP -> {
                        val sp = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = el.colorArgb.toInt()
                            style = android.graphics.Paint.Style.STROKE
                            strokeWidth = 4f
                        }
                        canvas.drawRoundRect(-ew / 2f, -eh / 2f, ew / 2f, eh / 2f, 16f, 16f, sp)
                        val tp = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = el.colorArgb.toInt()
                            textSize = 28f
                            isFakeBoldText = true
                            textAlign = android.graphics.Paint.Align.CENTER
                        }
                        canvas.drawText(el.text.ifBlank { "DAYLEAF" }, 0f, 10f, tp)
                    }
                    else -> {
                        val sp = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            color = el.colorArgb.toInt()
                        }
                        canvas.drawCircle(0f, 0f, minOf(ew, eh) * 0.38f, sp)
                    }
                }
                canvas.restore()
            }

            // Render S Pen strokes at crisp high resolution
            val strokes: List<InkStroke> = InkStrokeSerializer.decode(page.inkStrokesJson)
            val strokePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                strokeCap = android.graphics.Paint.Cap.ROUND
                strokeJoin = android.graphics.Paint.Join.ROUND
            }
            strokes.forEach { stroke ->
                val pts = stroke.points
                if (pts.isEmpty()) return@forEach
                strokePaint.color = stroke.colorArgb.toInt()
                strokePaint.alpha = (stroke.alpha.coerceIn(0.1f, 1f) * 255).toInt()
                val basePx = stroke.baseWidthDp * 2.6f
                if (pts.size == 1) {
                    val p = pts[0]
                    strokePaint.style = android.graphics.Paint.Style.FILL
                    canvas.drawCircle(p.x * width, p.y * height, basePx * 0.5f, strokePaint)
                    strokePaint.style = android.graphics.Paint.Style.STROKE
                } else {
                    for (i in 0 until pts.size - 1) {
                        val a = pts[i]
                        val b = pts[i + 1]
                        val avgP = ((a.pressure + b.pressure) / 2f).coerceIn(0.2f, 1.4f)
                        strokePaint.strokeWidth = (basePx * (0.65f + avgP * 0.65f)).coerceAtLeast(2f)
                        canvas.drawLine(a.x * width, a.y * height, b.x * width, b.y * height, strokePaint)
                    }
                }
            }

            val dir = File(context.cacheDir, "exports").apply { if (!exists()) mkdirs() }
            val outFile = File(dir, "dayleaf_scrapbook_${page.dateKey}_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            bmp.recycle()
            outFile
        }.getOrNull()
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
        }
    }
}
