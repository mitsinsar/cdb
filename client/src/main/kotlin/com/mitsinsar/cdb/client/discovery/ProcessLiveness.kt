package com.mitsinsar.cdb.client.discovery

import com.mitsinsar.cdb.client.InternalCdbApi

@InternalCdbApi
fun isProcessAlive(pid: Long): Boolean = ProcessHandle.of(pid).map { handle -> handle.isAlive }.orElse(false)
