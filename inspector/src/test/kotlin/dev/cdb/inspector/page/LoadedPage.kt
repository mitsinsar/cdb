package dev.cdb.inspector.page

import dev.cdb.inspector.server.HTML_FILE
import dev.cdb.inspector.server.PageLoad
import dev.cdb.inspector.server.PageResources
import dev.cdb.inspector.server.SCRIPT_FILES
import dev.cdb.inspector.server.STYLESHEET_FILES
import dev.cdb.inspector.server.pageRouteOf

internal class LoadedPage {
    private val files = (PageResources.load(javaClass.classLoader) as PageLoad.Loaded).files
    val html = textOf(HTML_FILE)
    val stylesheets = STYLESHEET_FILES.associateWith(::textOf)
    val scripts = SCRIPT_FILES.associateWith(::textOf)

    fun allFiles(): Map<String, String> = mapOf(HTML_FILE to html) + stylesheets + scripts

    fun script(name: String): String = scripts.getValue(name)

    fun stylesheet(name: String): String = stylesheets.getValue(name)

    private fun textOf(name: String): String = files.byRoute.getValue(pageRouteOf(name)).text
}
