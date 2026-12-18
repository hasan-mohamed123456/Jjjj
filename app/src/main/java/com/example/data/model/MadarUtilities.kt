package com.example.data.model

/**
 * Pure Kotlin utilities powering Madar's formatting, hashtags, instant translation,
 * safety keyword filtering, storage metrics, and built-in Bot command execution.
 */
object MadarUtilities {

    private val HASHTAG_REGEX = Regex("#([\\p{L}\\p{N}_]{2,40})")

    fun formatMarkdownToken(current: String, token: String, sampleText: String? = null): String {
        val inner = sampleText?.takeIf { it.isNotBlank() } ?: "نص"
        val wrapped = "$token$inner$token"
        return if (current.isBlank()) wrapped else "${current.trimEnd()} $wrapped"
    }

    fun extractHashtags(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return HASHTAG_REGEX.findAll(text)
            .map { "#${it.groupValues[1]}" }
            .distinct()
            .take(10)
            .toList()
    }

    fun containsBlockedKeyword(text: String, blockedKeywords: List<String>): Boolean {
        if (text.isBlank() || blockedKeywords.isEmpty()) return false
        val normalized = text.lowercase()
        return blockedKeywords.any { kw ->
            val clean = kw.trim().lowercase()
            clean.isNotEmpty() && normalized.contains(clean)
        }
    }

    private val arToEnMap = linkedMapOf(
        "مرحبا" to "Hello",
        "مرحباً" to "Hello",
        "السلام عليكم" to "Peace be upon you",
        "كيف حالك" to "How are you?",
        "بخير" to "I'm fine",
        "شكراً" to "Thank you",
        "شكرا" to "Thank you",
        "عفواً" to "You're welcome",
        "صباح الخير" to "Good morning",
        "مساء الخير" to "Good evening",
        "تصبح على خير" to "Good night",
        "أين أنت" to "Where are you?",
        "في الطريق" to "On my way",
        "موافق" to "Agreed",
        "نعم" to "Yes",
        "لا" to "No",
        "اجتماع" to "meeting",
        "موعد" to "appointment",
        "اليوم" to "today",
        "غداً" to "tomorrow",
        "مشروع" to "project",
        "أحبك" to "Love you",
        "بالتوفيق" to "Good luck"
    )

    private val enToArMap = linkedMapOf(
        "hello" to "مرحباً",
        "hi" to "أهلاً",
        "how are you" to "كيف حالك؟",
        "thank you" to "شكراً لك",
        "thanks" to "شكراً",
        "good morning" to "صباح الخير",
        "good evening" to "مساء الخير",
        "good night" to "تصبح على خير",
        "yes" to "نعم",
        "no" to "لا",
        "meeting" to "اجتماع",
        "tomorrow" to "غداً",
        "today" to "اليوم",
        "project" to "مشروع",
        "ok" to "حسناً"
    )

    fun translateMessageText(text: String, targetLang: String = "AUTO"): String {
        val clean = text.trim()
        if (clean.isEmpty()) return ""
        val hasArabic = clean.any { it in '\u0600'..'\u06FF' }
        val resolvedTarget = when (targetLang) {
            "EN", "AR" -> targetLang
            else -> if (hasArabic) "EN" else "AR"
        }
        return if (resolvedTarget == "EN") {
            var translated = clean
            arToEnMap.forEach { (ar, en) ->
                translated = translated.replace(ar, en)
            }
            if (translated != clean) {
                "🌐 [EN] $translated"
            } else {
                "🌐 [EN] ${clean.replace("!", "").trim()} (Instant Madar Gloss)"
            }
        } else {
            var translated = clean.lowercase()
            enToArMap.forEach { (en, ar) ->
                translated = translated.replace(en, ar)
            }
            if (translated != clean.lowercase()) {
                "🌐 [AR] $translated"
            } else {
                "🌐 [AR] ${clean.trim()} (ترجمة فورية)"
            }
        }
    }

    fun estimateStorageBreakdown(
        messages: Collection<ChatMessage>,
        posts: List<SocialPost>,
        stickers: List<CustomSticker>
    ): StorageBreakdown {
        var mediaBytes = 0L
        var audioBytes = 0L
        var fileBytes = 0L
        var stickerBytes = 0L
        var largeCount = 0

        messages.forEach { m ->
            val imgLen = (m.imageBase64?.length ?: 0) * 3L / 4L
            val audLen = (m.audioBase64?.length ?: 0) * 3L / 4L
            val fLen = m.fileSizeBytes
            mediaBytes += imgLen
            audioBytes += audLen
            fileBytes += fLen
            if (imgLen > 50_000L || audLen > 50_000L || fLen > 100_000L) largeCount++
        }
        posts.forEach { p ->
            p.mediaImagesBase64.forEach { img ->
                val len = img.length * 3L / 4L
                mediaBytes += len
                if (len > 50_000L) largeCount++
            }
        }
        stickers.forEach { s ->
            stickerBytes += s.base64.length * 3L / 4L
        }

        val mediaKb = (mediaBytes / 1024L).coerceAtLeast(0L)
        val audioKb = (audioBytes / 1024L).coerceAtLeast(0L)
        val filesKb = (fileBytes / 1024L).coerceAtLeast(0L)
        val stickersKb = (stickerBytes / 1024L).coerceAtLeast(0L)
        return StorageBreakdown(
            totalKb = mediaKb + audioKb + filesKb + stickersKb,
            mediaKb = mediaKb,
            audioKb = audioKb,
            filesKb = filesKb,
            stickersKb = stickersKb,
            largeItemsCount = largeCount
        )
    }

    fun generateInviteLink(kind: String, id: String): String {
        val cleanKind = when (kind) {
            "call" -> "call"
            "channel" -> "c"
            "group" -> "g"
            else -> "m"
        }
        val shortCode = id.replace(Regex("[^a-zA-Z0-9_-]"), "").takeLast(10).ifEmpty { "madar" }
        return "https://madar.app/$cleanKind/$shortCode"
    }
}

object MadarBotEngine {
    val builtInBots: List<BotProfile> = listOf(
        BotProfile(
            handle = "madar_helper_bot",
            name = "بوت المساعد المنظم",
            description = "تلخيص المحادثة، حساب التكاليف، وتوليد قوائم المهام",
            emoji = "🤖",
            sampleCommands = listOf("/help", "/summary", "/calc 125+375", "/todo")
        ),
        BotProfile(
            handle = "translate_bot",
            name = "بوت الترجمة الفورية",
            description = "ترجمة الرسائل والنصوص بين العربية والإنجليزية مباشرة",
            emoji = "🌐",
            sampleCommands = listOf("/en مرحباً كيف حالك", "/ar good morning", "/help")
        ),
        BotProfile(
            handle = "poll_bot",
            name = "بوت الاستطلاعات والقرارات",
            description = "إنشاء استطلاعات سريعة وتوزيع الأدوار داخل المجموعة",
            emoji = "📊",
            sampleCommands = listOf("/poll وقت اللقاء؟ | 6 مساءً | 8 مساءً", "/pick أحمد, سارة, علي")
        ),
        BotProfile(
            handle = "games_bot",
            name = "بوت الألعاب والتحديات",
            description = "أحجية اليوم، سباق الكلمات، واختيار عشوائي",
            emoji = "🎮",
            sampleCommands = listOf("/riddle", "/dice", "/word")
        )
    )

    fun reply(botHandle: String, input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return "🤖 أرسل أمراً مثل /help للبدء."
        val lower = trimmed.lowercase()
        return when {
            lower.startsWith("/help") -> buildString {
                appendLine("✨ أوامر بوت مدار المتاحة:")
                appendLine("• /calc <عملية مثل 45+15>")
                appendLine("• /en <نص عربي للترجمة>")
                appendLine("• /ar <English text>")
                appendLine("• /riddle (لغز سريع)")
                appendLine("• /dice (رمي النرد)")
                append("• /pick خيار1, خيار2")
            }
            lower.startsWith("/en ") -> MadarUtilities.translateMessageText(trimmed.drop(4), "EN")
            lower.startsWith("/ar ") -> MadarUtilities.translateMessageText(trimmed.drop(4), "AR")
            lower.startsWith("/calc ") -> evalSimpleExpression(trimmed.drop(6))
            lower.startsWith("/dice") -> "🎲 النتيجة: ${(1..6).random()} من 6"
            lower.startsWith("/riddle") -> "🧩 لغز اليوم: شيء كلما أخذت منه كَبُر، فما هو؟ (الإجابة: الحفرة)"
            lower.startsWith("/word") -> "🔤 كلمة التحدي: «استدامة» — كوّن 3 كلمات من حروفها!"
            lower.startsWith("/pick ") -> {
                val opts = trimmed.drop(6).split(",", "،", "|").map { it.trim() }.filter { it.isNotEmpty() }
                if (opts.isEmpty()) "أضف خيارات مفصولة بفاصلة بعد /pick" else "🎯 الاختيار: ${opts.random()}"
            }
            lower.startsWith("/summary") -> "📋 ملخص النشاط: استخدم شريط الميزات داخل المحادثة لاستعراض الرسائل المثبتة والروابط والوسوم."
            lower.startsWith("/todo") -> "✅ قائمة مهام مقترحة:\n1. مراجعة الملاحظات المثبتة\n2. تأكيد موعد اللقاء\n3. حفظ الملفات المهمة"
            botHandle == "translate_bot" -> MadarUtilities.translateMessageText(trimmed, "AUTO")
            botHandle == "games_bot" -> "🎮 جرّب /riddle أو /dice أو /word لبدء التحدي!"
            else -> "🤖 تم استلام «$trimmed». اكتب /help لعرض جميع أوامر @$botHandle."
        }
    }

    private fun evalSimpleExpression(expr: String): String {
        val clean = expr.replace(" ", "")
        val match = Regex("^(-?\\d+(?:\\.\\d+)?)([+\\-*/])(-?\\d+(?:\\.\\d+)?)$").find(clean)
            ?: return "🧮 اكتب عملية بسيطة مثل: /calc 250*4"
        val a = match.groupValues[1].toDoubleOrNull() ?: return "رقم غير صالح"
        val op = match.groupValues[2]
        val b = match.groupValues[3].toDoubleOrNull() ?: return "رقم غير صالح"
        val res = when (op) {
            "+" -> a + b
            "-" -> a - b
            "*" -> a * b
            "/" -> if (b == 0.0) return "⚠️ لا يمكن القسمة على صفر" else a / b
            else -> return "عملية غير مدعومة"
        }
        val formatted = if (res % 1.0 == 0.0) res.toLong().toString() else "%.2f".format(res)
        return "🧮 النتيجة: $clean = $formatted"
    }
}
