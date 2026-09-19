package com.modules.hr

import java.nio.file.*

interface HrFileStorage {
    fun save(key: String, bytes: ByteArray);
    fun read(key: String): ByteArray;
    fun delete(key: String)
}

class LocalHrFileStorage(rootDirectory: String) : HrFileStorage {
    private val root = Paths.get(rootDirectory).toAbsolutePath().normalize().also { Files.createDirectories(it) };
    private fun path(k: String) = root.resolve(k).normalize().also { require(it.startsWith(root)) };
    override fun save(key: String, bytes: ByteArray) {
        val p = path(key); Files.createDirectories(p.parent); Files.write(p, bytes, StandardOpenOption.CREATE_NEW)
    };
    override fun read(key: String) = Files.readAllBytes(path(key));
    override fun delete(key: String) {
        Files.deleteIfExists(path(key))
    }
}
