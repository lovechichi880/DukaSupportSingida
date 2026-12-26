package com.example.dukasupportsingida

import org.junit.Test

import org.junit.Assert.*

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun swahiliQuantityWordsAreCalculated() {
        val products = listOf(
            Product(1, "Mchele", 3_000.0, 100)
        )

        val reply = immediateReply("Nahitaji mchele kilo mbili, jumla?", products)

        assertTrue(reply.contains("TSh 6,000"))
    }

    @Test
    fun compoundSwahiliQuantityWordsAreCalculated() {
        val products = listOf(
            Product(1, "Mchele", 3_000.0, 100)
        )

        val reply = immediateReply(
            "Nahitaji mchele kilo kumi na mbili, jumla?",
            products
        )

        assertTrue(reply.contains("TSh 36,000"))
    }

    @Test
    fun multipleProductsAreAddedTogether() {
        val products = listOf(
            Product(1, "Mchele", 3_000.0, 100),
            Product(2, "Mafuta ya kupikia", 4_500.0, 100)
        )

        val reply = immediateReply(
            "Nahitaji mchele kilo mbili na mafuta lita tatu, jumla?",
            products
        )

        assertTrue(reply, reply.contains("TSh 19,500"))
    }
}