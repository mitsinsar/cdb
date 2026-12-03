package com.mitsinsar.cdb.inspector.server

import java.net.HttpURLConnection

internal const val TOKEN_HEADER = "X-Cdb-Token"
internal const val LOOPBACK_HOST = "127.0.0.1"
internal const val GET_METHOD = "GET"
private const val LOCALHOST = "localhost"

internal sealed interface GuardVerdict {
    data object Allowed : GuardVerdict

    data class Refused(
        val status: Int,
        val message: String,
    ) : GuardVerdict
}

internal data class GuardedRequest(
    val method: String,
    val path: String,
    val host: String?,
    val token: String?,
)

internal fun guard(
    request: GuardedRequest,
    port: Int,
    token: PageToken,
): GuardVerdict =
    when {
        !isOwnHost(request.host, port) -> forbidden(ServerText.foreignHost(port))
        request.method != GET_METHOD -> GuardVerdict.Refused(HttpURLConnection.HTTP_BAD_METHOD, ServerText.ONLY_GET)
        isApiPath(request.path) && !token.matches(request.token) -> forbidden(ServerText.WRONG_TOKEN)
        else -> GuardVerdict.Allowed
    }

private fun forbidden(message: String): GuardVerdict = GuardVerdict.Refused(HttpURLConnection.HTTP_FORBIDDEN, message)

private fun isOwnHost(
    host: String?,
    port: Int,
): Boolean = host != null && (host == "$LOOPBACK_HOST:$port" || host.equals("$LOCALHOST:$port", ignoreCase = true))
