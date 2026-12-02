package dev.cdb.client.discovery

import dev.cdb.client.InternalCdbApi

@InternalCdbApi
fun isProcessAlive(pid: Long): Boolean = ProcessHandle.of(pid).map { handle -> handle.isAlive }.orElse(false)
