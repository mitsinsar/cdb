package dev.cdb.cli.wait

import dev.cdb.cli.CommandDraft
import dev.cdb.cli.draftWith
import dev.cdb.cli.marks.TargetDraft
import dev.cdb.cli.readyDraft
import dev.cdb.protocol.request.Command
import dev.cdb.protocol.request.ElementCheck
import dev.cdb.protocol.request.TapTarget
import dev.cdb.protocol.request.WaitCondition

internal sealed interface ElementExpectation {
    data object Appears : ElementExpectation

    data object Gone : ElementExpectation

    data object Changes : ElementExpectation

    data class Holds(
        val check: ElementCheck,
    ) : ElementExpectation
}

internal sealed interface ConditionDraft {
    data object Idle : ConditionDraft

    data class OnElement(
        val target: TargetDraft,
        val expectation: ElementExpectation,
    ) : ConditionDraft
}

internal fun waitDraftOf(
    condition: ConditionDraft,
    build: (WaitCondition) -> Command.Wait,
): CommandDraft =
    when (condition) {
        ConditionDraft.Idle -> {
            readyDraft(build(WaitCondition.Idle))
        }

        is ConditionDraft.OnElement -> {
            draftWith(condition.target) { resolved -> build(conditionOn(resolved, condition)) }
        }
    }

internal fun conditionDraftOf(condition: WaitCondition): ConditionDraft =
    when (condition) {
        is WaitCondition.Appears -> onGiven(condition.target, ElementExpectation.Appears)
        is WaitCondition.Gone -> onGiven(condition.target, ElementExpectation.Gone)
        is WaitCondition.Changes -> onGiven(condition.target, ElementExpectation.Changes)
        is WaitCondition.Holds -> onGiven(condition.target, ElementExpectation.Holds(condition.check))
        WaitCondition.Idle -> ConditionDraft.Idle
    }

private fun conditionOn(
    target: TapTarget,
    condition: ConditionDraft.OnElement,
): WaitCondition =
    when (val expectation = condition.expectation) {
        ElementExpectation.Appears -> WaitCondition.Appears(target)
        ElementExpectation.Gone -> WaitCondition.Gone(target)
        ElementExpectation.Changes -> WaitCondition.Changes(target)
        is ElementExpectation.Holds -> WaitCondition.Holds(target, expectation.check)
    }

private fun onGiven(
    target: TapTarget,
    expectation: ElementExpectation,
): ConditionDraft = ConditionDraft.OnElement(TargetDraft.Given(target), expectation)
