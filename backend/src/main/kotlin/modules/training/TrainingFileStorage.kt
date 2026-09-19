package com.modules.training

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.StandardOpenOption

interface TrainingFileStorage {
    fun save(storageKey: String, bytes: ByteArray);
    fun read(storageKey: String): ByteArray;
    fun delete(storageKey: String)
}

class LocalTrainingFileStorage(rootDirectory: String) : TrainingFileStorage {
    private val root: Path = Paths.get(rootDirectory).toAbsolutePath().normalize().also { Files.createDirectories(it) }
    override fun save(storageKey: String, bytes: ByteArray) {
        val target = resolveSafe(storageKey); Files.createDirectories(target.parent); Files.write(
            target,
            bytes,
            StandardOpenOption.CREATE_NEW,
            StandardOpenOption.WRITE
        )
    }

    override fun read(storageKey: String) = Files.readAllBytes(resolveSafe(storageKey))
    override fun delete(storageKey: String) {
        Files.deleteIfExists(resolveSafe(storageKey))
    }

    private fun resolveSafe(storageKey: String): Path =
        root.resolve(storageKey).normalize().also { require(it.startsWith(root)) { "Invalid Training storage key." } }
}
