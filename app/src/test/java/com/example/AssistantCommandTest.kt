package com.example

import com.example.ui.AssistantCommand
import com.example.data.RecordedAzkar
import org.junit.Assert.*
import org.junit.Test

class AssistantCommandTest {
    @Test fun explicitInternetCommandsOpenSystemPanel() {
        assertEquals(AssistantCommand.Connectivity, AssistantCommand.parse("تشغيل الاتصال فوراً"))
        assertEquals(AssistantCommand.Connectivity, AssistantCommand.parse("بدي تشغّل الإنترنت"))
        assertEquals(AssistantCommand.Wifi, AssistantCommand.parse("شغّل الواي فاي"))
    }
    @Test fun readAndNavigateAreDifferentActions() {
        assertEquals(AssistantCommand.Read("sabah"), AssistantCommand.parse("شغّل أذكار الصباح"))
        assertEquals(AssistantCommand.Open("azkar/sabah"), AssistantCommand.parse("افتح أذكار الصباح"))
        assertEquals(AssistantCommand.Open("tasbih"), AssistantCommand.parse("افتح المسبحة"))
    }
    @Test fun opensReminderCenter() {
        assertEquals(AssistantCommand.Open("reminders"), AssistantCommand.parse("افتح التذكيرات"))
    }
    @Test fun questionsNegationAndUnknownNeverExecute() {
        assertNull(AssistantCommand.parse("كيف أشغّل الاتصال؟"))
        assertNull(AssistantCommand.parse("لا تشغل الاتصال"))
        assertNull(AssistantCommand.parse("شغل الاتصال واحذف حسابي"))
        assertNull(AssistantCommand.parse("هل أذكار الصباح صحيحة؟"))
    }

    @Test fun refusesEmptyCategoryAndAllowsAvailableRain() {
        if (!RecordedAzkar.available("mosque")) {
            assertEquals(AssistantCommand.Unavailable("mosque"), AssistantCommand.parse("افتح أذكار المسجد"))
            assertEquals(AssistantCommand.Unavailable("mosque"), AssistantCommand.parse("شغّل أذكار المساجد"))
        }
        if (RecordedAzkar.available("weather")) {
            assertEquals(AssistantCommand.Read("weather"), AssistantCommand.parse("شغّل دعاء المطر"))
        }
    }
}
