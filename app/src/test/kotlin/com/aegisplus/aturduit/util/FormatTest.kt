package com.aegisplus.aturduit.util

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun `rupiah memakai titik sebagai pemisah ribuan`() {
        assertEquals("Rp0", formatRupiah(0))
        assertEquals("Rp950", formatRupiah(950))
        assertEquals("Rp1.250.000", formatRupiah(1_250_000))
        assertEquals("-Rp350.000", formatRupiah(-350_000))
    }

    @Test
    fun `rupiah ringkas membulatkan ke satu desimal`() {
        assertEquals("Rp500", formatRupiahCompact(500))
        assertEquals("Rp750 rb", formatRupiahCompact(750_000))
        assertEquals("Rp1,5 rb", formatRupiahCompact(1_500))
        assertEquals("Rp2,5 jt", formatRupiahCompact(2_450_000))
        assertEquals("Rp7 jt", formatRupiahCompact(7_000_000))
        assertEquals("Rp125 jt", formatRupiahCompact(125_400_000))
        assertEquals("Rp1,2 M", formatRupiahCompact(1_200_000_000))
        assertEquals("-Rp2 jt", formatRupiahCompact(-2_000_000))
    }

    @Test
    fun `tanggal dan bulan berbahasa Indonesia`() {
        assertEquals("Desember 2026", YearMonth.of(2026, 12).fullLabel())
        assertEquals("Agu", YearMonth.of(2026, 8).abbrevLabel())
        assertEquals("Kamis, 3 Desember 2026", LocalDate.of(2026, 12, 3).fullLabel())
    }

    @Test
    fun `persen dibulatkan`() {
        assertEquals("62%", formatPercent(0.615f))
        assertEquals("120%", formatPercent(1.2f))
    }
}
