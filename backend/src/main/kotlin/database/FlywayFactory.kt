package com.database

import org.flywaydb.core.Flyway
import javax.sql.DataSource

fun runFlyway(dataSource: DataSource) {

    val result =
        Flyway.configure()
            .dataSource(dataSource)
            .locations("classpath:db/migration")
            .load()
            .migrate()

    println(
        "Flyway migrations executed: ${result.migrationsExecuted}"
    )
}