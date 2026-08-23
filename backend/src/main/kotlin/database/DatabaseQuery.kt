package com.database

import kotlinx.coroutines.Dispatchers
import org.jetbrains.exposed.v1.jdbc.transactions.experimental.newSuspendedTransaction

suspend fun <T> dbQuery(
    block: suspend () -> T
): T =
    newSuspendedTransaction(
        context = Dispatchers.IO
    ) {
        block()
    }