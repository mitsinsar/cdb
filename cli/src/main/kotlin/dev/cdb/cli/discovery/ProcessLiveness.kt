package dev.cdb.cli.discovery

fun isProcessAlive(pid: Long): Boolean = ProcessHandle.of(pid).map { handle -> handle.isAlive }.orElse(false)
