package com.mitsinsar.cdb.agent.logs

// Recording runs inside the host's own print, logging and exception calls: its failure must never reach them.
internal inline fun guardRecording(record: () -> Unit) {
    try {
        record()
    } catch (ignoredRecordingFailure: Exception) {
        return
    } catch (fatal: VirtualMachineError) {
        throw fatal
    } catch (ignoredRecordingFailure: Error) {
        return
    }
}

// In a print the host's bytes are already out, and the check for logging frames deepens the host's stack: a stack
// overflow there is ours, not the host's.
internal inline fun guardStreamRecording(record: () -> Unit) {
    try {
        guardRecording(record)
    } catch (ignoredStackOverflow: StackOverflowError) {
        return
    }
}
