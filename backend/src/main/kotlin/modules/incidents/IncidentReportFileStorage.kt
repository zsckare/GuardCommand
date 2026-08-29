package com.modules.incidents

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardOpenOption

/**
 * Storage abstraction for Incident Report evidence.
 *
 * This mirrors DAR storage: local disk for development, replaceable later by
 * an S3/R2 implementation without changing mobile routes or business rules.
 */
interface IncidentReportFileStorage {
    fun save(
        storageKey: String,
        bytes: ByteArray,
    )

    fun read(
        storageKey: String,
    ): ByteArray

    fun delete(
        storageKey: String,
    )
}

class LocalIncidentReportFileStorage(
    rootDirectory: String,
) : IncidentReportFileStorage {

    private val root: Path =
        Paths.get(rootDirectory)
            .toAbsolutePath()
            .normalize()

    init {
        Files.createDirectories(root)
    }

    override fun save(
        storageKey: String,
        bytes: ByteArray,
    ) {
        val target =
            resolveSafe(storageKey)

        Files.createDirectories(
            target.parent,
        )

        Files.write(
            target,
            bytes,
            StandardOpenOption.CREATE_NEW,
            StandardOpenOption.WRITE,
        )
    }

    override fun read(
        storageKey: String,
    ): ByteArray =
        Files.readAllBytes(
            resolveSafe(storageKey)
        )

    override fun delete(
        storageKey: String,
    ) {
        Files.deleteIfExists(
            resolveSafe(storageKey)
        )
    }

    private fun resolveSafe(
        storageKey: String,
    ): Path {
        val resolved =
            root.resolve(storageKey)
                .normalize()

        require(resolved.startsWith(root)) {
            "Invalid Incident Report storage key."
        }

        return resolved
    }
}
