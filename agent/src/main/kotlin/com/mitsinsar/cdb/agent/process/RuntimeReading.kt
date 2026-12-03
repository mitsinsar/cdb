package com.mitsinsar.cdb.agent.process

import com.mitsinsar.cdb.protocol.process.RuntimeFacts
import java.lang.management.RuntimeMXBean

private const val JAVA_VERSION_PROPERTY = "java.version"
private const val JAVA_VENDOR_PROPERTY = "java.vendor"
private const val VM_NAME_PROPERTY = "java.vm.name"
private const val VM_VERSION_PROPERTY = "java.vm.version"
private const val VM_VENDOR_PROPERTY = "java.vm.vendor"
private const val OS_NAME_PROPERTY = "os.name"
private const val OS_VERSION_PROPERTY = "os.version"
private const val OS_ARCH_PROPERTY = "os.arch"

internal fun readRuntimeFacts(
    runtime: RuntimeMXBean,
    property: (String) -> String?,
    processors: Int,
): RuntimeFacts =
    RuntimeFacts(
        javaVersion = property(JAVA_VERSION_PROPERTY),
        javaVendor = property(JAVA_VENDOR_PROPERTY),
        vmName = property(VM_NAME_PROPERTY),
        vmVersion = property(VM_VERSION_PROPERTY),
        vmVendor = property(VM_VENDOR_PROPERTY),
        osName = property(OS_NAME_PROPERTY),
        osVersion = property(OS_VERSION_PROPERTY),
        osArch = property(OS_ARCH_PROPERTY),
        processors = processors,
        startTimeMs = runtime.startTime,
        uptimeMs = runtime.uptime,
    )
