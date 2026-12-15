package com.example.mpazticket.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// prueba el hash que permite iniciar sesion sin internet (la clave nunca se guarda en texto)
class ClaveLocalTest {

    @Test
    fun `la misma clave con la misma sal da el mismo hash`() {
        val sal = ClaveLocal.nuevaSal()
        assertEquals(ClaveLocal.hash("123456", sal), ClaveLocal.hash("123456", sal))
    }

    @Test
    fun `el hash no contiene la clave`() {
        val sal = ClaveLocal.nuevaSal()
        assertFalse(ClaveLocal.hash("123456", sal).contains("123456"))
    }

    @Test
    fun `dos sales distintas dan hashes distintos para la misma clave`() {
        val hashA = ClaveLocal.hash("123456", ClaveLocal.nuevaSal())
        val hashB = ClaveLocal.hash("123456", ClaveLocal.nuevaSal())
        assertNotEquals(hashA, hashB)
    }

    @Test
    fun `verificar acepta la clave correcta y rechaza la incorrecta`() {
        val sal = ClaveLocal.nuevaSal()
        val guardado = ClaveLocal.hash("123456", sal)
        assertTrue(ClaveLocal.verificar("123456", sal, guardado))
        assertFalse(ClaveLocal.verificar("654321", sal, guardado))
    }

    @Test
    fun `verificar con datos danados devuelve falso sin romperse`() {
        assertFalse(ClaveLocal.verificar("123456", "", ""))
    }
}
