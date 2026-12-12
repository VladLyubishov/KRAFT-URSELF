package com.example.nothingtotrain.util

import java.time.LocalDate
import java.util.Locale

/**
 * The UI is Russian-only. These helpers keep date wording consistent and grammatically
 * correct ("12 декабря 2026", not "12 декабрь") regardless of the system locale.
 */
object DateFormatters {

    val RussianLocale: Locale = Locale.forLanguageTag("ru")

    private val monthsGenitive = arrayOf(
        "января",
        "февраля",
        "марта",
        "апреля",
        "мая",
        "июня",
        "июля",
        "августа",
        "сентября",
        "октября",
        "ноября",
        "декабря"
    )

    fun fullDate(date: LocalDate): String =
        "${date.dayOfMonth} ${monthsGenitive[date.monthValue - 1]} ${date.year}"
}
