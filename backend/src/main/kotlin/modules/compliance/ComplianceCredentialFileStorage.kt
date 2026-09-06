package com.modules.compliance

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardOpenOption

/**
 * Binary storage abstraction for Compliance credential documents.
 *
 * The database stores metadata/storage keys only. A future S3/R2 adapter can
 * replace this implementation without changing Compliance domain behavior.
 */
interface ComplianceCredentialFileStorage {
    fun save(storageKey: String, bytes: ByteArray)
    fun read(storageKey: String): ByteArray
    fun delete(storageKey: String)
}

class LocalComplianceCredentialFileStorage(
    rootDirectory: String,
) : ComplianceCredentialFileStorage {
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

        require(
            resolved.startsWith(root),
        ) {
            "Invalid Compliance storage key."
        }

        return resolved
    }
}
