package com.mitsinsar.cdb.cli.check

import com.mitsinsar.cdb.protocol.request.ElementCheck

internal fun chooseAssertCheck(
    flags: CheckFlagValues,
    isIndexGiven: Boolean,
    names: AssertCheckNames,
): CheckChoice {
    val choice = chooseCheck(flags, names.check)
    if (choice != CheckChoice.Chosen(ElementCheck.Gone) || !isIndexGiven) return choice
    return CheckChoice.Invalid(CheckRefusalText.goneTakesNoIndex(names))
}
