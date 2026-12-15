package com.example.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InstagramCaptionIlhamTest {

    @Test
    fun `listing 13115 preserves decimal dimension 8,3 x 14,3 and includes Luas Tanah`() {
        val rawDesc = """
            Dengan Spek Sebagai Berikut :
            Listing ID: 13115
            Luas Tanah : 120 m2
            Menghadap ke Arah : Timur
            Sertifikat : SHM
            Harga Jual : Rp 3,480,000,000
            Deskripsi Lengkap:
            FOR SALE
            TANAH MURAH CIPETE
            DEKAT SEKOLAH PERANCIS
            DEKAT CIPETE RAYA
            Luas 120 m2
            Dimensi 8,3 x 14,3
            Bentuk Tanah Kotak
            Akses Jalan Lebar
            Hadap Timur
            Cocok Untuk Usaha, Rumah Tinggal
            SHM
            Harga 3,48 M Nego
        """.trimIndent()

        val caption = buildInstagramCaption(
            rawDesc = rawDesc,
            idListing = "13115",
            rawPrice = "Rp 3,480,000,000",
            namaMe = "Ilham",
            judulTask = "Tanah Murah Cipete Spreadsheet",
            scrapedTitle = "Tanah Murah Cipete Web",
            editNotes = "Judul Tanah Spreadsheet"
        )

        val expectedHeadline = "TANAH MURAH CIPETE\nDEKAT SEKOLAH PERANCIS\nDEKAT CIPETE RAYA"
        assertTrue("Expected multi-line Ilham headline in:\n$caption", caption.contains(expectedHeadline))
        assertFalse("Should NOT duplicate headline line as bullet:\n$caption", caption.contains("• Dekat Sekolah Perancis"))
        assertFalse("Should NOT duplicate headline line as bullet:\n$caption", caption.contains("• Dekat Cipete Raya"))
        assertTrue("Expected Luas Tanah : 120 m2 in:\n$caption", caption.contains("• Luas Tanah : 120 m2"))
        assertTrue("Expected Dimensi 8,3 × 14,3 meter in:\n$caption", caption.contains("• Dimensi 8,3 × 14,3 meter"))
        assertFalse("Should NOT truncate dimension to 3 × 14 meter:\n$caption", caption.contains("Dimensi 3 × 14"))
        assertTrue("Expected Menghadap ke Arah : Timur in:\n$caption", caption.contains("• Menghadap ke Arah : Timur"))
        assertTrue("Expected Sertifikat : SHM in:\n$caption", caption.contains("• Sertifikat : SHM"))
        assertTrue("Expected comma decimal price Rp 3,48 M Nego in:\n$caption", caption.contains("Rp 3,48 M Nego"))
        assertFalse("Should NOT use dot decimal price Rp 3.48 M:\n$caption", caption.contains("Rp 3.48 M"))
        // Verify Luas Tanah appears before Dimensi
        assertTrue(caption.indexOf("• Luas Tanah : 120 m2") < caption.indexOf("• Dimensi 8,3 × 14,3 meter"))
    }

    @Test
    fun `ilham listing missing Luas in Deskripsi Lengkap backfills from top specs`() {
        val rawDesc = """
            Dengan Spek Sebagai Berikut :
            Listing ID: 13115
            Luas Tanah : 120 m2
            Menghadap ke Arah : Timur
            Sertifikat : SHM
            Harga Jual : Rp 3,480,000,000
            Deskripsi Lengkap:
            FOR SALE
            TANAH MURAH CIPETE
            Dimensi 8.3 x 14.3
            Bentuk Tanah Kotak
            Akses Jalan Lebar
            SHM
            Harga 3,48 M Nego
        """.trimIndent()

        val caption = buildInstagramCaption(
            rawDesc = rawDesc,
            idListing = "13115",
            rawPrice = "Rp 3,480,000,000",
            namaMe = "Ilham",
            judulTask = "Tanah Murah Cipete",
            scrapedTitle = "Tanah Murah Cipete"
        )

        assertTrue("Expected backfilled Luas Tanah : 120 m2 in:\n$caption", caption.contains("• Luas Tanah : 120 m2"))
        assertTrue("Expected Dimensi 8.3 × 14.3 meter in:\n$caption", caption.contains("• Dimensi 8.3 × 14.3 meter"))
        assertTrue("Expected backfilled Menghadap ke Arah : Timur in:\n$caption", caption.contains("• Menghadap ke Arah : Timur"))
    }

    @Test
    fun `comma thousand separator price parses accurately and classifies FOR SALE`() {
        assertEquals(3_480_000_000L, parsePriceStringToValue("Rp 3,480,000,000"))
        assertEquals(3_480_000_000L, parsePriceStringToValue("Rp 3.480.000.000"))
        assertEquals(3_480_000_000L, parsePriceStringToValue("3,48 M"))
        assertEquals(250_000_000L, parsePriceStringToValue("Rp 250,000,000"))

        assertEquals("[FOR SALE]", getListingCategory("Rp 3,480,000,000", ""))
        assertEquals("[FOR SALE]", getListingCategory("Rp 850,000,000", "Harga Jual : Rp 850,000,000"))
        assertEquals("[FOR RENT]", getListingCategory("Rp 1,500,000,000", "Harga Sewa : Rp 1,500,000,000"))
        assertEquals("[FOR RENT]", getListingCategory("Rp 250,000,000", ""))
        assertEquals(
            "[FOR SALE / RENT]",
            getListingCategory("Rp 5,000,000,000", "Harga Jual : Rp 5,000,000,000\nHarga Sewa : Rp 250,000,000")
        )
    }

    @Test
    fun `non-ilham listing caption uses website title while cover headline keeps spreadsheet title`() {
        val rawDesc = """
            Dengan Spek Sebagai Berikut :
            Listing ID: 13155
            Luas Tanah : 400 m2
            Luas Bangunan : 350 m2
            Sertifikat : SHM
            Harga Jual : Rp 25,000,000,000
        """.trimIndent()

        val caption = buildInstagramCaption(
            rawDesc = rawDesc,
            idListing = "13155",
            rawPrice = "Rp 25,000,000,000",
            namaMe = "Mari",
            judulTask = "Rumah Brawijaya Spreadsheet",
            scrapedTitle = "Rumah asri di kawasan Elite Brawijaya Kebayoran Baru",
            editNotes = "Judul BRAWIJAYA"
        )

        assertTrue(
            "Caption must use website title, not spreadsheet title:\n$caption",
            caption.contains("Rumah asri di kawasan Elite Brawijaya Kebayoran Baru")
        )
        assertFalse(
            "Caption must NOT use spreadsheet notes title:\n$caption",
            caption.contains("\nBRAWIJAYA\n")
        )

        val coverHeadline = resolveCoverHeadlineTitle(
            notes = "Judul BRAWIJAYA",
            taskTitle = "Rumah Brawijaya Spreadsheet",
            scrapedTitle = "Rumah asri di kawasan Elite Brawijaya Kebayoran Baru",
            desc = rawDesc,
            idListing = "13155"
        )
        assertEquals("BRAWIJAYA", coverHeadline)
    }

    @Test
    fun `listing 13204 splits combined KT 3+2 KM 3+1 and does not duplicate from top specs`() {
        val rawDesc = """
            Dengan Spek Sebagai Berikut :
            Listing ID: 13204
            Luas Tanah : 237 m2
            Luas Bangunan : 350 m2
            Menghadap ke Arah : Utara
            Kamar Tidur : 3
            Kamar Mandi : 3
            Kamar Tidur Pembantu : 2
            Kamar Mandi Pembantu : 1
            Garasi : 1
            Carport : 2
            Sertifikat : SHM
            Harga Jual : Rp 7,200,000,000
            Deskripsi Lengkap:
            FOR SALE
            RUMAH CANTIK TOWNHOUSE CILANDAK
            DEKAT MRT CIPETE
            2,5 Lantai
            KT 3+2 KM 3+1
            Garasi 1 Mobil
            Carport 2 Mobil
            Taman Depan Belakang
            Akses Jalan Lebar
            Hadap Utara
            SHM IMB
            Harga 7,2 M Nego
        """.trimIndent()

        val caption = buildInstagramCaption(
            rawDesc = rawDesc,
            idListing = "13204",
            rawPrice = "Rp 7,200,000,000",
            namaMe = "Ilham",
            judulTask = "Rumah Cantik Townhouse Cilandak",
            scrapedTitle = "Rumah Cantik Townhouse Cilandak"
        )

        assertTrue("Expected Kamar Tidur : 3+2 in:\n$caption", caption.contains("• Kamar Tidur : 3+2"))
        assertTrue("Expected Kamar Mandi : 3+1 in:\n$caption", caption.contains("• Kamar Mandi : 3+1"))
        assertEquals(1, Regex("• Kamar Tidur :").findAll(caption).count())
        assertEquals(1, Regex("• Kamar Mandi :").findAll(caption).count())
        assertTrue("Expected Luas Tanah : 237 m2 in:\n$caption", caption.contains("• Luas Tanah : 237 m2"))
        assertTrue("Expected Luas Bangunan : 350 m2 in:\n$caption", caption.contains("• Luas Bangunan : 350 m2"))
        assertTrue("Expected Harga Rp 7,2 M Nego in:\n$caption", caption.contains("Rp 7,2 M Nego"))
    }
}
