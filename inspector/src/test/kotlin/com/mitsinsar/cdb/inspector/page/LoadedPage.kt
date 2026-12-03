package com.mitsinsar.cdb.inspector.page

import com.mitsinsar.cdb.inspector.server.HTML_FILE
import com.mitsinsar.cdb.inspector.server.PageLoad
import com.mitsinsar.cdb.inspector.server.PageResources
import com.mitsinsar.cdb.inspector.server.SCRIPT_FILES
import com.mitsinsar.cdb.inspector.server.STYLESHEET_FILES
import com.mitsinsar.cdb.inspector.server.pageRouteOf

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
