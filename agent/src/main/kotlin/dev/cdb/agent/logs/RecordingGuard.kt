package dev.cdb.agent.logs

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
