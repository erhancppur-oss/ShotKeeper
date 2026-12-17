package com.maximasoft.shotkeeper.ocr

import com.maximasoft.shotkeeper.data.Category

/**
 * Keyword + pattern scoring. Pure Kotlin (unit-tested), runs in well under 1 ms per screenshot.
 * Keywords of all supported Latin-script languages are checked together, because people
 * screenshot foreign pages too. Words of 4+ letters match as a prefix so Turkish suffixes work:
 * "dekont" finds "dekontu", "kargo" finds "kargonuz".
 */
object Categorizer {
    private const val THRESHOLD = 2

    private val KEYWORDS: Map<Category, List<String>> = mapOf(
        Category.FINANCE to listOf(
            // tr
            "iban", "tl", "banka", "dekont", "e-fatura", "efatura", "fatura", "havale", "eft", "hesap no",
            "hesap numarası", "bakiye", "alıcı", "gönderen", "işlem tutarı", "kredi kartı", "taksit",
            // en
            "bank", "transfer", "account number", "balance", "invoice", "receipt", "payment", "amount",
            "beneficiary", "swift",
            // de / es / fr / it / pt / id
            "überweisung", "kontoauszug", "rechnung", "empfänger", "transferencia", "factura", "saldo",
            "virement", "facture", "bonifico", "fattura", "fatura", "pix", "comprovante", "rekening",
            "tagihan",
        ),
        Category.CODES to listOf(
            // tr
            "qr", "pnr", "sipariş no", "sipariş numarası", "siparis", "kargo", "takip no", "takip numarası",
            "gönderi", "bilet", "rezervasyon", "uçuş", "biniş", "koltuk", "kapı", "sefer", "peron",
            "doğrulama kodu", "onay kodu",
            // en
            "ticket", "boarding", "booking", "reservation", "order number", "order id", "tracking",
            "shipment", "flight", "seat", "gate", "verification code", "confirmation code",
            // de / es / fr / it / pt / id
            "bestellnummer", "sendungsnummer", "buchung", "flug", "sitzplatz", "pedido", "seguimiento",
            "billete", "entrada", "reserva", "vuelo", "asiento", "commande", "suivi", "billet",
            "réservation", "colis", "ordine", "spedizione", "biglietto", "prenotazione", "volo",
            "rastreamento", "bilhete", "ingresso", "voo", "pesanan", "resi", "tiket", "penerbangan",
        ),
        Category.NOTES to listOf(
            // tr
            "malzemeler", "hazırlanışı", "yapılışı", "tarif", "yemek kaşığı", "su bardağı", "çay kaşığı",
            "adres", "mahalle", "mah", "sokak", "sokağı", "sk", "cadde", "cad", "daire", "kat", "posta kodu",
            // en
            "ingredients", "directions", "recipe", "tablespoon", "tbsp", "teaspoon", "tsp", "address",
            "street", "apartment",
            // de / es / fr / it / pt / id
            "zutaten", "zubereitung", "rezept", "esslöffel", "adresse", "straße", "ingredientes",
            "preparación", "receta", "cucharada", "dirección", "calle", "ingrédients", "préparation",
            "recette", "cuillère", "ingredienti", "preparazione", "ricetta", "cucchiaio", "indirizzo",
            "modo de preparo", "receita", "colher", "endereço", "bahan", "cara membuat", "resep",
            "sendok", "alamat",
        ),
        Category.SHOPPING to listOf(
            // tr
            "indirim", "sepet", "sepete ekle", "beden", "kampanya", "ücretsiz kargo", "stokta", "kupon",
            "fırsat", "satıcı", "ürün",
            // en
            "discount", "add to cart", "cart", "sale", "coupon", "free shipping", "in stock", "buy now",
            // de / es / fr / it / pt / id
            "rabatt", "warenkorb", "größe", "angebot", "descuento", "carrito", "talla", "oferta",
            "réduction", "panier", "taille", "promo", "sconto", "carrello", "taglia", "offerta",
            "desconto", "carrinho", "tamanho", "promoção", "diskon", "keranjang", "ukuran",
        ),
    )

    private val NORMALIZED: Map<Category, List<String>> =
        KEYWORDS.mapValues { (_, list) -> list.map(TextNorm::normalize).distinct() }

    private val IBAN_TR = Regex("""\bTR\s?\d{2}(?:\s?\d{4}){5}\s?\d{2}\b""", RegexOption.IGNORE_CASE)
    private val IBAN_ANY = Regex("""\b[A-Z]{2}\d{2}(?:\s?[A-Z0-9]{4}){3,7}""")
    private val MONEY = Regex(
        """\d(?:[\d.,\s]*\d)?\s?(?:TL|TRY|EUR|USD|GBP)\b|\d\s?[₺€$£]|[₺€$£]\s?\d""",
        RegexOption.IGNORE_CASE,
    )
    private val PNR = Regex(
        """\b(?:PNR|rezervasyon kodu|booking (?:code|reference)|confirmation)\s*[:#]?\s*[A-Z0-9]{6}\b""",
        RegexOption.IGNORE_CASE,
    )
    private val PERCENT = Regex("""%\s?\d{1,2}\b|\b\d{1,2}\s?%""")

    fun scores(text: String): Map<Category, Int> {
        val score = HashMap<Category, Int>()
        fun add(c: Category, n: Int) { score[c] = (score[c] ?: 0) + n }

        val norm = TextNorm.normalize(text)
        val words = TextNorm.words(norm)
        val wordSet = words.toHashSet()
        for ((category, keywords) in NORMALIZED) {
            for (kw in keywords) {
                val hit = when {
                    kw.contains(' ') || kw.contains('-') -> norm.contains(kw)
                    kw.length >= 4 -> words.any { it.startsWith(kw) }
                    else -> kw in wordSet
                }
                if (hit) add(category, 1)
            }
        }
        if (IBAN_TR.containsMatchIn(text)) add(Category.FINANCE, 4)
        else if (IBAN_ANY.containsMatchIn(text)) add(Category.FINANCE, 3)
        if (MONEY.containsMatchIn(text)) { add(Category.FINANCE, 1); add(Category.SHOPPING, 1) }
        if (PNR.containsMatchIn(text)) add(Category.CODES, 3)
        if (PERCENT.containsMatchIn(text)) add(Category.SHOPPING, 1)
        return score
    }

    fun categorize(text: String): Category {
        if (text.isBlank()) return Category.OTHER
        val best = scores(text).maxByOrNull { it.value } ?: return Category.OTHER
        return if (best.value >= THRESHOLD) best.key else Category.OTHER
    }
}
