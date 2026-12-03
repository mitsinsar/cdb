package com.mitsinsar.cdb.cli.marks

import com.mitsinsar.cdb.cli.dump.nodeLine
import com.mitsinsar.cdb.protocol.json.JsonNumber
import com.mitsinsar.cdb.protocol.json.JsonObject
import com.mitsinsar.cdb.protocol.json.JsonString
import com.mitsinsar.cdb.protocol.tree.Bounds
import com.mitsinsar.cdb.protocol.tree.LayerKind
import com.mitsinsar.cdb.protocol.tree.NodeLayer
import com.mitsinsar.cdb.protocol.tree.NodeState
import com.mitsinsar.cdb.protocol.tree.UiNode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MarkListPrinterTest {
    @Test
    fun `aligns numbers and prints the dump line`() {
        val nodes = listOf(numbered(1, node("Increment")), numbered(12, node("Save")))

        val lines = MarkListPrinter.lines(nodes)

        assertEquals(listOf(" 1  ${nodeLine(node("Increment"))}", "12  ${nodeLine(node("Save"))}"), lines)
    }

    @Test
    fun `writes number and flat node fields`() {
        val json = MarkListPrinter.json(listOf(numbered(3, node("Save").copy(testTag = "save"))))

        val fields = (json.items.single() as JsonObject).fields
        assertEquals(JsonNumber(3.0), fields["number"])
        assertEquals(JsonString("push button"), fields["role"])
        assertEquals(JsonString("Save"), fields["name"])
        assertEquals(JsonString("save"), fields["testTag"])
        assertEquals(JsonNumber(0.0), fields["windowIndex"])
    }

    @Test
    fun `writes the layer in the json of a numbered element`() {
        val json = MarkListPrinter.json(listOf(numbered(1, node("Rename").copy(layer = NodeLayer(1, LayerKind.POPUP)))))

        val layer = (json.items.single() as JsonObject).fields["layer"]
        assertEquals(JsonObject(mapOf("index" to JsonNumber(1.0), "kind" to JsonString("popup"))), layer)
    }

    @Test
    fun `shows a password value masked`() {
        val password =
            node(
                "Password",
            ).copy(role = "password text", value = "***", bounds = Bounds(0.0, 233.0, 280.0, 56.0))

        val line = MarkListPrinter.lines(listOf(numbered(6, password))).single()
        val json = MarkListPrinter.json(listOf(numbered(6, password))).items.single() as JsonObject

        assertEquals("6  password text \"Password\" value=\"***\" 0,233 280x56 enabled showing", line)
        assertEquals(JsonString("***"), json.fields["value"])
    }

    private fun numbered(
        number: Int,
        node: UiNode,
    ): NumberedNode = NumberedNode(number, node, node.bounds)

    private fun node(name: String): UiNode =
        UiNode(
            role = "push button",
            name = name,
            description = null,
            states = setOf(NodeState.ENABLED, NodeState.SHOWING),
            value = null,
            bounds = Bounds(0.0, 6.0, 112.0, 36.0),
            testTag = null,
            windowIndex = 0,
            children = emptyList(),
        )
}
