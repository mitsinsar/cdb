package dev.cdb.cli.screenshot.element

import dev.cdb.cli.CommandFailure
import dev.cdb.cli.screenshot.PngSave
import dev.cdb.cli.screenshot.savePng
import java.nio.file.Path

internal sealed interface ElementSave {
    class Saved(
        val path: Path,
        val cropped: CroppedElement,
    ) : ElementSave

    data class Failed(
        val failure: CommandFailure,
    ) : ElementSave
}

internal fun saveElementShot(
    outcome: ElementShotOutcome,
    output: Path,
): ElementSave {
    val cropped =
        when (outcome) {
            is ElementShotOutcome.Failed -> return ElementSave.Failed(outcome.failure)
            is ElementShotOutcome.Cropped -> outcome.cropped
        }
    return when (val saved = savePng(cropped.picture.png, output)) {
        is PngSave.Saved -> ElementSave.Saved(saved.path, cropped)
        is PngSave.Failed -> ElementSave.Failed(saved.failure)
    }
}
