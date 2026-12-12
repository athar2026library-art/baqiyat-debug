package com.example.ui

import com.example.data.ArabicText
import com.example.data.CategoryDefaults
import com.example.data.RecordedAzkar

/** Only an explicit, recognized command can trigger an action. Questions and negations remain chat. */
sealed interface AssistantCommand {
    data class Open(val route: String) : AssistantCommand
    data class Read(val category: String) : AssistantCommand
    data class Unavailable(val category: String) : AssistantCommand
    data object Connectivity : AssistantCommand
    data object Wifi : AssistantCommand
    data object Help : AssistantCommand

    companion object {
        private val pages = mapOf(
            "المسبحة" to "tasbih", "المفضلة" to "favorites", "الاعدادات" to "settings",
            "الخطة" to "wirds", "الورد" to "wirds", "رحلتي" to "stats", "الاشعارات" to "reminders", "التذكيرات" to "reminders", "المنبهات" to "reminders",
            "البحث" to "search", "الرئيسية" to "home", "حصن المسلم" to "azkar/hisn"
        ).mapKeys { ArabicText.normalize(it.key) }
        private val categories = (CategoryDefaults.builtIn.associate { it.title to it.id } + mapOf(
            "الصباح" to "sabah", "المساء" to "masaa", "النوم" to "sleep",
            "السفر" to "travel", "الاستيقاظ" to "waking", "بعد الصلاة" to "prayer",
            "المساجد" to "mosque", "المسجد" to "mosque", "دخول المسجد" to "mosque",
            "المطر" to "weather", "دعاء المطر" to "weather", "الشفاء" to "illness", "الكرب" to "distress"
        )).mapKeys { ArabicText.normalize(it.key) }
        fun parse(input: String): AssistantCommand? {
            val text = ArabicText.normalize(input)
                .replace(Regex("[.!،]+$"), "").trim()
                .removePrefix("لو سمحت ").removePrefix("من فضلك ")
                .removePrefix("بدي ").removePrefix("اريد ").removePrefix("عايز ")
                .removeSuffix(" فورا").removeSuffix(" الان").trim()
            if (text.isBlank() || text.contains('؟') || text.contains('?')) return null
            if (text in setOf("اقدم اقتراح", "تقديم اقتراح", "ارسل اقتراح", "ارسال اقتراح")) return Open("feedback")
            val verb = listOf("افتح ", "تفتح ", "شغل ", "تشغل ", "تشغيل ", "فعل ", "تفعل ", "تفعيل ", "اقرا ", "تقرا ", "اسمعني ", "سمعني ")
                .firstOrNull { text.startsWith(it) } ?: return if (text == "الاوامر") Help else null
            val target = text.removePrefix(verb).trim()
            if (target in setOf("الاتصال", "الانترنت", "النت", "بيانات الهاتف")) return Connectivity
            if (target in setOf("الواي فاي", "واي فاي", "wifi")) return Wifi
            pages[target]?.let { return Open(it) }
            val category = categories[target.removePrefix("اذكار ")]
            if (category != null) {
                if (!RecordedAzkar.available(category)) return Unavailable(category)
                return if (verb == "افتح ") Open("azkar/$category") else Read(category)
            }
            return null
        }
    }
}
