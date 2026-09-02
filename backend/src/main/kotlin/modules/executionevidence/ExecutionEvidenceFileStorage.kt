package com.modules.executionevidence

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardOpenOption

/**
 * Storage abstraction for Task and Patrol execution evidence.
 *
 * Abstracción de almacenamiento para evidencia de ejecución de Tasks y Patrols.
 * Local disk is the development implementation and can later be replaced by
 * S3/R2 without changing business rules.
 */
interface ExecutionEvidenceFileStorage {
    fun save(storageKey: String, bytes: ByteArray)
    fun read(storageKey: String): ByteArray
    fun delete(storageKey: String)
}

class LocalExecutionEvidenceFileStorage(
    rootDirectory: String,
) : ExecutionEvidenceFileStorage {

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
        val target = resolveSafe(storageKey)
        Files.createDirectories(target.parent)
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
            resolveSafe(storageKey),
        )

    override fun delete(
        storageKey: String,
    ) {
        Files.deleteIfExists(
            resolveSafe(storageKey),
        )
    }

    private fun resolveSafe(
        storageKey: String,
    ): Path {
        val resolved =
            root.resolve(storageKey)
                .normalize()

        require(resolved.startsWith(root)) {
            "Invalid execution evidence storage key."
        }

        return resolved
    }
}
