package com.modules.postorders

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

interface PostOrderFileStorage {
    fun save(
        storageKey: String,
        bytes: ByteArray,
    )

    fun read(
        storageKey: String,
    ): ByteArray
}

/**
 * Development/local implementation.
 *
 * Domain code depends only on [PostOrderFileStorage]. A future S3/R2 adapter
 * can replace this class without changing PostOrderService or the database.
 */
class LocalPostOrderFileStorage(
    rootDirectory: String,
) : PostOrderFileStorage {

    private val root: Path =
        Path.of(rootDirectory)
            .toAbsolutePath()
            .normalize()

    init {
        Files.createDirectories(root)
    }

    override fun save(
        storageKey: String,
        bytes: ByteArray,
    ) {
        val path =
            resolveSafe(storageKey)

        Files.createDirectories(
            path.parent
        )

        Files.write(
            path,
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

    private fun resolveSafe(
        storageKey: String,
    ): Path {
        val resolved =
            root
                .resolve(storageKey)
                .normalize()

        require(
            resolved.startsWith(root)
        ) {
            "Invalid Post Order storage key."
        }

        return resolved
    }
}
