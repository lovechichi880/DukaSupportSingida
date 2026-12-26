package com.example.dukasupportsingida

import android.content.Context
import android.content.SharedPreferences
import android.database.sqlite.SQLiteException
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import java.util.Locale

@Composable
internal fun ProductsScreen(
    account: CustomerAccount,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val preferences = remember {
        context.getSharedPreferences("duka_support_inventory", Context.MODE_PRIVATE)
    }
    val database = remember { InventoryDatabase(context) }
    remember {
        database.migrateLegacyInventory(preferences)
        true
    }
    DisposableEffect(database) {
        onDispose { database.close() }
    }
    val products = remember {
        database.ensureDefaultProducts()
        mutableStateListOf<Product>().apply { addAll(database.getProducts()) }
    }
    val sales = remember {
        mutableStateListOf<Sale>().apply { addAll(database.getSales()) }
    }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddProduct by remember { mutableStateOf(false) }
    var saleTarget by remember { mutableStateOf<Product?>(null) }
    var databaseError by remember { mutableStateOf<String?>(null) }

    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        Column(modifier = Modifier.fillMaxSize().imePadding().navigationBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().background(Forest)
                    .padding(start = 14.dp, end = 20.dp, top = 48.dp, bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "‹",
                    color = Color.White,
                    fontSize = 34.sp,
                    modifier = Modifier.clickable(onClick = onBack).padding(horizontal = 8.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Bidhaa na mauzo", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Stock, bei, tarehe na customers", color = Color(0xFFD8E5D9), fontSize = 12.sp)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InventorySummary(
                    title = "Bidhaa",
                    value = products.size.toString(),
                    modifier = Modifier.weight(1f)
                )
                InventorySummary(
                    title = "Stock",
                    value = products.sumOf { it.stock }.toString(),
                    modifier = Modifier.weight(1f)
                )
                InventorySummary(
                    title = "Mauzo",
                    value = "TSh ${formatTsh(sales.sumOf { it.total })}",
                    modifier = Modifier.weight(1f)
                )
            }

            databaseError?.let { error ->
                Text(
                    error,
                    color = Color(0xFFB44737),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp)).background(Color.White).padding(4.dp)
            ) {
                listOf("Bidhaa", "Mauzo").forEachIndexed { index, label ->
                    Text(
                        label,
                        color = if (selectedTab == index) Color.White else Forest,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                            .background(if (selectedTab == index) Forest else Color.Transparent)
                            .clickable { selectedTab = index }
                            .padding(vertical = 10.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }

            if (selectedTab == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = { showAddProduct = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Forest)
                    ) {
                        Text("+ Ongeza bidhaa")
                    }
                }
                if (products.isEmpty()) {
                    EmptyInventoryMessage(
                        message = "Bado hakuna bidhaa. Ongeza bidhaa ya kwanza.",
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(products, key = { it.id }) { product ->
                            ProductCard(
                                product = product,
                                onSell = { saleTarget = product }
                            )
                        }
                    }
                }
            } else {
                if (sales.isEmpty()) {
                    EmptyInventoryMessage(
                        message = "Hakuna mauzo yaliyorekodiwa.",
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(sales, key = { it.id }) { sale ->
                            SaleCard(sale)
                        }
                    }
                }
            }
        }
    }

    if (showAddProduct) {
        AddProductDialog(
            onDismiss = { showAddProduct = false },
            onAdd = { name, price, stock, unit ->
                try {
                    products.add(database.addProduct(name, price, stock, unit))
                    showAddProduct = false
                    databaseError = null
                } catch (exception: SQLiteException) {
                    databaseError = "Bidhaa haikuweza kuhifadhiwa: ${exception.message ?: "database error"}"
                }
            }
        )
    }

    saleTarget?.let { product ->
        SellProductDialog(
            product = product,
            defaultCustomerName = account.name,
            onDismiss = { saleTarget = null },
            onSell = { quantity, customerName ->
                try {
                    val sale = database.recordSale(
                        productId = product.id,
                        quantity = quantity,
                        customerName = customerName,
                        date = currentTime()
                    )
                    val index = products.indexOfFirst { it.id == product.id }
                    if (index >= 0) {
                        products[index] = product.copy(stock = product.stock - quantity)
                    }
                    sales.add(0, sale)
                    saleTarget = null
                    databaseError = null
                } catch (exception: IllegalStateException) {
                    databaseError = exception.message ?: "Mauzo hayakuweza kurekodiwa."
                } catch (exception: SQLiteException) {
                    databaseError = "Mauzo hayakuweza kurekodiwa: ${exception.message ?: "database error"}"
                }
            }
        )
    }
}

@Composable
private fun InventorySummary(title: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(12.dp)).background(Color.White).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = Muted, fontSize = 11.sp)
        Text(value, color = Ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun ProductCard(product: Product, onSell: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(product.name, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    "TSh ${formatTsh(product.price)} / ${product.unit}",
                    color = Forest,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                "Stock: ${product.stock}",
                color = if (product.stock > 0) Forest else Color(0xFFB44737),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onSell,
            enabled = product.stock > 0,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Saffron, disabledContainerColor = Color(0xFFD7DED7))
        ) {
            Text(if (product.stock > 0) "Rekodi mauzo" else "Stock imeisha", color = Ink)
        }
    }
}

@Composable
private fun SaleCard(sale: Sale) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).padding(16.dp)
    ) {
        Row {
            Column(modifier = Modifier.weight(1f)) {
                Text(sale.productName, color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("Customer: ${sale.customerName}", color = Muted, fontSize = 12.sp)
                Text(sale.date, color = Muted, fontSize = 11.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("TSh ${formatTsh(sale.total)}", color = Forest, fontWeight = FontWeight.Bold)
                Text("${sale.quantity} imeuzwa", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun EmptyInventoryMessage(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(message, color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun AddProductDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Double, Int, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("kilo") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ongeza bidhaa", color = Ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                InventoryField(value = name, onValueChange = { name = it }, placeholder = "Jina la product")
                InventoryField(
                    value = price,
                    onValueChange = { price = it },
                    placeholder = "Bei (TSh)",
                    keyboardType = KeyboardType.Decimal
                )
                InventoryField(
                    value = stock,
                    onValueChange = { stock = it },
                    placeholder = "Stock",
                    keyboardType = KeyboardType.Number
                )
                InventoryField(
                    value = unit,
                    onValueChange = { unit = it },
                    placeholder = "Kipimo (kilo, lita, kipande, trei, creti)"
                )
                error?.let {
                    Text(it, color = Color(0xFFB44737), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cleanName = name.trim()
                val cleanPrice = price.replace(',', '.').toDoubleOrNull()
                val cleanStock = stock.toIntOrNull()
                val cleanUnit = unit.trim().lowercase(Locale.ROOT)
                when {
                    cleanName.isEmpty() -> error = "Jina la product linahitajika."
                    cleanPrice == null || cleanPrice <= 0 -> error = "Weka bei sahihi."
                    cleanStock == null || cleanStock < 0 -> error = "Weka stock sahihi."
                    cleanUnit.isEmpty() -> error = "Kipimo kinahitajika."
                    else -> onAdd(cleanName, cleanPrice, cleanStock, cleanUnit)
                }
            }) {
                Text("Hifadhi", color = Forest)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ghairi", color = Muted) } },
        containerColor = Color.White
    )
}

@Composable
private fun SellProductDialog(
    product: Product,
    defaultCustomerName: String,
    onDismiss: () -> Unit,
    onSell: (Int, String) -> Unit
) {
    var quantity by remember(product.id) { mutableStateOf("1") }
    var customerName by remember(product.id) { mutableStateOf(defaultCustomerName) }
    var error by remember(product.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rekodi mauzo", color = Ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(product.name, color = Forest, fontWeight = FontWeight.Bold)
                Text("Bei: TSh ${formatTsh(product.price)} kwa ${product.unit}", color = Muted, fontSize = 12.sp)
                Text("Stock iliyopo: ${product.stock}", color = Muted, fontSize = 12.sp)
                InventoryField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    placeholder = "Idadi ya ${product.unit} uliouza",
                    keyboardType = KeyboardType.Number
                )
                InventoryField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    placeholder = "Jina la customer"
                )
                error?.let {
                    Text(it, color = Color(0xFFB44737), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cleanQuantity = quantity.toIntOrNull()
                val cleanCustomer = customerName.trim()
                when {
                    cleanQuantity == null || cleanQuantity <= 0 -> error = "Weka idadi sahihi."
                    cleanQuantity > product.stock -> error = "Stock haitoshi kwa idadi hii."
                    cleanCustomer.isEmpty() -> error = "Jina la customer linahitajika."
                    else -> onSell(cleanQuantity, cleanCustomer)
                }
            }) {
                Text("Hifadhi mauzo", color = Forest)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Ghairi", color = Muted) } },
        containerColor = Color.White
    )
}

@Composable
private fun InventoryField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth().background(Paper, RoundedCornerShape(10.dp)).padding(14.dp),
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        singleLine = true,
        decorationBox = { inner ->
            if (value.isEmpty()) Text(placeholder, color = Muted, fontSize = 13.sp)
            inner()
        }
    )
}

