package com.mitsinsar.cdb.cli.open

import com.mitsinsar.cdb.protocol.request.OpenTarget
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class OpenArgumentsTest {
    @Test
    fun `reads no argument as the list`() {
        assertEquals(OpenParse.ListAll, parseOpenArguments(emptyList()))
    }

    @Test
    fun `reads a name as a route`() {
        val parse = parseOpenArguments(listOf("settings"))

        assertEquals(OpenParse.Route(OpenTarget.Route("settings", emptyMap())), parse)
    }

    @Test
    fun `reads name equals value pairs as parameters in order`() {
        val parse = parseOpenArguments(listOf("settings", "tab=privacy", "account=work"))

        val route = (parse as OpenParse.Route).target
        assertEquals(listOf("tab" to "privacy", "account" to "work"), route.parameters.toList())
    }

    @Test
    fun `splits a parameter at the first equals sign`() {
        val parse = parseOpenArguments(listOf("search", "query=a=b", "empty="))

        val expected = OpenTarget.Route("search", mapOf("query" to "a=b", "empty" to ""))
        assertEquals(OpenParse.Route(expected), parse)
    }

    @Test
    fun `reads an argument with a scheme as a link`() {
        val parse = parseOpenArguments(listOf("cdbsample://dialog"))

        assertEquals(OpenParse.Link(OpenTarget.Link("cdbsample://dialog")), parse)
    }

    @Test
    fun `refuses an empty route name`() {
        val parse = parseOpenArguments(listOf(""))

        assertEquals(OpenParse.Invalid(OpenUsageText.EMPTY_ROUTE), parse)
    }

    @Test
    fun `refuses a parameter without equals`() {
        val parse = parseOpenArguments(listOf("settings", "tab"))

        assertEquals(OpenParse.Invalid("tab is not a parameter. Write name=value, such as tab=privacy."), parse)
    }

    @Test
    fun `refuses a parameter with an empty name`() {
        val parse = parseOpenArguments(listOf("settings", "=privacy"))

        assertEquals(OpenParse.Invalid("=privacy is not a parameter. Write name=value, such as tab=privacy."), parse)
    }

    @Test
    fun `refuses a parameter given twice`() {
        val parse = parseOpenArguments(listOf("settings", "tab=privacy", "tab=general"))

        assertEquals(OpenParse.Invalid("Parameter tab is given twice."), parse)
    }

    @Test
    fun `refuses parameters after a link`() {
        val parse = parseOpenArguments(listOf("cdbsample://dialog", "tab=privacy"))

        val expected = "A link takes no parameters; put them in the link: cdbsample://dialog?tab=privacy"
        assertEquals(OpenParse.Invalid(expected), parse)
    }

    @Test
    fun `adds parameters to a link that has a query already`() {
        val parse = parseOpenArguments(listOf("cdbsample://dialog?a=1", "tab=privacy"))

        val expected = "A link takes no parameters; put them in the link: cdbsample://dialog?a=1&tab=privacy"
        assertEquals(OpenParse.Invalid(expected), parse)
    }

    @Test
    fun `refuses a link the uri parser rejects`() {
        val parse = parseOpenArguments(listOf("cdbsample:// dialog"))

        assertEquals(OpenParse.Invalid("cdbsample:// dialog is not a link: Illegal character in authority."), parse)
    }
}
