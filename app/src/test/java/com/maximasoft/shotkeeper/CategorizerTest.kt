package com.maximasoft.shotkeeper

import com.maximasoft.shotkeeper.data.Category
import com.maximasoft.shotkeeper.ocr.Categorizer
import com.maximasoft.shotkeeper.ocr.TextNorm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategorizerTest {
    @Test fun turkishFolding() {
        assertEquals("iban odemesi", TextNorm.normalize("İBAN Ödemesi"))
        assertEquals("hazirlanisi", TextNorm.normalize("HAZIRLANIŞI"))
        assertEquals("strasse", TextNorm.normalize("Straße"))
    }

    @Test fun ftsQuery() {
        assertEquals("kargo* takip*", TextNorm.ftsQuery("  Kargo, TAKİP "))
        assertNull(TextNorm.ftsQuery(" -- "))
    }

    @Test fun ibanReceipt() = assertEquals(
        Category.FINANCE,
        Categorizer.categorize("Alıcı: Ahmet Yılmaz\nIBAN: TR33 0006 1005 1978 6457 8413 26\nTutar: 1.250,00 TL"),
    )

    @Test fun cargo() = assertEquals(
        Category.CODES,
        Categorizer.categorize("Kargonuz yola çıktı! Takip No: 1234567890 Sipariş No: 98765"),
    )

    @Test fun flight() = assertEquals(
        Category.CODES,
        Categorizer.categorize("Boarding pass  PNR: X7K9QZ  Gate B12  Seat 14C"),
    )

    @Test fun recipe() = assertEquals(
        Category.NOTES,
        Categorizer.categorize("Mercimek Çorbası\nMalzemeler\n1 su bardağı mercimek\nHazırlanışı\nSoğanı kavurun"),
    )

    @Test fun address() = assertEquals(
        Category.NOTES,
        Categorizer.categorize("Adres: Moda Mahallesi, Bahariye Caddesi No: 12 Daire 4 Kadıköy"),
    )

    @Test fun shopping() = assertEquals(
        Category.SHOPPING,
        Categorizer.categorize("Kampanya! %30 indirim  Beden: M  Sepete Ekle"),
    )

    @Test fun germanShopping() = assertEquals(
        Category.SHOPPING,
        Categorizer.categorize("Größe M  20% Rabatt  In den Warenkorb"),
    )

    @Test fun nothing() {
        assertEquals(Category.OTHER, Categorizer.categorize("haha bu çok komik 😂"))
        assertEquals(Category.OTHER, Categorizer.categorize(""))
    }
}
