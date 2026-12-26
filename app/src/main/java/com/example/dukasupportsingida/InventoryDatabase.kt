package com.example.dukasupportsingida

import android.content.ContentValues
import android.content.Context
import android.content.SharedPreferences
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.content.edit
import androidx.core.database.sqlite.transaction
import org.json.JSONArray
import java.util.Locale

internal data class Product(
    val id: Long,
    val name: String,
    val price: Double,
    val stock: Int,
    val unit: String = "moja"
)

internal data class Sale(
    val id: Long,
    val productId: Long,
    val productName: String,
    val quantity: Int,
    val customerName: String,
    val date: String,
    val total: Double
)

internal class InventoryDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "duka_support.db"
        private const val DATABASE_VERSION = 2
        private const val TABLE_PRODUCTS = "products"
        private const val TABLE_SALES = "sales"

        internal val defaultProducts = listOf(
            Product(0, "Unga wa mahindi", 2_500.0, 100, "kilo"),
            Product(0, "Mchele", 3_000.0, 100, "kilo"),
            Product(0, "Mafuta ya kupikia", 4_500.0, 100, "lita"),
            Product(0, "Mayai", 450.0, 100, "moja"),
            Product(0, "Mayai", 5_400.0, 100, "trei"),
            Product(0, "Sukari", 2_500.0, 100, "kilo"),
            Product(0, "Chumvi", 1_000.0, 100, "kilo"),
            Product(0, "Sabuni ya kufulia", 2_500.0, 100, "mfuko"),
            Product(0, "Sabuni ya kipande", 1_000.0, 100, "kipande"),
            Product(0, "Chai", 2_500.0, 100, "mfuko"),
            Product(0, "Dawa ya meno", 3_000.0, 100, "kipande"),
            Product(0, "Deterjenti", 3_000.0, 100, "mfuko"),
            Product(0, "Maziwa", 2_000.0, 100, "lita"),
            Product(0, "Biskuti", 1_500.0, 100, "kipande"),
            Product(0, "Unga wa ngano", 2_500.0, 100, "kilo"),
            Product(0, "Maharage", 3_000.0, 100, "kilo"),
            Product(0, "Soda", 1_000.0, 100, "moja"),
            Product(0, "Soda", 24_000.0, 100, "creti")
        )
    }

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_PRODUCTS (
                id INTEGER PRIMARY KEY,
                name TEXT NOT NULL,
                price REAL NOT NULL,
                stock INTEGER NOT NULL CHECK(stock >= 0),
                unit TEXT NOT NOT NULL DEFAULT 'kipande'
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE $TABLE_SALES (
                id INTEGER PRIMARY KEY,
                product_id INTEGER NOT NULL,
                product_name TEXT NOT NULL,
                quantity INTEGER NOT NULL CHECK(quantity > 0),
                customer_name TEXT NOT NULL,
                sale_date TEXT NOT NULL,
                total REAL NOT NULL,
                FOREIGN KEY(product_id) REFERENCES $TABLE_PRODUCTS(id)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX sales_product_id_idx ON $TABLE_SALES(product_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE $TABLE_PRODUCTS ADD COLUMN unit TEXT NOT NULL DEFAULT 'kipande'")
        }
    }

    private fun recreateTables(db: SQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_SALES")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PRODUCTS")
        onCreate(db)
    }

    fun migrateLegacyInventory(preferences: SharedPreferences) {
        val productsJson = preferences.getString("products", null)
        val salesJson = preferences.getString("sales", null)
        if (productsJson == null && salesJson == null) return

        val legacyProducts = parseLegacyProducts(productsJson)
        val legacySales = parseLegacySales(salesJson)

        writableDatabase.transaction {
            if (countRows(this, TABLE_PRODUCTS) == 0 && countRows(this, TABLE_SALES) == 0) {
                legacyProducts.forEach { product ->
                    insertOrThrow(
                        TABLE_PRODUCTS,
                        null,
                        ContentValues().apply {
                            put("id", product.id)
                            put("name", product.name)
                            put("price", product.price)
                            put("stock", product.stock)
                            put("unit", product.unit)
                        }
                    )
                }
                legacySales.forEach { sale ->
                    insertOrThrow(
                        TABLE_SALES,
                        null,
                        ContentValues().apply {
                            put("id", sale.id)
                            put("product_id", sale.productId)
                            put("product_name", sale.productName)
                            put("quantity", sale.quantity)
                            put("customer_name", sale.customerName)
                            put("sale_date", sale.date)
                            put("total", sale.total)
                        }
                    )
                }
            }
        }
        preferences.edit {
            remove("products")
            remove("sales")
        }
    }

    fun getProducts(): List<Product> {
        val products = mutableListOf<Product>()
        readableDatabase.query(
            TABLE_PRODUCTS,
            arrayOf("id", "name", "price", "stock", "unit"),
            null,
            null,
            null,
            null,
            "id ASC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                products.add(
                    Product(
                        id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                        name = cursor.getString(cursor.getColumnIndexOrThrow("name")),
                        price = cursor.getDouble(cursor.getColumnIndexOrThrow("price")),
                        stock = cursor.getInt(cursor.getColumnIndexOrThrow("stock")),
                        unit = cursor.getString(cursor.getColumnIndexOrThrow("unit"))
                    )
                )
            }
        }
        return products
    }

    fun ensureDefaultProducts() {
        val existingProducts = getProducts()
        val existingKeys = existingProducts
            .mapTo(mutableSetOf()) { productKey(it.name, it.unit) }
        defaultProducts.forEach { product ->
            val key = productKey(product.name, product.unit)
            if (key !in existingKeys) {
                val firstVariant = defaultProducts.firstOrNull {
                    normalizeProductName(it.name) == normalizeProductName(product.name)
                }
                val existingSameName = existingProducts.firstOrNull {
                    normalizeProductName(it.name) == normalizeProductName(product.name)
                }
                if (existingSameName != null && product == firstVariant) {
                    updateProductDefinition(existingSameName.id, product)
                    existingKeys += key
                } else {
                    addProduct(product.name, product.price, product.stock, product.unit)
                    existingKeys += key
                }
            }
        }
    }

    fun getSales(): List<Sale> {
        val sales = mutableListOf<Sale>()
        readableDatabase.query(
            TABLE_SALES,
            arrayOf("id", "product_id", "product_name", "quantity", "customer_name", "sale_date", "total"),
            null,
            null,
            null,
            null,
            "id DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                sales.add(
                    Sale(
                        id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                        productId = cursor.getLong(cursor.getColumnIndexOrThrow("product_id")),
                        productName = cursor.getString(cursor.getColumnIndexOrThrow("product_name")),
                        quantity = cursor.getInt(cursor.getColumnIndexOrThrow("quantity")),
                        customerName = cursor.getString(cursor.getColumnIndexOrThrow("customer_name")),
                        date = cursor.getString(cursor.getColumnIndexOrThrow("sale_date")),
                        total = cursor.getDouble(cursor.getColumnIndexOrThrow("total"))
                    )
                )
            }
        }
        return sales
    }

    fun addProduct(name: String, price: Double, stock: Int, unit: String = "kipande"): Product {
        val id = writableDatabase.insertOrThrow(
            TABLE_PRODUCTS,
            null,
            ContentValues().apply {
                put("name", name)
                put("price", price)
                put("stock", stock)
                put("unit", unit)
            }
        )
        return Product(id, name, price, stock, unit)
    }

    fun recordSale(
        productId: Long,
        quantity: Int,
        customerName: String,
        date: String
    ): Sale {
        return writableDatabase.transaction {
            val productCursor = query(
                TABLE_PRODUCTS,
                arrayOf("name", "price", "stock"),
                "id = ?",
                arrayOf(productId.toString()),
                null,
                null,
                null
            )
            val product = productCursor.use {
                if (!it.moveToFirst()) {
                    throw IllegalStateException("Bidhaa haipo.")
                }
                Product(
                    id = productId,
                    name = it.getString(it.getColumnIndexOrThrow("name")),
                    price = it.getDouble(it.getColumnIndexOrThrow("price")),
                    stock = it.getInt(it.getColumnIndexOrThrow("stock"))
                )
            }

            if (quantity <= 0 || quantity > product.stock) {
                throw IllegalStateException("Stock haitoshi kwa idadi hii.")
            }

            val saleId = insertOrThrow(
                TABLE_SALES,
                null,
                ContentValues().apply {
                    put("product_id", productId)
                    put("product_name", product.name)
                    put("quantity", quantity)
                    put("customer_name", customerName)
                    put("sale_date", date)
                    put("total", product.price * quantity)
                }
            )
            val updated = update(
                TABLE_PRODUCTS,
                ContentValues().apply { put("stock", product.stock - quantity) },
                "id = ?",
                arrayOf(productId.toString())
            )
            if (updated != 1) throw IllegalStateException("Stock haikuweza kusasishwa.")

            Sale(
                id = saleId,
                productId = productId,
                productName = product.name,
                quantity = quantity,
                customerName = customerName,
                date = date,
                total = product.price * quantity
            )
        }
    }

    private fun countRows(db: SQLiteDatabase, table: String): Int {
        db.rawQuery("SELECT COUNT(*) FROM $table", null).use { cursor ->
            cursor.moveToFirst()
            return cursor.getInt(0)
        }
    }

    private fun parseLegacyProducts(raw: String?): List<Product> {
        if (raw == null) return emptyList()
        val array = JSONArray(raw)
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            Product(
                id = item.getLong("id"),
                name = item.getString("name"),
                price = item.getDouble("price"),
                stock = item.getInt("stock")
            )
        }
    }

    private fun parseLegacySales(raw: String?): List<Sale> {
        if (raw == null) return emptyList()
        val array = JSONArray(raw)
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            Sale(
                id = item.getLong("id"),
                productId = item.getLong("productId"),
                productName = item.getString("productName"),
                quantity = item.getInt("quantity"),
                customerName = item.getString("customerName"),
                date = item.getString("date"),
                total = item.getDouble("total")
            )
        }
    }

    private fun normalizeProductName(name: String): String =
        name.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()

    private fun productKey(name: String, unit: String): String =
        "${normalizeProductName(name)}|${unit.lowercase(Locale.ROOT)}"

    private fun updateProductDefinition(id: Long, product: Product) {
        writableDatabase.update(
            TABLE_PRODUCTS,
            ContentValues().apply {
                put("name", product.name)
                put("price", product.price)
                put("unit", product.unit)
            },
            "id = ?",
            arrayOf(id.toString())
        )
    }
}
