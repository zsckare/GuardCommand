package com.modules.dar

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardOpenOption

/**
 * Storage abstraction for DAR evidence.
 *
 * Local disk is intentionally only the first implementation. A future S3/R2
 * adapter can implement the same interface without changing DAR business rules.
 */
interface DarFileStorage {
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

class LocalDarFileStorage(
    rootDirectory: String,
) : DarFileStorage {

    private val root:
            Path =
        Paths.get(
            rootDirectory,
        )
            .toAbsolutePath()
            .normalize()

    init {
        Files.createDirectories(
            root,
        )
    }

    override fun save(
        storageKey: String,
        bytes: ByteArray,
    ) {
        val target =
            resolveSafe(
                storageKey,
            )

        Files.createDirectories(
            target.parent,
        )

        /*
         * CREATE_NEW protects evidence from accidental overwrite. Every upload
         * receives a new attachment UUID/storage key.
         */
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
            resolveSafe(
                storageKey,
            )
        )

    override fun delete(
        storageKey: String,
    ) {
        Files.deleteIfExists(
            resolveSafe(
                storageKey,
            )
        )
    }

    private fun resolveSafe(
        storageKey: String,
    ): Path {
        val resolved =
            root.resolve(
                storageKey,
            )
                .normalize()

        require(
            resolved.startsWith(
                root,
            )
        ) {
            "Invalid DAR storage key."
        }

        return resolved
    }
}
