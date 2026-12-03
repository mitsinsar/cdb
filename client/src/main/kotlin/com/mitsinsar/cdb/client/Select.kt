package com.mitsinsar.cdb.client

import com.mitsinsar.cdb.protocol.request.TapTarget
import com.mitsinsar.cdb.protocol.request.TextMatch

object Select {
    @JvmStatic
    fun text(text: String): TapTarget = TapTarget.ByText(text, TextMatch.EXACT, index = null)

    @JvmStatic
    fun textContaining(text: String): TapTarget = TapTarget.ByText(text, TextMatch.CONTAINS, index = null)

    @JvmStatic
    fun tag(tag: String): TapTarget = TapTarget.ByTag(tag, index = null)

    @JvmStatic
    fun role(role: String): TapTarget = TapTarget.ByRole(role, index = null)
}
