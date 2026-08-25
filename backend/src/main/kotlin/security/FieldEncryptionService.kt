package com.security

interface FieldEncryptionService {
    fun encrypt(value: String): String
    fun decrypt(value: String): String
}