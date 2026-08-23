package com.security

import de.mkammerer.argon2.Argon2Factory

class Argon2PasswordHasher : PasswordHasher {

    private val argon2 =
        Argon2Factory.create(
            Argon2Factory.Argon2Types.ARGON2id
        )

    override fun hash(password: String): String {
        val chars = password.toCharArray()

        return try {
            argon2.hash(
                ITERATIONS,
                MEMORY_KB,
                PARALLELISM,
                chars,
            )
        } finally {
            argon2.wipeArray(chars)
        }
    }

    override fun verify(
        password: String,
        encodedHash: String,
    ): Boolean {
        val chars = password.toCharArray()

        return try {
            argon2.verify(
                encodedHash,
                chars,
            )
        } finally {
            argon2.wipeArray(chars)
        }
    }

    companion object {
        private const val ITERATIONS = 2
        private const val MEMORY_KB = 19 * 1024
        private const val PARALLELISM = 1
    }
}