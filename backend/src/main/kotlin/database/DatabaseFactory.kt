package com.database

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.ktor.server.application.*
import org.jetbrains.exposed.v1.jdbc.Database

fun Application.configureDatabase() {
    val config = environment.config

    val hikariConfig = HikariConfig().apply {
        jdbcUrl = config.property("database.url").getString()
        username = config.property("database.username").getString()
        password = config.property("database.password").getString()
        driverClassName = config.property("database.driver").getString()

        maximumPoolSize =
            config.property("database.maxPoolSize")
                .getString()
                .toInt()

        isAutoCommit = false
        transactionIsolation = "TRANSACTION_REPEATABLE_READ"
    }

    val dataSource = HikariDataSource(hikariConfig)

    Database.connect(dataSource)

    runFlyway(dataSource)

    log.info("Database initialized successfully")
}