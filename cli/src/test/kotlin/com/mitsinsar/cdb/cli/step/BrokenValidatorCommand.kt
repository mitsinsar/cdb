package com.mitsinsar.cdb.cli.step

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.validate
import org.junit.jupiter.api.Assertions.fail

internal class BrokenValidatorCommand : CliktCommand(name = "broken") {
    private val count by option("--count").validate { value -> error("the validator broke on $value") }

    override fun run() {
        fail<Unit>("$commandName ran with ${count.orEmpty()}")
    }
}
