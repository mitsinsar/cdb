package dev.cdb.cli.wait

import dev.cdb.cli.AwaitedText
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.text.expectedPhrase
import dev.cdb.cli.text.markText
import dev.cdb.cli.text.numberedElementText
import dev.cdb.cli.text.patternSelector
import dev.cdb.cli.text.pointText
import dev.cdb.cli.text.quoted
import dev.cdb.cli.text.roleSelector
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.TextMatch
import dev.cdb.protocol.tree.Point

internal fun awaitedBy(
    condition: ConditionDraft,
    idleSubject: String,
): String =
    when (condition) {
        is ConditionDraft.OnElement -> awaitedFor(condition.expectation, draftedElement(condition.target))
        ConditionDraft.Idle -> AwaitedText.toGoIdle(idleSubject)
    }

private fun awaitedFor(
    expectation: ElementExpectation,
    element: String,
): String =
    when (expectation) {
        ElementExpectation.Appears -> element
        ElementExpectation.Gone -> AwaitedText.toDisappear(element)
        ElementExpectation.Changes -> AwaitedText.toChange(element)
        is ElementExpectation.Holds -> AwaitedText.toHold(element, expectedPhrase(expectation.check))
    }

private fun draftedElement(target: TargetDraft): String =
    when (target) {
        is TargetDraft.Given -> awaitedElement(target.target)
        is TargetDraft.Numbered -> numberedElementText(target.number)
    }

private fun awaitedElement(target: TapTarget): String =
    when (target) {
        is TapTarget.ByText -> awaitedText(target)
        is TapTarget.ByTag -> AwaitedText.tag(quoted(target.tag))
        is TapTarget.ByRole -> roleSelector(target.role)
        is TapTarget.At -> AwaitedText.point(pointText(Point(target.x, target.y)))
        is TapTarget.ByMark -> markText(target)
    }

private fun awaitedText(target: TapTarget.ByText): String =
    when (target.match) {
        TextMatch.EXACT -> quoted(target.text)
        TextMatch.CONTAINS -> AwaitedText.containedText(quoted(target.text))
        TextMatch.REGEX -> patternSelector(target.text)
    }
