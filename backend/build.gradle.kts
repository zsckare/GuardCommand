
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(ktorLibs.plugins.ktor)
    alias(libs.plugins.kotlin.serialization)
}

group = "com.guardcommand"
version = "1.0.0-SNAPSHOT"

application {
    mainClass = "io.ktor.server.netty.EngineMain"
}

kotlin {
    jvmToolchain(21)
}
dependencies {
    implementation(ktorLibs.serialization.kotlinx.json)
    implementation(ktorLibs.server.callLogging)
    implementation(ktorLibs.server.config.yaml)
    implementation(ktorLibs.server.contentNegotiation)
    implementation(ktorLibs.server.core)
    implementation(ktorLibs.server.netty)
    implementation(ktorLibs.server.statusPages)
    implementation(libs.logback.classic)
    // Database
    implementation("org.jetbrains.exposed:exposed-core:1.4.0")
    implementation("org.jetbrains.exposed:exposed-jdbc:1.4.0")
    implementation("org.jetbrains.exposed:exposed-java-time:1.4.0")

    implementation("org.postgresql:postgresql:42.7.8")

    // Connection pool
    implementation("com.zaxxer:HikariCP:6.3.3")

    // Flyway
    implementation("org.flywaydb:flyway-core:13.3.0")
    implementation("org.flywaydb:flyway-database-postgresql:13.3.0")

    implementation("io.ktor:ktor-server-call-id")

    implementation(libs.argon2)
    // JWT
    implementation("io.ktor:ktor-server-auth")
    implementation("io.ktor:ktor-server-auth-jwt")


    implementation("io.ktor:ktor-server-cors")

    implementation("io.ktor:ktor-server-websockets")

    // PDF
    implementation("org.apache.pdfbox:pdfbox:3.0.8")

    // REPORT GENERATION
    implementation("net.sf.jasperreports:jasperreports:6.16.0")
    implementation("com.lowagie:itext:2.1.7")
    implementation("net.sf.jasperreports:jasperreports-fonts:6.16.0")
    implementation("net.sf.jasperreports:jasperreports-functions:6.16.0")


    implementation("net.datafaker:datafaker:2.7.0")

    testImplementation(kotlin("test"))
    testImplementation(ktorLibs.server.testHost)
}
