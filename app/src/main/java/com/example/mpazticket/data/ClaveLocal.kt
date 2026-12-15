package com.example.mpazticket.data

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

// CLAVE LOCAL: para poder iniciar sesion SIN internet, el telefono guarda un "hash" de la clave
// (PBKDF2 con sal aleatoria), nunca la clave en texto. solo se guarda despues de un login correcto en linea.
object ClaveLocal {
    private const val ITERACIONES = 10_000

    // sal aleatoria: hace que dos claves iguales tengan hashes distintos
    fun nuevaSal(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hash(clave: String, sal: String): String {
        val spec = PBEKeySpec(clave.toCharArray(), Base64.getDecoder().decode(sal), ITERACIONES, 256)
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun verificar(clave: String, sal: String, hashGuardado: String): Boolean = try {
        MessageDigest.isEqual(hash(clave, sal).toByteArray(), hashGuardado.toByteArray())
    } catch (e: Exception) {
        false
    }
}
