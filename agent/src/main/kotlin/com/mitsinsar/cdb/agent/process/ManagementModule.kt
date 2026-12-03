package com.mitsinsar.cdb.agent.process

private const val MANAGEMENT_MODULE = "java.management"

internal fun isManagementModulePresent(): Boolean = ModuleLayer.boot().findModule(MANAGEMENT_MODULE).isPresent
