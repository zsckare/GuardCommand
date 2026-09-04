package com.modules.billing.settings

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption

/**
 * Storage abstraction for Company Billing logos.
 *
 * This follows the same pattern used by Post Orders, DAR and execution
 * evidence: domain code stores an opaque storage key while the adapter decides
 * where the bytes live. Production can later replace local disk with S3/R2
 * without changing Billing domain logic.
 */
interface CompanyBillingLogoFileStorage {
    fun save(storageKey: String, bytes: ByteArray)
    fun read(storageKey: String): ByteArray
}

class LocalCompanyBillingLogoFileStorage(
    rootDirectory: String,
) : CompanyBillingLogoFileStorage {

    private val root: Path =
        Path.of(rootDirectory)
            .toAbsolutePath()
            .normalize()

    init {
        Files.createDirectories(root)
    }

    override fun save(storageKey: String, bytes: ByteArray) {
        val path = resolveSafe(storageKey)
        Files.createDirectories(path.parent)
        Files.write(
            path,
            bytes,
            StandardOpenOption.CREATE_NEW,
            StandardOpenOption.WRITE,
        )
    }

    override fun read(storageKey: String): ByteArray =
        Files.readAllBytes(resolveSafe(storageKey))

    private fun resolveSafe(storageKey: String): Path {
        val resolved = root.resolve(storageKey).normalize()
        require(resolved.startsWith(root)) {
            "Invalid Billing logo storage key."
        }
        return resolved
    }
}
