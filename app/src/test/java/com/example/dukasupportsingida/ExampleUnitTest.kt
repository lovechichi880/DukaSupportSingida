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

    @Test
    fun trayAndCratePricesAreUsedForBulkUnits() {
        val products = listOf(
            Product(1, "Mayai", 450.0, 100, "moja"),
            Product(2, "Mayai", 5_400.0, 100, "trei"),
            Product(3, "Soda", 1_000.0, 100, "moja"),
            Product(4, "Soda", 24_000.0, 100, "creti")
        )

        val eggReply = immediateReply("Mayai trei bei?", products)
        val sodaReply = immediateReply("Soda creti bei?", products)

        assertTrue(eggReply.contains("TSh 5,400"))
        assertTrue(sodaReply.contains("TSh 24,000"))
    }

    @Test
    fun defaultProductsContainRequiredUnits() {
        val defaults = InventoryDatabase.defaultProducts

        assertTrue(defaults.any { it.name == "Mchele" && it.unit == "kilo" && it.price == 3_000.0 })
        assertTrue(defaults.any { it.name == "Mafuta ya kupikia" && it.unit == "lita" })
        assertTrue(defaults.any { it.name == "Mayai" && it.unit == "moja" && it.price == 450.0 })
        assertTrue(defaults.any { it.name == "Mayai" && it.unit == "trei" && it.price == 5_400.0 })
        assertTrue(defaults.any { it.name == "Soda" && it.unit == "moja" && it.price == 1_000.0 })
        assertTrue(defaults.any { it.name == "Soda" && it.unit == "creti" && it.price == 24_000.0 })
        assertTrue(defaults.any { it.name == "Sabuni ya kipande" && it.unit == "kipande" })
    }
}