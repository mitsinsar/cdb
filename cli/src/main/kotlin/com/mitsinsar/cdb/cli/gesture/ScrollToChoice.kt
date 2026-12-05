package com.mitsinsar.cdb.cli.gesture

import com.mitsinsar.cdb.cli.ScrollToText
import com.mitsinsar.cdb.cli.marks.TargetDraft
import com.mitsinsar.cdb.protocol.request.SCROLL_TO_DEFAULT_MAX_STEPS

internal data class TypedScrollFlag(
    val name: String,
    val toForm: String? = null,
)

internal data class ScrollToRequest(
    val target: TargetDraft,
    val typedFlags: List<TypedScrollFlag>,
    val maxSteps: Int?,
)

internal sealed interface ScrollToChoice {
    data class Chosen(
        val target: TargetDraft,
        val maxSteps: Int,
    ) : ScrollToChoice

    data class Invalid(
        val problem: String,
    ) : ScrollToChoice
}

internal fun chooseScrollTo(
    request: ScrollToRequest,
    toName: String,
): ScrollToChoice {
    val conflict = request.typedFlags.firstOrNull() ?: return chosen(request)
    return ScrollToChoice.Invalid(ScrollToText.conflict(toName, conflict))
}

private fun chosen(request: ScrollToRequest): ScrollToChoice =
    ScrollToChoice.Chosen(request.target, request.maxSteps ?: SCROLL_TO_DEFAULT_MAX_STEPS)

internal data class ScrollOptionValues(
    val direction: Boolean,
    val untilText: Boolean,
    val untilTag: Boolean,
    val isContains: Boolean,
    val isRegex: Boolean,
    val hasRole: Boolean,
    val hasSteps: Boolean,
    val hasTimeout: Boolean,
)

internal fun typedScrollFlags(
    values: ScrollOptionValues,
    containerFlag: String?,
    names: ScrollFlagNames,
): List<TypedScrollFlag> =
    listOfNotNull(
        TypedScrollFlag(names.direction).takeIf { values.direction },
        TypedScrollFlag(names.until.text).takeIf { values.untilText },
        TypedScrollFlag(names.until.tag).takeIf { values.untilTag },
        TypedScrollFlag(names.until.contains, names.to.contains).takeIf { values.isContains },
        TypedScrollFlag(names.until.regex, names.to.regex).takeIf { values.isRegex },
        TypedScrollFlag(names.until.role, names.to.role).takeIf { values.hasRole },
        containerFlag?.let { flag -> TypedScrollFlag(flag) },
        TypedScrollFlag(names.steps).takeIf { values.hasSteps },
        TypedScrollFlag(names.timeout).takeIf { values.hasTimeout },
    )
