package com.aegisplus.aturduit.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.aegisplus.aturduit.AturDuitApp
import com.aegisplus.aturduit.MainActivity
import com.aegisplus.aturduit.data.Transaction
import com.aegisplus.aturduit.data.TransactionType
import com.aegisplus.aturduit.util.nameLabel
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Menjalankan aplikasi sungguhan (Activity, navigasi, ViewModel, Room, DataStore)
 * di JVM lewat Robolectric dan memakainya seperti pengguna.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xhdpi")
class AppFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun `mencatat, melihat, mengubah jatah, dan menghapus dari awal sampai akhir`() {
        waitFor(hasText("Belum ada transaksi"))

        // Pemasukan Rp8.000.000 → jatah Kebutuhan 50% = Rp4.000.000.
        addTransaction(type = "Pemasukan", amount = "8000000", category = "Gaji")
        waitFor(hasContentDescription("Sisa Rp4.000.000", substring = true))

        // Pengeluaran Rp250.000 di Kebutuhan mengurangi sisa jatahnya.
        addTransaction(type = "Pengeluaran", amount = "250000", category = "Makan & Minum", note = "Makan siang")
        waitFor(hasContentDescription("Kebutuhan 50%, Sisa Rp3.750.000", substring = true))
        compose.onNodeWithText("Rp7.750.000").assertIsDisplayed()

        // Analisis membaca data yang sama.
        openTab("Analisis")
        waitFor(hasText("Pengeluaran terbesar: Makan & Minum"))
        compose.onNodeWithText("Ke mana uang pergi").assertIsDisplayed()

        // Daftar transaksi dan filternya.
        openTab("Transaksi")
        waitFor(hasText("-Rp250.000"))
        compose.onNodeWithText("+Rp8.000.000").assertIsDisplayed()
        compose.onNodeWithText("Pemasukan").performClick()
        waitUntilGone(hasText("-Rp250.000"))
        // Tinggal satu baris pemasukan, dan total harinya ikut menjadi nilai yang sama.
        compose.onAllNodesWithText("+Rp8.000.000").assertCountEquals(2)
        compose.onNodeWithText("Semua").performClick()

        // Ubah pembagian menjadi 60/20/20; tombol Simpan hanya aktif saat totalnya 100%.
        openTab("Anggaran")
        waitFor(hasText("Total 100%"))
        setPercent("Kebutuhan", 60f)
        waitFor(hasText("Total 110%, harus tepat 100%"))
        compose.onNodeWithText("Simpan").assertIsNotEnabled()
        setPercent("Keinginan", 20f)
        waitFor(hasText("Total 100%"))
        compose.onNodeWithText("Simpan").assertIsEnabled().performClick()
        waitFor(hasText("Pembagian pemasukan disimpan"))

        // Kategori baru muncul di kelompoknya.
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Tempat Tinggal"))
        compose.onNodeWithContentDescription("Tambah kategori Kebutuhan").performClick()
        compose.onNodeWithText("Nama kategori").performTextReplacement("Parkir")
        compose.onNode(hasText("Simpan") and hasAnyAncestor(isDialog())).performClick()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Parkir"))

        // Rincian anggaran: Makan & Minum 40% dari jatah Kebutuhan (60% × Rp8.000.000).
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Makan & Minum"))
        compose.onNodeWithText("Makan & Minum").performClick()
        compose.onNode(hasText("Persen") and hasAnyAncestor(isDialog())).performClick()
        compose.onNodeWithText("Persen dari jatah Kebutuhan").performTextReplacement("40")
        waitFor(hasText("≈ Rp1.920.000 dari jatah", substring = true))
        compose.onNode(hasText("Simpan") and hasAnyAncestor(isDialog())).performClick()
        waitFor(hasText("40% · Rp1.920.000"))

        // Kategori yang masih dipakai transaksi tidak boleh terhapus.
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Gaji"))
        compose.onNodeWithText("Gaji").performClick()
        compose.onNode(hasText("Hapus") and hasAnyAncestor(isDialog())).performClick()
        waitFor(hasText("“Gaji” masih dipakai 1 transaksi, jadi tidak bisa dihapus"))
        compose.onNodeWithText("Gaji").assertIsDisplayed()

        // Beranda memakai jatah baru: 60% × Rp8.000.000 − Rp250.000.
        openTab("Beranda")
        waitFor(hasContentDescription("Kebutuhan 60%, Sisa Rp4.550.000", substring = true))
        // Rinciannya: Rp1.920.000 − Rp250.000.
        compose.onNodeWithContentDescription("Rincian Kebutuhan").performClick()
        waitFor(hasContentDescription("Makan & Minum 40%, Sisa Rp1.670.000", substring = true))

        // Buka transaksi, pastikan isinya terbawa, lalu hapus.
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Makan & Minum"))
        compose.onNodeWithText("Makan & Minum").performClick()
        waitFor(hasText("Ubah transaksi"))
        compose.onNodeWithText("250.000").assertIsDisplayed()
        compose.onNodeWithText("Makan siang").assertIsDisplayed()
        compose.onNodeWithContentDescription("Hapus transaksi").performClick()
        compose.onNode(hasText("Hapus") and hasAnyAncestor(isDialog())).performClick()
        waitFor(hasContentDescription("Kebutuhan 60%, Sisa Rp4.800.000", substring = true))
        waitFor(hasContentDescription("Makan & Minum 40%, Sisa Rp1.920.000", substring = true))
        // Tanpa pengeluaran, sisa uang kembali sama dengan pemasukan: angkanya tampil di dua tempat.
        compose.onAllNodesWithText("Rp8.000.000").assertCountEquals(2)

        // Pemasukan bulan lalu otomatis menjadi sisa yang terbawa ke bulan ini.
        val lastMonth = YearMonth.now().minusMonths(1)
        val repository = ApplicationProvider.getApplicationContext<AturDuitApp>().container.financeRepository
        runBlocking {
            val salary = repository.categories.first().first { it.name == "Gaji" }
            repository.saveTransaction(
                Transaction(
                    type = TransactionType.INCOME,
                    amount = 1_000_000,
                    categoryId = salary.id,
                    date = lastMonth.atDay(15),
                    createdAt = System.currentTimeMillis(),
                ),
            )
        }
        val carryLabel = "Sisa dari ${lastMonth.nameLabel()}"
        waitFor(hasText(carryLabel))
        compose.onNodeWithText("Rp9.000.000").assertIsDisplayed()
        // Jatah tetap dari pemasukan bulan ini saja.
        compose.onNode(hasContentDescription("Kebutuhan 60%, Sisa Rp4.800.000", substring = true)).assertExists()

        openTab("Transaksi")
        waitFor(hasText("Otomatis dari bulan lalu"))
        compose.onNodeWithText(carryLabel).assertIsDisplayed()
        compose.onNodeWithText("+Rp1.000.000").assertIsDisplayed()
    }

    private fun addTransaction(type: String, amount: String, category: String, note: String? = null) {
        compose.onNodeWithContentDescription("Tambah transaksi").performClick()
        waitFor(hasText("Tambah transaksi"))
        compose.onNodeWithText("Simpan").assertIsNotEnabled()
        compose.onNodeWithText(type).performClick()
        compose.onNodeWithText("Nominal").performTextInput(amount)
        waitFor(hasText(category))
        compose.onNodeWithText(category).performClick()
        if (note != null) compose.onNodeWithText("Catatan (opsional)").performTextInput(note)
        compose.onNodeWithText("Simpan").assertIsEnabled().performClick()
        waitFor(hasText("Atur Duit"))
    }

    private fun openTab(label: String) {
        compose.onNode(hasText(label) and isSelectable()).performClick()
    }

    private fun setPercent(group: String, percent: Float) {
        compose.onNodeWithContentDescription("Persentase $group")
            .performSemanticsAction(SemanticsActions.SetProgress) { check(it(percent)) }
    }

    private fun waitFor(matcher: SemanticsMatcher) {
        compose.waitUntil(TIMEOUT_MILLIS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun waitUntilGone(matcher: SemanticsMatcher) {
        compose.waitUntil(TIMEOUT_MILLIS) { compose.onAllNodes(matcher).fetchSemanticsNodes().isEmpty() }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
    }
}
