package com.mitsinsar.cdb.cli.script

import java.io.IOException
import java.nio.charset.CharacterCodingException
import java.nio.file.AccessDeniedException
import java.nio.file.NoSuchFileException

internal fun unreadableReason(error: IOException): String =
    when (error) {
        is NoSuchFileException -> ScriptRefusalText.NO_SUCH_FILE
        is AccessDeniedException -> ScriptRefusalText.ACCESS_DENIED
        is CharacterCodingException -> ScriptRefusalText.NOT_UTF_8
        else -> error.message ?: error.javaClass.simpleName
    }
