package com.mitsinsar.cdb.agent.tree

import java.util.Locale
import javax.accessibility.AccessibleRole

private const val UNKNOWN_ROLE = "unknown"

internal fun roleNameOf(role: AccessibleRole?): String = role?.toDisplayString(Locale.ENGLISH) ?: UNKNOWN_ROLE
