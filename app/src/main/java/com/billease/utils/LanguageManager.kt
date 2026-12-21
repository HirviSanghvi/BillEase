package com.billease.utils

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    HINDI("hi", "हिन्दी"),
    GUJARATI("gu", "ગુજરાતી")
}

data class LocalizedLabels(
    val dashboard: String,
    val newBill: String,
    val history: String,
    val reports: String,
    val createNewBill: String,
    val todaysSales: String,
    val savedOffline: String
)

/**
 * Lightweight regional language dictionary for core BillEase labels.
 */
object LanguageManager {

    fun labelsFor(language: AppLanguage): LocalizedLabels = when (language) {
        AppLanguage.ENGLISH -> LocalizedLabels(
            dashboard = "Dashboard",
            newBill = "New Bill",
            history = "History",
            reports = "Reports",
            createNewBill = "Create New Bill",
            todaysSales = "Today's Sales",
            savedOffline = "Saved Offline"
        )
        AppLanguage.HINDI -> LocalizedLabels(
            dashboard = "डैशबोर्ड",
            newBill = "नया बिल",
            history = "इतिहास",
            reports = "रिपोर्ट",
            createNewBill = "नया बिल बनाएं",
            todaysSales = "आज की बिक्री",
            savedOffline = "ऑफ़लाइन सहेजा गया"
        )
        AppLanguage.GUJARATI -> LocalizedLabels(
            dashboard = "ડેશબોર્ડ",
            newBill = "નવું બિલ",
            history = "ઇતિહાસ",
            reports = "રિપોર્ટ",
            createNewBill = "નવું બિલ બનાવો",
            todaysSales = "આજનું વેચાણ",
            savedOffline = "ઓફલાઇન સાચવેલ"
        )
    }
}
