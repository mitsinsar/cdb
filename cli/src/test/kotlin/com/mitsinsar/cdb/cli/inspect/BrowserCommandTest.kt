package com.mitsinsar.cdb.cli.inspect

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private const val ADDRESS = "http://127.0.0.1:53121/#token=abc"

class BrowserCommandTest {
    @Test
    fun `opens with open on macos`() {
        assertEquals(listOf("open", ADDRESS), browserCommandFor("Mac OS X", ADDRESS))
    }

    @Test
    fun `opens with rundll32 on windows`() {
        assertEquals(
            listOf("rundll32", "url.dll,FileProtocolHandler", ADDRESS),
            browserCommandFor("Windows 11", ADDRESS),
        )
    }

    @Test
    fun `opens with xdg-open on linux`() {
        assertEquals(listOf("xdg-open", ADDRESS), browserCommandFor("Linux", ADDRESS))
    }

    @Test
    fun `opens with xdg-open on an unknown system`() {
        assertEquals(listOf("xdg-open", ADDRESS), browserCommandFor("SunOS", ADDRESS))
    }
}
