package dev.cdb.cli

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.requireObject
import com.github.ajalt.clikt.parameters.groups.provideDelegate

internal data class ResolvedOptions(
    val app: String?,
    val json: Boolean,
)

internal abstract class AppCommand(
    name: String,
) : CliktCommand(name = name) {
    private val ownOptions by AppOptions()
    private val rootOptions by requireObject<AppOptions>()

    protected val options: ResolvedOptions
        get() = ResolvedOptions(app = ownOptions.app ?: rootOptions.app, json = ownOptions.json || rootOptions.json)
}
