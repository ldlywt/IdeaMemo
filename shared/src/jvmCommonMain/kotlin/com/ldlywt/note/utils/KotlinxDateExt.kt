package com.ldlywt.note.utils

import kotlinx.datetime.LocalDate
import com.kizitonwose.calendar.core.YearMonth

/**
 * java.time <-> kotlinx-datetime 桥接（阶段 5 日历库换 KMP 版）。
 * 日历组件（kizitonwose compose-multiplatform）使用 kotlinx-datetime 类型，
 * 其余页面仍用 java.time（两端同为 JVM）；只在日历边界做转换。
 */
fun java.time.LocalDate.toKotlinxDate(): LocalDate =
    LocalDate(year, monthValue, dayOfMonth)

fun todayKotlinxDate(): LocalDate = java.time.LocalDate.now().toKotlinxDate()

fun currentKotlinxYearMonth(): YearMonth =
    todayKotlinxDate().let { YearMonth(it.year, it.monthNumber) }
