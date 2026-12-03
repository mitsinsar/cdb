package com.mitsinsar.cdb.cli.step

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.CoreCliktCommand
import com.github.ajalt.clikt.parsers.CommandInvocation
import com.github.ajalt.clikt.parsers.CommandLineParser
import com.mitsinsar.cdb.cli.adoptCommandContext
import com.mitsinsar.cdb.cli.isUsageError
import com.mitsinsar.cdb.cli.launch.ATTACH_FLAG

internal val NOT_A_STEP = setOf("run", "shell", "mcp", "inspect")

internal sealed interface StepCheckResult {
    data class Valid(
        val commandName: String,
    ) : StepCheckResult

    data class NotAStep(
        val commandName: String,
    ) : StepCheckResult

    data class Attaching(
        val commandName: String,
    ) : StepCheckResult

    data class Unusable(
        val error: CliktError,
        val tree: CliktCommand,
    ) : StepCheckResult

    data class Broken(
        val error: Exception,
    ) : StepCheckResult
}

internal class StepCheck(
    private val stepTree: () -> CliktCommand,
) {
    fun check(words: List<String>): StepCheckResult {
        val tree = stepTree()
        return runCatching { checkParsed(tree, CommandLineParser.parse(tree, words).invocation) }
            .getOrElse { failure -> failureResult(failure, tree) }
    }

    private fun checkParsed(
        tree: CliktCommand,
        root: CommandInvocation<CoreCliktCommand>,
    ): StepCheckResult {
        val chain = chainOf(root)
        val commandName = chain.getOrNull(1)?.command?.commandName ?: tree.commandName
        if (commandName in NOT_A_STEP) return StepCheckResult.NotAStep(commandName)
        return try {
            chain.forEach(::finalize)
            validOrAttaching(chain, commandName)
        } catch (error: CliktError) {
            finalizeFailure(error, tree, commandName)
        }
    }
}

private fun chainOf(root: CommandInvocation<CoreCliktCommand>): List<CommandInvocation<CoreCliktCommand>> =
    generateSequence(root) { invocation -> invocation.subcommandInvocations.firstOrNull() }.toList()

// Clikt finalizes eager options such as --help before the others, so "key --help" prints help instead of failing.
private fun finalize(invocation: CommandInvocation<CoreCliktCommand>) {
    CommandLineParser.finalizeEagerOptions(invocation)
    CommandLineParser.finalizeCommand(invocation)
}

private fun validOrAttaching(
    chain: List<CommandInvocation<CoreCliktCommand>>,
    commandName: String,
): StepCheckResult {
    if (chain.any(::isAttaching)) return StepCheckResult.Attaching(commandName)
    return StepCheckResult.Valid(commandName)
}

private fun isAttaching(invocation: CommandInvocation<CoreCliktCommand>): Boolean =
    invocation.optionInvocations.any { (option, given) -> ATTACH_FLAG in option.names && given.isNotEmpty() }

// A converter or validator may throw anything; the script or shell checking the step must not end with it.
private fun failureResult(
    failure: Throwable,
    tree: CliktCommand,
): StepCheckResult =
    when (failure) {
        is CliktError -> unusable(failure, tree)
        is InterruptedException -> throw failure
        is Exception -> StepCheckResult.Broken(failure)
        else -> throw failure
    }

private fun finalizeFailure(
    error: CliktError,
    tree: CliktCommand,
    commandName: String,
): StepCheckResult {
    if (isUsageError(error)) return unusable(error, tree)
    return StepCheckResult.Valid(commandName)
}

private fun unusable(
    error: CliktError,
    tree: CliktCommand,
): StepCheckResult {
    adoptCommandContext(error)
    return StepCheckResult.Unusable(error, tree)
}
