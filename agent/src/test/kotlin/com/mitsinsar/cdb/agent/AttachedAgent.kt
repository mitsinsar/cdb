package com.mitsinsar.cdb.agent

import com.sun.tools.attach.VirtualMachine

fun attachAgent(
    pid: Long,
    agentJar: String,
    options: String,
) {
    val machine = VirtualMachine.attach(pid.toString())
    try {
        machine.loadAgent(agentJar, options)
    } finally {
        machine.detach()
    }
}
