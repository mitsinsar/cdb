package com.mitsinsar.cdb.cli.attach

import com.sun.tools.attach.AgentInitializationException
import com.sun.tools.attach.AgentLoadException
import com.sun.tools.attach.AttachNotSupportedException
import com.sun.tools.attach.VirtualMachine
import java.io.IOException

private const val SPECIFICATION_VERSION_PROPERTY = "java.specification.version"

internal class JdkAttach : JvmAttach {
    override fun listJvms(): JvmListing =
        JvmListing.Listed(
            VirtualMachine.list().map { descriptor ->
                attachableJvmOf(descriptor.id().toLong(), descriptor.displayName())
            },
        )

    override fun loadAgent(load: AgentLoad): LoadOutcome =
        try {
            attachAndLoad(load)
        } catch (error: AttachNotSupportedException) {
            LoadOutcome.Refused(refusalOf(error.message))
        } catch (error: AgentLoadException) {
            LoadOutcome.Refused(refusalOf(error.message))
        } catch (error: IOException) {
            LoadOutcome.Refused(refusalOf(error.message))
        } catch (ignoredDetail: AgentInitializationException) {
            LoadOutcome.Refused(AttachRefusal.AgentFailedToInitialize)
        }

    private fun attachAndLoad(load: AgentLoad): LoadOutcome {
        val machine = VirtualMachine.attach(load.pid.toString())
        try {
            return loadInto(machine, load)
        } finally {
            detachQuietly(machine)
        }
    }

    private fun detachQuietly(machine: VirtualMachine) {
        // A failing detach must not replace the load's result or the real refusal.
        try {
            machine.detach()
        } catch (ignoredDetail: IOException) {
            return
        }
    }

    private fun loadInto(
        machine: VirtualMachine,
        load: AgentLoad,
    ): LoadOutcome {
        val targetVersion = javaVersionOf(machine.systemProperties.getProperty(SPECIFICATION_VERSION_PROPERTY))
        val agentRelease = load.agentJavaRelease
        if (targetVersion != null && agentRelease != null && targetVersion < agentRelease) {
            return LoadOutcome.TargetTooOld(targetVersion, agentRelease)
        }
        machine.loadAgent(load.agentJar.toString(), load.options)
        return LoadOutcome.Loaded
    }
}
