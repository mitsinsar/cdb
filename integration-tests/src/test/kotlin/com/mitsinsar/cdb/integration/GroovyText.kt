package com.mitsinsar.cdb.integration

fun groovyQuoted(text: String): String = "'" + text.replace("\\", "\\\\").replace("'", "\\'") + "'"
