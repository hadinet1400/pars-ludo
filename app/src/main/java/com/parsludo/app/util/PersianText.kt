package com.parsludo.app.util

private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

/** Renders a number with Persian digits when the UI language is Persian. */
fun Int.faDigits(): String = toString().map { ch ->
    if (ch in '0'..'9') persianDigits[ch - '0'] else ch
}.joinToString("")

fun String.faDigits(): String = map { ch ->
    if (ch in '0'..'9') persianDigits[ch - '0'] else ch
}.joinToString("")
