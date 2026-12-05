@file:OptIn(InternalCdbApi::class)

package com.mitsinsar.cdb.integration

import com.mitsinsar.cdb.client.InternalCdbApi
import com.mitsinsar.cdb.client.connection.AgentClient
import com.mitsinsar.cdb.client.connection.ClientResult
import com.mitsinsar.cdb.protocol.request.Command
import com.mitsinsar.cdb.protocol.request.ElementCheck
import com.mitsinsar.cdb.protocol.request.WaitCondition
import com.mitsinsar.cdb.protocol.response.CommandResult
import com.mitsinsar.cdb.protocol.response.WaitOutcome
import com.mitsinsar.cdb.protocol.tree.CHECK_BOX_ROLE
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.RADIO_BUTTON_ROLE
import com.mitsinsar.cdb.protocol.tree.SWITCH_ROLE
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import java.nio.file.Path
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

private const val TOGGLES_PROPERTY = "cdb.sample.toggles"
private const val CHECKBOX_LABEL = "Stay signed in"
private const val SWITCH_LABEL = "Wi-Fi"
private const val TRI_STATE_LABEL = "Select all"
private const val SMALL_LABEL = "Small"
private const val LARGE_LABEL = "Large"
private const val CHECKBOX_CHECKED_LINE = "cdb-sample: toggle Stay signed in checked"
private const val TOGGLE_TIMEOUT_MS = 10_000L
private const val WAIT_STARTED_MS = 500L

private data class ToggleSpec(
    val role: String,
    val label: String,
    val state: NodeState,
)

class ToggleStateTest {
    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `shows compose toggles with role, label and state`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val toggles =
            withToggles(sample, cdbHome) { app ->
                awaitToggle(app, LARGE_LABEL)
                dumpNodes(app).filter { node -> node.role in toggleRoles && node.name in toggleLabels }.map(::specOf)
            }

        val expected =
            listOf(
                ToggleSpec(CHECK_BOX_ROLE, CHECKBOX_LABEL, NodeState.UNCHECKED),
                ToggleSpec(SWITCH_ROLE, SWITCH_LABEL, NodeState.CHECKED),
                ToggleSpec(CHECK_BOX_ROLE, TRI_STATE_LABEL, NodeState.MIXED),
                ToggleSpec(RADIO_BUTTON_ROLE, SMALL_LABEL, NodeState.UNCHECKED),
                ToggleSpec(RADIO_BUTTON_ROLE, LARGE_LABEL, NodeState.UNCHECKED),
            )
        assertEquals(expected, toggles)
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `checks a checkbox by its label`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        withToggles(sample, cdbHome) { app ->
            awaitToggle(app, CHECKBOX_LABEL)

            val tapped = app.client.send(tapText(CHECKBOX_LABEL))

            assertInstanceOf(CommandResult.Tapped::class.java, successOf(tapped), "Tap answered $tapped")
            assertEquals(CHECKBOX_CHECKED_LINE, app.awaitOutputLine(CHECKBOX_CHECKED_LINE))
            val asserted = awaitChecked(app)
            assertInstanceOf(CommandResult.Asserted::class.java, successOf(asserted), "Assert answered $asserted")
            assertFalse(hasSecondLine(app, CHECKBOX_CHECKED_LINE), "The check box was tapped more than once")
        }
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `waits for a switch to turn off`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withToggles(sample, cdbHome) { app ->
                val switch = awaitToggle(app, SWITCH_LABEL)
                assertTrue(NodeState.CHECKED in switch.states, "The switch started off: ${switch.states}")
                AgentClient(app.portFile).use { waitingClient ->
                    val condition = WaitCondition.Holds(byText(SWITCH_LABEL), isNotCheckedCheck)
                    val pending = CompletableFuture.supplyAsync { waitingClient.send(waitFor(condition)) }
                    assertThrows(TimeoutException::class.java, {
                        pending.get(WAIT_STARTED_MS, TimeUnit.MILLISECONDS)
                    }, "The wait ended while the switch was still on")
                    app.client.send(tapText(SWITCH_LABEL))
                    pending.get(WAIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                }
            }

        val found = waitedOf(result) as? WaitOutcome.Found
        assertEquals(SWITCH_LABEL, found?.node?.name, "Result: $result")
        assertEquals(true, found?.node?.states?.contains(NodeState.UNCHECKED), "Result: $result")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `shows a tri-state box as mixed`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val states = withToggles(sample, cdbHome) { app -> awaitToggle(app, TRI_STATE_LABEL).states }

        assertEquals(true, states.contains(NodeState.MIXED), "States: $states")
        assertFalse(states.contains(NodeState.CHECKED), "A mixed box is also checked: $states")
        assertFalse(states.contains(NodeState.UNCHECKED), "A mixed box is also unchecked: $states")
    }

    @ParameterizedTest
    @MethodSource(SAMPLE_APPS_SOURCE)
    fun `passes an unchecked check on a mixed box`(
        sample: SampleAppBuild,
        @TempDir cdbHome: Path,
    ) {
        val result =
            withToggles(sample, cdbHome) { app ->
                awaitToggle(app, TRI_STATE_LABEL)
                app.client.send(Command.Assert(byText(TRI_STATE_LABEL), isNotCheckedCheck, window = null))
            }

        assertInstanceOf(CommandResult.Asserted::class.java, successOf(result), "Assert answered $result")
    }

    private val toggleLabels = setOf(CHECKBOX_LABEL, SWITCH_LABEL, TRI_STATE_LABEL, SMALL_LABEL, LARGE_LABEL)
    private val toggleRoles = setOf(CHECK_BOX_ROLE, SWITCH_ROLE, RADIO_BUTTON_ROLE)
    private val isCheckedCheck = ElementCheck.HasState(NodeState.CHECKED, isExpected = true)
    private val isNotCheckedCheck = ElementCheck.HasState(NodeState.CHECKED, isExpected = false)

    private fun awaitChecked(app: SampleAppProcess): ClientResult {
        val checkedCondition = WaitCondition.Holds(byText(CHECKBOX_LABEL), isCheckedCheck)
        val waited = app.client.send(waitFor(checkedCondition, WaitOptions(timeoutMs = TOGGLE_TIMEOUT_MS)))
        assertInstanceOf(WaitOutcome.Found::class.java, waitedOf(waited), "Wait answered $waited")
        return app.client.send(Command.Assert(byText(CHECKBOX_LABEL), isCheckedCheck, window = null))
    }

    private fun specOf(node: UiNode): ToggleSpec {
        val state = node.states.firstOrNull { state -> state in toggleStates }
        return ToggleSpec(node.role, node.name.orEmpty(), checkNotNull(state) { "No toggle state on $node" })
    }

    private val toggleStates = setOf(NodeState.CHECKED, NodeState.UNCHECKED, NodeState.MIXED)

    private fun awaitToggle(
        app: SampleAppProcess,
        label: String,
    ): UiNode {
        val toggle =
            awaitValue(TOGGLE_TIMEOUT_MS) {
                dumpNodes(app).firstOrNull { node -> node.role in toggleRoles && node.name == label }
            }
        return checkNotNull(toggle) { "The sample showed no toggle \"$label\" within $TOGGLE_TIMEOUT_MS ms" }
    }

    private fun <T> withToggles(
        sample: SampleAppBuild,
        cdbHome: Path,
        action: (SampleAppProcess) -> T,
    ): T {
        val options = SampleAppOptions(systemProperties = mapOf(TOGGLES_PROPERTY to "true"))
        return SampleAppProcess.start(sample, cdbHome, options).use { app ->
            app.awaitReady()
            action(app)
        }
    }
}
