package com.mitsinsar.cdb.inspector.view

import com.mitsinsar.cdb.inspector.sampleCaptured
import com.mitsinsar.cdb.inspector.sampleNode
import com.mitsinsar.cdb.inspector.sampleWindow
import com.mitsinsar.cdb.inspector.sampleWording
import com.mitsinsar.cdb.protocol.json.toJsonText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SnapshotViewJsonTest {
    @Test
    fun `writes a captured view`() {
        val captured = sampleCaptured(sampleWindow(sampleNode("unknown"))).copy(notes = listOf("Partial."))

        val json = capturedJson(snapshotViewOf(captured, sampleWording)).toJsonText()

        val area = """{"left":1.11,"top":5,"width":4.44,"height":7.5}"""
        val place = """["Bounds","10.0,20.0 40.0x30.0"],["Visible part","10.0,20.0 40.0x30.0"],["Window","0"]"""
        val expected =
            """{"state":"captured","app":"Sample (pid 4812)","window":{"index":0,"title":"Sample"},""" +
                """"image":{"pngBase64":"iVBORw0KGgo=","width":1800,"height":800,"scale":2,""" +
                """"method":"skiko_snapshot"},""" +
                """"durationMs":118,"isTreeComplete":true,"notes":["Partial."],"nodes":[""" +
                """{"id":0,"path":"","depth":0,"line":"frame Sample","isShowing":true,"area":$area,"problem":null,""" +
                """"properties":[["Role","frame"],["Name","Sample"],["States","enabled showing"],$place]},""" +
                """{"id":1,"path":"0","depth":1,"line":"unknown","isShowing":true,"area":$area,""" +
                """"problem":"unnamedElement",""" +
                """"properties":[["Role","unknown"],["States","enabled showing"],$place]}],""" +
                """"hitOrder":[1,0],"findings":[{"id":1,"problem":"unnamedElement",""" +
                """"text":"Element with no name: fine if it is only decorative."}],""" +
                """"summary":"Every control has a label. """ +
                """1 element has no name, which is fine if it is only decorative."}"""
        assertEquals(expected, json)
    }

    @Test
    fun `writes null for a row with no area or problem`() {
        val empty = sampleNode("label", name = "Empty").copy(bounds = sampleNode("label").bounds.copy(width = 0.0))

        val json = capturedJson(snapshotViewOf(sampleCaptured(sampleWindow(empty)), sampleWording)).toJsonText()

        assertTrue(""""line":"label Empty","isShowing":true,"area":null,"problem":null""" in json, json)
    }

    @Test
    fun `writes the no window state`() {
        val json = noWindowJson("No window is showing in Sample (pid 4812).").toJsonText()

        assertEquals("""{"state":"noWindow","message":"No window is showing in Sample (pid 4812)."}""", json)
    }

    @Test
    fun `writes the failed state`() {
        val json = failedJson("No app is running.").toJsonText()

        assertEquals("""{"state":"failed","message":"No app is running."}""", json)
    }
}
