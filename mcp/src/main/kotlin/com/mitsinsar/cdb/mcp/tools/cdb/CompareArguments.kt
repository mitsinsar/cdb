package com.mitsinsar.cdb.mcp.tools.cdb

import com.mitsinsar.cdb.mcp.json.jsonObject
import com.mitsinsar.cdb.mcp.json.toJson
import com.mitsinsar.cdb.protocol.json.JsonNumber

private const val LOWEST_SETTING = 0L

data class CompareArguments(
    val compare: String? = null,
    val diff: String? = null,
    val threshold: Int? = null,
    val tolerance: Double? = null,
    val masks: List<String> = emptyList(),
    val maskTags: List<String> = emptyList(),
)

internal val compareProperties: List<SchemaProperty> =
    listOf(
        stringProperty(ParameterName.COMPARE),
        stringProperty(ParameterName.DIFF),
        integerProperty(ParameterName.THRESHOLD, LOWEST_SETTING),
        atLeastZeroNumberProperty(ParameterName.TOLERANCE),
        stringArrayProperty(ParameterName.MASKS),
        stringArrayProperty(ParameterName.MASK_TAGS),
    )

internal fun ToolArguments.compareArguments(): CompareArguments =
    CompareArguments(
        compare = string(ParameterName.COMPARE),
        diff = string(ParameterName.DIFF),
        threshold = int(ParameterName.THRESHOLD, LOWEST_SETTING.toInt()),
        tolerance = atLeastZeroNumber(ParameterName.TOLERANCE),
        masks = stringList(ParameterName.MASKS).orEmpty(),
        maskTags = stringList(ParameterName.MASK_TAGS).orEmpty(),
    )

private fun atLeastZeroNumberProperty(name: String): SchemaProperty =
    SchemaProperty(name, jsonObject(SCHEMA_TYPE to NUMBER_TYPE.toJson(), "minimum" to JsonNumber(0.0)))

private fun ToolArguments.atLeastZeroNumber(name: String): Double? =
    read(name, ArgumentText.A_NUMBER_OF_AT_LEAST_ZERO) { value -> asNumber(value)?.takeIf { number -> number >= 0.0 } }
