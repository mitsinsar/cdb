package com.mitsinsar.cdb.cli.screenshot.annotate

import com.mitsinsar.cdb.protocol.request.FIRST_MARK_NUMBER

internal const val MARK_STROKE = 2.0
internal const val MARK_LABEL_TEXT_SIZE = 11.0
internal const val MARK_LABEL_PADDING = 2.0
internal const val MARK_LABEL_TEXT_COLOUR = 0xFFFFFFFF.toInt()

private const val RED = 0xFFD32F2F
private const val BLUE = 0xFF1565C0
private const val GREEN = 0xFF2E7D32
private const val PURPLE = 0xFF6A1B9A
private const val ORANGE = 0xFFE65100
private const val TEAL = 0xFF00838F
private const val PINK = 0xFFAD1457
private const val BROWN = 0xFF4E342E

internal val MARK_COLOURS: List<Int> =
    listOf(RED, BLUE, GREEN, PURPLE, ORANGE, TEAL, PINK, BROWN).map { colour -> colour.toInt() }

internal fun markColourOf(number: Int): Int = MARK_COLOURS[(number - FIRST_MARK_NUMBER) % MARK_COLOURS.size]
