package com.security

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class AesGcmFieldEncryptionService(
    encryptionKeyBase64: String,
) : FieldEncryptionService {

    private val secureRandom =
        SecureRandom()

    private val key =
        SecretKeySpec(
            Base64.getDecoder()
                .decode(encryptionKeyBase64),
            "AES",
        )

    init {
        require(
            key.encoded.size == 32
        ) {
            "Field encryption key must be exactly 256 bits."
        }
    }

    override fun encrypt(
        value: String,
    ): String {
        val iv =
            ByteArray(12)

        secureRandom.nextBytes(iv)

        val cipher =
            Cipher.getInstance(
                "AES/GCM/NoPadding"
            )

        cipher.init(
            Cipher.ENCRYPT_MODE,
            key,
            GCMParameterSpec(
                128,
                iv,
            ),
        )

        val encrypted =
            cipher.doFinal(
                value.toByteArray(
                    Charsets.UTF_8
                )
            )

        val combined =
            ByteArray(
                iv.size +
                        encrypted.size
            )

        System.arraycopy(
            iv,
            0,
            combined,
            0,
            iv.size,
        )

        System.arraycopy(
            encrypted,
            0,
            combined,
            iv.size,
            encrypted.size,
        )

        return Base64.getEncoder()
            .encodeToString(combined)
    }

    override fun decrypt(
        value: String,
    ): String {
        val combined =
            Base64.getDecoder()
                .decode(value)

        require(
            combined.size > 12
        ) {
            "Invalid encrypted value."
        }

        val iv =
            combined.copyOfRange(
                0,
                12,
            )

        val encrypted =
            combined.copyOfRange(
                12,
                combined.size,
            )

        val cipher =
            Cipher.getInstance(
                "AES/GCM/NoPadding"
            )

        cipher.init(
            Cipher.DECRYPT_MODE,
            key,
            GCMParameterSpec(
                128,
                iv,
            ),
        )

        return cipher
            .doFinal(encrypted)
            .toString(Charsets.UTF_8)
    }
}