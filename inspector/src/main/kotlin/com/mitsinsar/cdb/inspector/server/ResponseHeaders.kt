package com.mitsinsar.cdb.inspector.server

internal const val CONTENT_SECURITY_POLICY =
    "default-src 'none'; script-src 'self'; style-src 'self'; img-src data:; connect-src 'self'; " +
        "base-uri 'none'; form-action 'none'; frame-ancestors 'none'"

internal const val JSON_CONTENT_TYPE = "application/json; charset=utf-8"
internal const val HTML_CONTENT_TYPE = "text/html; charset=utf-8"
internal const val CSS_CONTENT_TYPE = "text/css; charset=utf-8"
internal const val SCRIPT_CONTENT_TYPE = "text/javascript; charset=utf-8"

internal const val CONTENT_TYPE_HEADER = "Content-Type"
internal const val ALLOW_HEADER = "Allow"

internal val SECURITY_HEADERS: Map<String, String> =
    mapOf(
        "Content-Security-Policy" to CONTENT_SECURITY_POLICY,
        "X-Content-Type-Options" to "nosniff",
        "Referrer-Policy" to "no-referrer",
        "Cache-Control" to "no-store",
    )
