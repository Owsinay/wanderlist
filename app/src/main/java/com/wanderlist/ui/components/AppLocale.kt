package com.wanderlist.ui.components

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Język interfejsu. Aplikacja ma tylko polskie teksty, więc daty i liczby formatujemy po polsku
 * niezależnie od języka systemu (inaczej przy angielskim systemie powstaje "October 19, 2025" obok polskich etykiet).
 */
val AppLocale: Locale = Locale.forLanguageTag("pl-PL")

fun LocalDate.formatMedium(): String = format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(AppLocale))

fun LocalDate.formatLong(): String = format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(AppLocale))
