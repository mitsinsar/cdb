package com.mitsinsar.cdb.agent.tree

import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import java.awt.IllegalComponentStateException
import java.awt.Point
import java.lang.reflect.Proxy
import java.util.concurrent.TimeUnit
import javax.accessibility.Accessible
import javax.accessibility.AccessibleComponent
import javax.swing.JButton
import javax.swing.JMenu
import javax.swing.JMenuBar
import javax.swing.JMenuItem
import javax.swing.JPanel

private const val TEST_TIMEOUT_SECONDS = 10L
private const val WALK_TIMEOUT_MS = 1_000L
private const val CLOCK_STEP_NANOS = 1_000_000L
private const val CHILDREN_PER_NODE = 2

class AccessibleTreeWalkerTest {
    @Test
    @Timeout(TEST_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    fun `stops walking a tree that cycles back on itself`() {
        val first = CyclicNode()
        val second = CyclicNode()
        first.next = second
        second.next = first

        val root = walk(first.accessible, frozenClock())

        assertEquals(2, countNodes(root))
    }

    @Test
    @Timeout(TEST_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    fun `stops walking when the node budget is spent`() {
        val root = walk(endlessTree(), frozenClock())

        assertEquals(MAX_TREE_NODES, countNodes(root))
    }

    @Test
    @Timeout(TEST_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    fun `stops walking when the deadline passes`() {
        val root = walk(endlessTree(), advancingClock())

        assertTrue(countNodes(root) < MAX_TREE_NODES, "Nodes read: ${countNodes(root)}")
    }

    @Test
    @Timeout(TEST_TIMEOUT_SECONDS, unit = TimeUnit.SECONDS)
    fun `reports the walk incomplete when the budget cuts it short`() {
        val walker = walkerFor(frozenClock())

        walker.walk(WalkTarget(endlessTree(), windowIndex = 0, windowOrigin = Point(0, 0)))

        assertFalse(walker.isComplete)
    }

    @Test
    fun `reports the walk complete when every node is read`() {
        val walker = walkerFor(frozenClock())
        val root = FakeAccessible { List(CHILDREN_PER_NODE) { FakeAccessible { emptyList() } } }

        walker.walk(WalkTarget(root, windowIndex = 0, windowOrigin = Point(0, 0)))

        assertTrue(walker.isComplete)
    }

    @Test
    fun `reports the walk complete when it stops at a cycle`() {
        val first = CyclicNode()
        val second = CyclicNode()
        first.next = second
        second.next = first
        val walker = walkerFor(frozenClock())

        walker.walk(WalkTarget(first.accessible, windowIndex = 0, windowOrigin = Point(0, 0)))

        assertTrue(walker.isComplete)
    }

    @Test
    fun `keeps a node whose screen location cannot be read`() {
        val leaf = FakeAccessible { emptyList() }
        val root = FakeAccessible(componentWithoutLocation()) { listOf(leaf) }

        val node = walk(root, frozenClock())

        assertEquals(2, countNodes(node))
    }

    @Test
    fun `marks nodes in the menu bar`() {
        val view = JMenu("View")
        view.add(JMenuItem("Work"))
        val menuBar = JMenuBar()
        menuBar.add(view)
        val content = JPanel()
        content.add(menuBar)
        content.add(JButton("Save"))

        val root = walk(content, frozenClock())

        val markedNames = allNodesUnder(root).filter { node -> NodeState.IN_MENU_BAR in node.states }.map(UiNode::name)
        assertEquals(listOf("View", "Work"), markedNames)
    }

    private fun allNodesUnder(node: UiNode?): List<UiNode> {
        if (node == null) return emptyList()
        return flatten(node)
    }

    private fun componentWithoutLocation(): AccessibleComponent =
        Proxy.newProxyInstance(javaClass.classLoader, arrayOf(AccessibleComponent::class.java)) { _, method, _ ->
            if (method.name == "getLocationOnScreen") throw IllegalComponentStateException("not showing")
            null
        } as AccessibleComponent

    private fun walk(
        root: Accessible,
        nanoTime: () -> Long,
    ): UiNode? = walkerFor(nanoTime).walk(WalkTarget(root, windowIndex = 0, windowOrigin = Point(0, 0)))

    private fun walkerFor(nanoTime: () -> Long): AccessibleTreeWalker {
        val answerDeadlineNanos = nanoTime() + TimeUnit.MILLISECONDS.toNanos(WALK_TIMEOUT_MS)
        return AccessibleTreeWalker(NoComposeSemantics, WalkBudget.endingBefore(answerDeadlineNanos, nanoTime))
    }

    private fun endlessTree(): Accessible = FakeAccessible { List(CHILDREN_PER_NODE) { endlessTree() } }

    private fun frozenClock(): () -> Long = { 0L }

    private fun advancingClock(): () -> Long {
        var now = 0L
        return {
            now += CLOCK_STEP_NANOS
            now
        }
    }

    private fun countNodes(node: UiNode?): Int {
        if (node == null) return 0
        return 1 + node.children.sumOf(::countNodes)
    }

    private object NoComposeSemantics : SemanticsReader {
        override val isSemanticsUnavailable = true

        override fun read(accessible: Accessible): NodeSemantics = NodeSemantics.NotCompose
    }

    private class CyclicNode {
        var next: CyclicNode? = null
        val accessible: Accessible = FakeAccessible { List(CHILDREN_PER_NODE) { checkNotNull(next).accessible } }
    }
}
