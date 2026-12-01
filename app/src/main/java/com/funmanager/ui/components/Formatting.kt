package com.funmanager.ui.components

import com.funmanager.domain.BillingCycle
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val VI = Locale.forLanguageTag("vi-VN")
private val DAY_HEADER = DateTimeFormatter.ofPattern("EEEE, dd/MM", VI)
private val SHORT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy", VI)
private val DAY_MONTH = DateTimeFormatter.ofPattern("dd/MM", VI)

fun YearMonth.label(): String = "Tháng $monthValue/$year"

/** Khoảng ngày của kỳ [month]: "10/11 – 09/12". */
fun BillingCycle.rangeLabel(month: YearMonth): String = "${start(month).format(DAY_MONTH)} – ${end(month).format(DAY_MONTH)}"

fun LocalDate.dayHeader(): String = format(DAY_HEADER).replaceFirstChar { it.titlecase(VI) }

fun LocalDate.shortDate(): String = format(SHORT_DATE)
