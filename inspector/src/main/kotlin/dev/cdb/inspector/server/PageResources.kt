package dev.cdb.inspector.server

private const val PAGE_FOLDER = "dev/cdb/inspector/page/"
private const val HTML_FILE = "index.html"
private const val STYLESHEET_FILE = "inspector.css"
private const val SCRIPT_FILE = "inspector.js"

internal sealed interface PageLoad {
    data class Loaded(
        val files: PageFiles,
    ) : PageLoad

    data class Missing(
        val file: String,
    ) : PageLoad
}

internal object PageResources {
    fun load(classLoader: ClassLoader): PageLoad {
        val html = textOf(classLoader, HTML_FILE) ?: return PageLoad.Missing(HTML_FILE)
        val stylesheet = textOf(classLoader, STYLESHEET_FILE) ?: return PageLoad.Missing(STYLESHEET_FILE)
        val script = textOf(classLoader, SCRIPT_FILE) ?: return PageLoad.Missing(SCRIPT_FILE)
        return PageLoad.Loaded(PageFiles(html, stylesheet, script))
    }

    private fun textOf(
        classLoader: ClassLoader,
        file: String,
    ): String? =
        classLoader.getResourceAsStream(PAGE_FOLDER + file)?.use { stream ->
            stream.readBytes().toString(Charsets.UTF_8)
        }
}
