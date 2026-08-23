package com.security

interface PasswordHasher {

    fun hash(password: String): String

    fun verify(
        password: String,
        encodedHash: String,
    ): Boolean
}