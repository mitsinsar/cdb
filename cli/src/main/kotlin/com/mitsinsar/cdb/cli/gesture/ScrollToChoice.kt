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
    return ScrollToChoice.Invalid(conflictText(toName, conflict))
}

private fun conflictText(
    toName: String,
    flag: TypedScrollFlag,
): String {
    val toForm = flag.toForm ?: return ScrollToText.conflict(toName, flag.name)
    return ScrollToText.conflictWithToForm(flag.name, toName, toForm)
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
        modifierFlag(names.until.contains, names.to.contains, values.isContains),
        modifierFlag(names.until.regex, names.to.regex, values.isRegex),
        modifierFlag(names.until.role, names.to.role, values.hasRole),
        containerFlag?.let { flag -> TypedScrollFlag(flag) },
        TypedScrollFlag(names.steps).takeIf { values.hasSteps },
        TypedScrollFlag(names.timeout).takeIf { values.hasTimeout },
    )

private fun modifierFlag(
    untilName: String,
    toName: String,
    isGiven: Boolean,
): TypedScrollFlag? = TypedScrollFlag(untilName, toName).takeIf { isGiven && untilName != toName }
