package dev.cdb.inspector.server

private const val PAGE_FOLDER = "dev/cdb/inspector/page/"
internal const val HTML_FILE = "index.html"
internal val STYLESHEET_FILES = listOf("inspector.css")
internal val SCRIPT_FILES = listOf("inspector.js")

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
        val loaded = mutableMapOf<String, PageFile>()
        for ((name, contentType) in contentTypeByFile()) {
            val text = textOf(classLoader, name) ?: return PageLoad.Missing(name)
            loaded[pageRouteOf(name)] = PageFile(contentType, text)
        }
        return PageLoad.Loaded(PageFiles(loaded))
    }

    private fun contentTypeByFile(): List<Pair<String, String>> =
        listOf(HTML_FILE to HTML_CONTENT_TYPE) +
            STYLESHEET_FILES.map { name -> name to CSS_CONTENT_TYPE } +
            SCRIPT_FILES.map { name -> name to SCRIPT_CONTENT_TYPE }

    private fun textOf(
        classLoader: ClassLoader,
        file: String,
    ): String? =
        classLoader.getResourceAsStream(PAGE_FOLDER + file)?.use { stream ->
            stream.readBytes().toString(Charsets.UTF_8)
        }
}
