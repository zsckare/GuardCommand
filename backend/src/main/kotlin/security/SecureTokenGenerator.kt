package com.security
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64


interface SecureTokenGenerator {
    fun generate(): String
    fun hash(token: String): String
}



class DefaultSecureTokenGenerator : SecureTokenGenerator {

    private val secureRandom = SecureRandom()

    override fun generate(): String {
        val bytes = ByteArray(48)
        secureRandom.nextBytes(bytes)

        return Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(bytes)
    }

    override fun hash(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(token.toByteArray(Charsets.UTF_8))

        return digest.joinToString("") {
            "%02x".format(it)
        }
    }
}