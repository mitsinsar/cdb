package com.mitsinsar.cdb.agent

import com.mitsinsar.cdb.agent.edt.EdtRunner
import com.mitsinsar.cdb.agent.input.ShortcutRouter

internal data class ContentSources(
    val edtRunner: EdtRunner,
    val recomposition: RecompositionSources,
    val shortcutRouter: Lazy<ShortcutRouter>,
)
