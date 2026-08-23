package com

import io.ktor.server.application.*
import io.ktor.server.plugins.callid.*
import java.util.UUID

fun Application.configureRequestId() {

    install(CallId) {

        retrieveFromHeader("X-Request-ID")

        generate {
            UUID.randomUUID().toString()
        }

        verify { callId ->
            callId.length in 1..128
        }

        replyToHeader("X-Request-ID")
    }
}