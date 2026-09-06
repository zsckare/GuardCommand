package com.modules.clientportal

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardOpenOption

interface ClientPortalDocumentFileStorage {
    fun save(storageKey: String, bytes: ByteArray)
    fun read(storageKey: String): ByteArray
    fun delete(storageKey: String)
}

class LocalClientPortalDocumentFileStorage(
    rootDirectory: String,
) : ClientPortalDocumentFileStorage {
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
            safe(storageKey)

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
            safe(storageKey),
        )

    override fun delete(
        storageKey: String,
    ) {
        Files.deleteIfExists(
            safe(storageKey),
        )
    }

    private fun safe(
        storageKey: String,
    ): Path {
        val resolved =
            root.resolve(
                storageKey,
            ).normalize()

        require(
            resolved.startsWith(
                root,
            ),
        ) {
            "Invalid Client Portal storage key."
        }

        return resolved
    }
}
