package com.mitsinsar.cdb.cli.wait

import com.mitsinsar.cdb.cli.AwaitedText
import com.mitsinsar.cdb.cli.input.draftedElement
import com.mitsinsar.cdb.cli.text.expectedPhrase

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
