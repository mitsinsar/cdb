package com.mitsinsar.cdb.protocol.response

data class Response(
    val id: Long,
    val outcome: Outcome,
) {
    sealed interface Outcome {
        data class Success(
            val result: CommandResult,
        ) : Outcome

        data class Failure(
            val error: AgentError,
        ) : Outcome
    }
}
