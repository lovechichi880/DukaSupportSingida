package com.example.dukasupportsingida

import java.util.Locale

internal fun immediateReply(message: String, products: List<Product>): String {
    val question = message.lowercase(Locale.ROOT)
    val deliveryReply = deliveryReply(question)
    if (deliveryReply != null) return deliveryReply

    val skuMatch = Regex("""(?i)\bSKU\s*[-:]?\s*([A-Z0-9][A-Z0-9-]{2,})\b""")
        .find(message)
    if (skuMatch != null) {
        val sku = skuMatch.groupValues[1].uppercase(Locale.ROOT)
        return "SKU $sku imetambuliwa. Nitaipitia kwenye orodha ya bidhaa na kukupa bei na upatikanaji."
    }

    val matchedProducts = findProducts(question, products)
    if (matchedProducts.size > 1) {
        val totalReply = calculateTotalReply(question, matchedProducts)
        if (totalReply != null) return totalReply
    }

    val product = findProduct(question, products)
    if (product != null) {
        val quantity = extractQuantity(question, product.name)
        val asksPrice = listOf("bei", "gharama", "price", "cost").any { it in question }
        val asksStock = listOf("stock", "imebaki", "kiasi", "available", "inapatikana", "ipo", "iko").any { it in question }
        val asksTotal = listOf("jumla", "total", "hesabu", "ni kiasi", "gharama").any { it in question }

        if (product.stock <= 0) {
            val priceText = if (asksPrice) {
                " Bei ya orodha ni TSh ${formatTsh(product.price)}."
            } else {
                ""
            }
            return "Hio bidhaa hatuna kwa sasa.$priceText"
        }

        if (quantity != null && quantity > product.stock && (!asksPrice || asksStock)) {
            return "Hatuna kiasi cha ${formatQuantity(quantity)} cha ${product.name} kwa sasa. Stock iliyopo ni ${product.stock}."
        }

        return when {
            quantity != null && (asksTotal || asksPrice) ->
                "${product.name}: ${formatQuantity(quantity)} x TSh ${formatTsh(product.price)} = TSh ${formatTsh(product.price * quantity)}."
            asksStock ->
                if (quantity != null) {
                    "Ndiyo, ${product.name} ipo kwa kiasi cha ${formatQuantity(quantity)}. Stock iliyopo ni ${product.stock}."
                } else {
                    "Ndiyo, ${product.name} ipo. Stock iliyopo ni ${product.stock}."
                }
            asksPrice ->
                "Bei ya ${product.name} ni TSh ${formatTsh(product.price)} kwa ${product.unit}. Stock iliyopo ni ${product.stock}."
            quantity != null ->
                "Ndiyo, ${product.name} ipo kwa kiasi cha ${formatQuantity(quantity)}. Bei ni TSh ${formatTsh(product.price)} kwa kipande."
            else ->
                "Ndiyo, ${product.name} ipo. Bei ni TSh ${formatTsh(product.price)} kwa ${product.unit}. Stock iliyopo ni ${product.stock}."
        }
    }

    val unavailableProductReply = unavailableProductReply(question)
    if (unavailableProductReply != null) return unavailableProductReply

    val isEnglish = listOf(
        "price", "hello", "thanks", "delivery", "flour", "rice", "oil",
        "eggs", "sugar", "salt", "soap", "tea", "toothpaste"
    ).any { it in question }
    if (isEnglish) return englishReply(question)

    return when {
        listOf("unauza nini", "bidhaa gani", "orodha ya bidhaa", "what do you sell", "products available")
            .any { it in question } ->
            if (products.isEmpty()) {
                "Bado hakuna bidhaa zilizorekodiwa. Tuma swali lako na nitakusaidia."
            } else {
                "Bidhaa zilizopo ni: ${
                    products.joinToString(", ") { product ->
                        "${product.name} (TSh ${formatTsh(product.price)}, stock ${product.stock})"
                    }
                }."
            }
        listOf("malipo", "lipa vipi", "payment", "pay").any { it in question } ->
            "Kwa malipo, tuma aina ya bidhaa na kiasi unachohitaji ili nikusaidie kuhesabu jumla na njia ya malipo."
        listOf("saa ngapi", "mnafungua", "opening hours", "what time").any { it in question } ->
            "Tuma muda au siku unayotaka kuja ili nikupatie taarifa sahihi ya ufunguzi."
        listOf("namba", "contact", "wasiliana", "simu").any { it in question } ->
            "Tuma namba yako au eneo lako ili tusiweze kukuunganisha na msaada unaohitaji."
        "sku" in question ->
            "Tuma SKU ya bidhaa kwa mfano SKU-1234 ili niweze kutambua bidhaa na kukupa bei sahihi."
        "bei" in question || "gharama" in question || "shughuli" in question ->
            "Bei ya sasa ipo kwenye orodha yetu. Nipe jina la bidhaa ili nikupatie bei sahihi."
        "habari" in question || "shikamoo" in question ->
            "Habari! Karibu Duka la Singida. Ninaweza kukusaidia vipi?"
        "asante" in question ->
            "Karibu sana. Ikiwa una swali lingine, niandikie sasa."
        else ->
            "Asante kwa ujumbe wako. Nimeupokea na ninaweza kukusaidia mara moja. Taja bidhaa au huduma unayoihitaji."
    }
}

private fun deliveryReply(question: String): String? {
    val asksDelivery = listOf(
        "leta", "delivery", "deliver", "usafirishaji", "peleka", "kupeleka",
        "niletee", "nilete", "bring"
    ).any { it in question }
    val nearShop = listOf(
        "karibu duka", "karibu dukani", "near shop", "near the shop", "close to the shop"
    ).any { it in question }

    return when {
        nearShop ->
            "Ndiyo, unaweza kuja dukani. Tunaweza pia kuleta popote ulipo; tuma eneo lako na bidhaa unayotaka."
        asksDelivery ->
            "Ndiyo, tunaweza kuleta popote ulipo. Tuma eneo lako na bidhaa unayotaka ili nikupatie gharama ya usafirishaji."
        else -> null
    }
}

private fun findProduct(question: String, products: List<Product>): Product? {
    val matches = findProducts(question, products)
    val requestedUnit = listOf(
        "kilo", "kg", "kl", "lita", "litre", "moja", "kipande", "piece",
        "trei", "tray", "creti", "cret", "crate", "mfuko", "unga"
    ).firstOrNull { it in question }
    if (requestedUnit != null) {
        val unitMatch = matches.firstOrNull {
            unitAliases(it.unit).contains(requestedUnit)
        }
        if (unitMatch != null) return unitMatch
    }
    return matches.firstOrNull { it.unit == "moja" }
        ?: matches.firstOrNull { it.unit == "mfuko" }
        ?: matches.firstOrNull { it.unit == "kilo" }
        ?: matches.firstOrNull { it.unit == "lita" }
        ?: matches.firstOrNull { it.unit == "kipande" }
        ?: matches.maxByOrNull { normalizeText(it.name).length }
}

private fun unitAliases(unit: String): Set<String> =
    when (unit) {
        "kilo" -> setOf("kilo", "kg", "kl")
        "lita" -> setOf("lita", "litre")
        "moja" -> setOf("moja")
        "kipande" -> setOf("kipande", "piece")
        "trei" -> setOf("trei", "tray")
        "creti" -> setOf("creti", "cret", "crate")
        "mfuko" -> setOf("mfuko", "unga")
        else -> setOf(unit)
    }

private fun findProducts(question: String, products: List<Product>): List<Product> {
    val normalizedQuestion = normalizeText(question)
    val questionWords = normalizedQuestion.split(" ").toSet()
    val ignoredWords = setOf("ya", "na", "kwa", "kwao", "la", "za", "wa", "the", "of")
    return products.filter { product ->
        val productWords = normalizeText(product.name)
            .split(" ")
            .filter { it.length > 2 && it !in ignoredWords }
        normalizedQuestion.contains(normalizeText(product.name)) ||
            productWords.any { it in questionWords }
    }
}

private fun calculateTotalReply(question: String, products: List<Product>): String? {
    val asksTotal = listOf("jumla", "total", "hesabu", "kiasi gani")
        .any { it in question }
    if (!asksTotal) return null

    val items = products.mapNotNull { product ->
        val quantity = extractQuantity(question, product.name)
        if (quantity != null && quantity > 0) product to quantity else null
    }
    if (items.size != products.size) return null

    val details = items.joinToString("; ") { (product, quantity) ->
        "${product.name} ${formatQuantity(quantity)} x TSh ${formatTsh(product.price)}"
    }
    val total = items.sumOf { (product, quantity) -> product.price * quantity }
    return "Jumla ya bidhaa ni TSh ${formatTsh(total)}. $details."
}

private fun unavailableProductReply(question: String): String? {
    val knownProductTerms = listOf(
        "unga", "mafuta", "mchele", "mayai", "sukari", "chumvi", "sabuni",
        "chai", "dawa ya meno", "deterjenti", "soda", "maziwa", "biskuti",
        "samaki", "kekee", "muhogo", "viazi", "nyanya", "vitunguu",
        "flour", "rice", "oil", "eggs", "sugar", "salt", "soap", "tea",
        "toothpaste"
    )
    val asksAvailability = listOf(
        "ipo", "iko", "inapatikana", "available", "stock", "imebaki",
        "kiasi", "bei", "gharama", "price", "cost"
    ).any { it in question }
    val knownTerm = knownProductTerms.firstOrNull { question.contains(it) }
    val hasNumber = Regex("""\d+(?:[.,]\d+)?""").containsMatchIn(question)

    return if (
        knownTerm != null ||
        (asksAvailability || hasNumber) && hasProductNameCandidate(question)
    ) {
        "Hio bidhaa hatuna kwa sasa."
    } else {
        null
    }
}

private fun hasProductNameCandidate(question: String): Boolean {
    val ignoredWords = setOf(
        "je", "na", "mna", "mnayo", "ipo", "iko", "inapatikana", "available",
        "stock", "imebaki", "kiasi", "bei", "gharama", "price", "cost",
        "ya", "kwa", "hii", "hiyo", "bidhaa", "product", "tuna", "una",
        "unayo", "ngapi", "ni", "nini", "duka", "the", "of"
    )
    return normalizeText(question)
        .split(" ")
        .any { word -> word.length > 2 && word !in ignoredWords && word.none(Char::isDigit) }
}

private fun normalizeText(text: String): String =
    text.lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()

private fun extractQuantity(question: String, productName: String): Double? {
    val normalizedQuestion = normalizeText(question)
    val normalizedProductName = normalizeText(productName)
    val productWord = normalizedProductName
        .split(" ")
        .firstOrNull { it.length > 2 }
        ?: return null
    val productPosition = normalizedQuestion.indexOf(productWord)
    if (productPosition < 0) return null

    val start = (productPosition - 15).coerceAtLeast(0)
    val end = (productPosition + 55).coerceAtMost(normalizedQuestion.length)
    val quantityScope = normalizedQuestion.substring(start, end)
    val scopeProductPosition = productPosition - start

    val patterns = listOf(
        Regex("""(?i)(\d+(?:[.,]\d+)?)\s*(?:kg|kilo|kilogramu|kl|lita|litre|pakiti|mfuko|kipande|pieces?)\b"""),
        Regex("""(?i)(?:kg|kilo|kilogramu|kl|lita|litre|pakiti|mfuko|kipande|pieces?)\s*(\d+(?:[.,]\d+)?)\b"""),
        Regex("""(?i)(?:trei|tray|crate|creti)\s*(?:la\s*)?(?:mayai|soda)?\s*(\d+(?:[.,]\d+)?)\b"""),
        Regex("""(?i)(\d+(?:[.,]\d+)?)\s*(?:trei|tray|crate|creti)\b"""),
        Regex("""(?i)(?:kiasi|idadi|quantity|ngapi)\s*(\d+(?:[.,]\d+)?)\b""")
    )
    val quantityMatches = patterns.flatMap { pattern ->
        pattern.findAll(quantityScope).map { match ->
            match.range.first to match.groupValues[1]
        }
    }
    val quantityText = quantityMatches
        .firstOrNull { (matchPosition, _) -> matchPosition >= scopeProductPosition }
        ?.second
        ?: quantityMatches.firstOrNull()?.second
    val quantity = quantityText?.replace(',', '.')?.toDoubleOrNull()
    if (quantity != null) return quantity

    val digitMatches = Regex("""\d+(?:[.,]\d+)?""").findAll(quantityScope).toList()
    val digit = digitMatches
        .firstOrNull { it.range.first >= scopeProductPosition }
        ?: digitMatches.firstOrNull()
    if (digit != null) {
        return digit.value.replace(',', '.').toDoubleOrNull()
    }

    val numberPhrasePattern = Regex(
        """(?:moja|mbili|tatu|nne|tano|sita|saba|nane|tisa|kumi|ishirini|thelathini|arobaini|hamsini|sitini|sabini|themanini|tisini|mia|elfu|na)(?:\s+(?:moja|mbili|tatu|nne|tano|sita|saba|nane|tisa|kumi|ishirini|thelathini|arobaini|hamsini|sitini|sabini|themanini|tisini|mia|elfu|na))*"""
    )
    val numberMatches = numberPhrasePattern.findAll(quantityScope)
        .mapNotNull { match ->
            parseSwahiliNumber(match.value)?.let { match.range.first to it }
        }
        .toList()
    return numberMatches
        .firstOrNull { (matchPosition, _) -> matchPosition >= scopeProductPosition }
        ?.second
        ?: numberMatches.firstOrNull()?.second
}

private fun parseSwahiliNumber(value: String): Double? {
    val words = value.split(" ").filter { it.isNotBlank() }
    val units = mapOf(
        "moja" to 1,
        "mbili" to 2,
        "tatu" to 3,
        "nne" to 4,
        "tano" to 5,
        "sita" to 6,
        "saba" to 7,
        "nane" to 8,
        "tisa" to 9
    )
    val tens = mapOf(
        "kumi" to 10,
        "ishirini" to 20,
        "thelathini" to 30,
        "arobaini" to 40,
        "hamsini" to 50,
        "sitini" to 60,
        "sabini" to 70,
        "themanini" to 80,
        "tisini" to 90
    )
    val numbers = units + tens

    fun parseBelowThousand(input: List<String>): Int? {
        if (input.isEmpty()) return null
        val cleaned = input.filterNot { it == "na" }
        if (cleaned.isEmpty()) return null
        if (cleaned.contains("mia")) {
            val index = cleaned.indexOf("mia")
            val afterHundreds = cleaned.drop(index + 1)
            val firstAfterHundreds = afterHundreds.firstOrNull()
            val hundreds = if (index == 0) {
                if (firstAfterHundreds != null && numbers[firstAfterHundreds] != null &&
                    numbers[firstAfterHundreds]!! <= 9
                ) {
                    numbers[firstAfterHundreds]
                } else {
                    1
                }
            } else {
                numbers[cleaned[index - 1]]
            }
            val remainder = if (index == 0 && firstAfterHundreds != null &&
                numbers[firstAfterHundreds] != null &&
                numbers[firstAfterHundreds]!! <= 9
            ) {
                afterHundreds.drop(1)
            } else {
                afterHundreds
            }
            if (hundreds == null) return null
            val rest = parseBelowThousand(remainder) ?: 0
            return hundreds * 100 + rest
        }
        var total = 0
        cleaned.forEach { word ->
            total += numbers[word] ?: return null
        }
        return total
    }

    val thousandIndex = words.indexOf("elfu")
    if (thousandIndex >= 0) {
        val thousands = if (thousandIndex == 0) 1 else parseBelowThousand(words.take(thousandIndex))
        val remainder = parseBelowThousand(words.drop(thousandIndex + 1)) ?: 0
        if (thousands == null) return null
        return (thousands * 1_000 + remainder).toDouble()
    }
    return parseBelowThousand(words)?.toDouble()
}

private fun englishReply(question: String): String = when {
    "price" in question -> "Please tell me the product name or SKU so I can give you the current price."
    "delivery" in question -> "We offer delivery. Send your location and the products you need."
    "hello" in question -> "Hello! Welcome to Duka Support Singida. How can I help you?"
    "thanks" in question -> "You're welcome. Let me know if you need anything else."
    "flour" in question -> "Flour is available. Please tell me the package size."
    "rice" in question -> "Rice is available. Please tell me the type and package size."
    "oil" in question -> "Cooking oil is available. Please tell me the size."
    "eggs" in question -> "Eggs are available. Please tell me how many you need."
    "sugar" in question -> "Sugar is available. Please tell me the quantity."
    "salt" in question -> "Salt is available. Please tell me the type and quantity."
    "soap" in question -> "Soap is available. Please tell me the type."
    "tea" in question -> "Tea is available. Please tell me the brand and quantity."
    "toothpaste" in question -> "Toothpaste is available. Please tell me the brand."
    else -> "Thank you for your message. Please tell me the product or SKU you need."
}

