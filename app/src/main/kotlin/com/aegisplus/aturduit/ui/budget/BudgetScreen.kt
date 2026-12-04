package com.aegisplus.aturduit.ui.budget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aegisplus.aturduit.data.BudgetGroup
import com.aegisplus.aturduit.data.Category
import com.aegisplus.aturduit.data.LimitMode
import com.aegisplus.aturduit.data.TransactionType
import com.aegisplus.aturduit.domain.Allocation
import com.aegisplus.aturduit.domain.BudgetCalculator
import com.aegisplus.aturduit.domain.InsightTone
import com.aegisplus.aturduit.ui.charts.BarSegment
import com.aegisplus.aturduit.ui.charts.Meter
import com.aegisplus.aturduit.ui.charts.SegmentedBar
import com.aegisplus.aturduit.ui.components.AmountField
import com.aegisplus.aturduit.ui.components.CategoryAvatar
import com.aegisplus.aturduit.ui.components.CategoryIcons
import com.aegisplus.aturduit.ui.components.GroupSwatch
import com.aegisplus.aturduit.ui.components.SectionCard
import com.aegisplus.aturduit.ui.components.StatusLabel
import com.aegisplus.aturduit.ui.components.Swatch
import com.aegisplus.aturduit.ui.home.screenPadding
import com.aegisplus.aturduit.ui.theme.LocalChartColors
import com.aegisplus.aturduit.util.formatPercent
import com.aegisplus.aturduit.util.formatRupiah
import com.aegisplus.aturduit.util.nameLabel
import kotlin.math.roundToInt

@Composable
fun BudgetScreen(viewModel: BudgetViewModel = viewModel(factory = BudgetViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }
    BudgetContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onSaveAllocation = viewModel::saveAllocation,
        onSaveCategory = viewModel::saveCategory,
        onDeleteCategory = viewModel::deleteCategory,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetContent(
    state: BudgetUiState?,
    onSaveAllocation: (Allocation) -> Unit,
    onSaveCategory: (Category) -> Unit,
    onDeleteCategory: (Category) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    var editing by remember { mutableStateOf<Category?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Anggaran") }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (state == null) return@Scaffold
        LazyColumn(
            contentPadding = screenPadding(padding, hasFab = false),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { AllocationCard(state.allocation, onSaveAllocation) }
            item {
                Text(
                    "Kategori",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp),
                )
            }
            BudgetGroup.entries.forEach { group ->
                item {
                    val allocated = state.groupAllocated(group)
                    CategoryListCard(
                        title = group.label,
                        hint = group.hint,
                        swatch = LocalChartColors.current.of(group),
                        categories = state.categories.filter { it.group == group },
                        onAdd = { editing = newCategory(TransactionType.EXPENSE, group) },
                        onEdit = { editing = it },
                        header = { GroupAllocationSummary(state, group) },
                        budgetText = { limitText(it, allocated) },
                    )
                }
            }
            item {
                CategoryListCard(
                    title = TransactionType.INCOME.label,
                    hint = "Sumber uang masuk",
                    swatch = LocalChartColors.current.good,
                    categories = state.categories.filter { it.type == TransactionType.INCOME },
                    onAdd = { editing = newCategory(TransactionType.INCOME, null) },
                    onEdit = { editing = it },
                )
            }
        }
    }

    editing?.let { category ->
        CategoryDialog(
            initial = category,
            state = state ?: return@let,
            onDismiss = { editing = null },
            onSave = {
                onSaveCategory(it)
                editing = null
            },
            onDelete = {
                onDeleteCategory(category)
                editing = null
            },
        )
    }
}

private fun newCategory(type: TransactionType, group: BudgetGroup?) =
    Category(name = "", type = type, group = group, iconKey = CategoryIcons.DEFAULT_KEY)

private const val PERCENT_STEP = 5

@Composable
private fun AllocationCard(saved: Allocation, onSave: (Allocation) -> Unit) {
    val chart = LocalChartColors.current
    var draft by remember(saved) { mutableStateOf(saved) }

    SectionCard(
        title = "Pembagian pemasukan",
        subtitle = "Berapa persen pemasukan untuk tiap kelompok",
    ) {
        SegmentedBar(
            segments = BudgetGroup.entries.map { BarSegment(draft.percentOf(it).toLong(), chart.of(it)) },
            tall = false,
        )
        Spacer(Modifier.height(16.dp))
        BudgetGroup.entries.forEach { group ->
            val percent = draft.percentOf(group)
            Row(verticalAlignment = Alignment.CenterVertically) {
                GroupSwatch(group)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(group.label, style = MaterialTheme.typography.titleSmall)
                    Text(
                        group.hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text("$percent%", style = MaterialTheme.typography.titleMedium)
            }
            PercentSlider(
                percent = percent,
                onPercentChange = { draft = draft.with(group, it) },
                modifier = Modifier.semantics { contentDescription = "Persentase ${group.label}" },
            )
        }
        Spacer(Modifier.height(4.dp))
        if (draft.isValid) {
            StatusLabel(InsightTone.GOOD, "Total 100%")
        } else {
            StatusLabel(InsightTone.CRITICAL, "Total ${draft.total}%, harus tepat 100%")
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { draft = Allocation() }, enabled = draft != Allocation()) {
                Text("Kembali ke 50/30/20")
            }
            Spacer(Modifier.weight(1f))
            Button(onClick = { onSave(draft) }, enabled = draft.isValid && draft != saved) {
                Text("Simpan")
            }
        }
    }
}

/** Slider 0–100 yang melompat per [PERCENT_STEP]. */
@Composable
private fun PercentSlider(percent: Int, onPercentChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val state = rememberSliderState(
        value = percent.toFloat(),
        steps = 100 / PERCENT_STEP - 1,
        trackRange = 0f..100f,
    )
    // Nilai sebenarnya ada di draf alokasi; samakan saat berubah dari luar (mis. tombol kembali ke 50/30/20).
    state.value = percent.toFloat()
    Slider(
        state = state,
        onValueChange = {
            state.value = it
            onPercentChange(it.roundToInt())
        },
        // Tanpa titik di tiap langkah: 19 titik terlalu ramai untuk lintasan sependek ini.
        track = { SliderDefaults.Track(sliderState = it, drawTick = { _, _ -> }) },
        modifier = modifier,
    )
}

/** Jatah kelompok di bulan acuan dan seberapa banyak yang sudah dirinci ke kategori. */
@Composable
private fun GroupAllocationSummary(state: BudgetUiState, group: BudgetGroup) {
    val chart = LocalChartColors.current
    val percent = state.allocation.percentOf(group)
    val allocated = state.groupAllocated(group)
    val monthName = state.month.nameLabel()
    val hasDetails = state.categories.any { it.hasLimit && it.group == group }
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            if (allocated > 0) {
                "Jatah $monthName ${formatRupiah(allocated)} ($percent%)"
            } else {
                "Jatah $percent% · belum ada pemasukan di $monthName"
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        when {
            !hasDetails -> Text(
                "Ketuk kategori untuk mengatur anggarannya.",
                style = MaterialTheme.typography.bodySmall,
                color = secondary,
            )
            allocated > 0 -> {
                val assigned = state.assigned(group)
                val over = assigned - allocated
                Meter(
                    fraction = assigned.toFloat() / allocated,
                    color = if (over > 0) chart.critical else chart.of(group),
                    modifier = Modifier.clearAndSetSemantics { },
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Terbagi ${formatPercent(assigned.toFloat() / allocated)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondary,
                        modifier = Modifier.weight(1f),
                    )
                    if (over > 0) {
                        StatusLabel(InsightTone.CRITICAL, "Melebihi jatah ${formatRupiah(over)}")
                    } else {
                        Text(
                            "Belum dirinci ${formatRupiah(-over)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondary,
                        )
                    }
                }
            }
            else -> {
                val percents = state.percentAssigned(group)
                val amounts = state.amountAssigned(group)
                Text(
                    listOfNotNull(
                        "$percents% dari jatah".takeIf { percents > 0 },
                        formatRupiah(amounts).takeIf { amounts > 0 },
                    ).joinToString(" + ", prefix = "Dirinci "),
                    style = MaterialTheme.typography.bodySmall,
                    color = secondary,
                )
            }
        }
    }
}

/** Anggaran kategori di daftar: "40% · Rp1.900.000", "Rp1.500.000", atau "Tanpa batas". */
private fun limitText(category: Category, groupAllocated: Long): String = when {
    !category.hasLimit -> LimitMode.NONE.label
    category.limitMode == LimitMode.PERCENT && groupAllocated > 0 ->
        "${category.limitValue}% · ${formatRupiah(BudgetCalculator.categoryAllocation(category, groupAllocated))}"
    category.limitMode == LimitMode.PERCENT -> "${category.limitValue}%"
    else -> formatRupiah(category.limitValue)
}

@Composable
private fun CategoryListCard(
    title: String,
    hint: String,
    swatch: Color,
    categories: List<Category>,
    onAdd: () -> Unit,
    onEdit: (Category) -> Unit,
    header: @Composable () -> Unit = {},
    budgetText: ((Category) -> String)? = null,
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Swatch(swatch)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // Ada empat tombol "Tambah" di layar ini; deskripsinya menyebut kelompoknya.
            TextButton(
                onClick = onAdd,
                modifier = Modifier.semantics { contentDescription = "Tambah kategori $title" },
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Tambah")
            }
        }
        header()
        categories.forEach { category ->
            val text = budgetText?.invoke(category)
            ListItem(
                onClick = { onEdit(category) },
                leadingContent = { CategoryAvatar(category, size = 36.dp) },
                trailingContent = text?.let {
                    {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (category.hasLimit) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            ) {
                Text(category.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

private const val MAX_NAME_LENGTH = 30

@Composable
private fun CategoryDialog(
    initial: Category,
    state: BudgetUiState,
    onDismiss: () -> Unit,
    onSave: (Category) -> Unit,
    onDelete: () -> Unit,
) {
    val isNew = initial.id == 0L
    val isExpense = initial.type == TransactionType.EXPENSE
    val nameField = rememberTextFieldState(initial.name)
    val name = nameField.text.toString()
    var group by remember { mutableStateOf(initial.group) }
    var iconKey by remember { mutableStateOf(initial.iconKey) }

    var limitMode by remember { mutableStateOf(if (initial.hasLimit) initial.limitMode else LimitMode.NONE) }
    val percentField = rememberTextFieldState(
        if (initial.hasLimit && initial.limitMode == LimitMode.PERCENT) initial.limitValue.toString() else "",
    )
    val amountField = rememberTextFieldState(
        if (initial.hasLimit && initial.limitMode == LimitMode.AMOUNT) initial.limitValue.toString() else "",
    )
    val limitValue = when (limitMode) {
        LimitMode.NONE -> 0L
        LimitMode.PERCENT -> percentField.text.toString().toLongOrNull() ?: 0L
        LimitMode.AMOUNT -> amountField.text.toString().toLongOrNull() ?: 0L
    }
    val budgetGroup = group ?: BudgetGroup.NEEDS
    val maxPercent = 100 - state.percentAssigned(budgetGroup, excludeId = initial.id)
    val limitValid = when (limitMode) {
        LimitMode.NONE -> true
        LimitMode.PERCENT -> limitValue in 1..maxPercent
        LimitMode.AMOUNT -> limitValue > 0
    }
    val result = initial.copy(
        name = name.trim(),
        group = group,
        iconKey = iconKey,
        limitMode = if (isExpense && limitValue > 0) limitMode else LimitMode.NONE,
        limitValue = if (isExpense) limitValue else 0L,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Kategori baru" else "Ubah kategori") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OutlinedTextField(
                    state = nameField,
                    label = { Text("Nama kategori") },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    inputTransformation = InputTransformation.maxLengthTrim(MAX_NAME_LENGTH),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (isExpense) {
                    Column {
                        Text("Kelompok", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BudgetGroup.entries.forEach { option ->
                                FilterChip(
                                    selected = group == option,
                                    onClick = { group = option },
                                    label = { Text(option.label) },
                                    leadingIcon = { GroupSwatch(option) },
                                )
                            }
                        }
                    }
                }
                if (isExpense) {
                    LimitEditor(
                        state = state,
                        category = result,
                        group = budgetGroup,
                        mode = limitMode,
                        onModeChange = { limitMode = it },
                        percentField = percentField,
                        amountField = amountField,
                        maxPercent = maxPercent,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Ikon", style = MaterialTheme.typography.labelLarge)
                    FlowRow {
                        CategoryIcons.all.forEach { (key, icon) ->
                            FilledTonalIconToggleButton(
                                checked = key == iconKey,
                                onCheckedChange = { iconKey = key },
                            ) {
                                Icon(icon, contentDescription = key)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(result) },
                enabled = name.isNotBlank() && limitValid,
            ) { Text("Simpan") }
        },
        dismissButton = {
            Row {
                if (!isNew) TextButton(onClick = onDelete) { Text("Hapus") }
                TextButton(onClick = onDismiss) { Text("Batal") }
            }
        },
    )
}

/** Anggaran bulanan sebuah kategori: tanpa batas, persen dari jatah kelompok, atau nominal. */
@Composable
private fun LimitEditor(
    state: BudgetUiState,
    /** Kategori dengan nilai yang sedang diisi, untuk menghitung totalnya. */
    category: Category,
    group: BudgetGroup,
    mode: LimitMode,
    onModeChange: (LimitMode) -> Unit,
    percentField: TextFieldState,
    amountField: TextFieldState,
    maxPercent: Long,
) {
    val allocated = state.groupAllocated(group)
    val monthName = state.month.nameLabel()
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant
    val value = category.limitValue
    val ownAllocation = BudgetCalculator.categoryAllocation(category, allocated)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Anggaran bulanan", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            LimitMode.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = mode == option,
                    onClick = { onModeChange(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, LimitMode.entries.size),
                ) {
                    Text(option.label, maxLines = 1)
                }
            }
        }
        when (mode) {
            LimitMode.NONE -> Text(
                "Pengeluaran kategori ini hanya dihitung ke jatah ${group.label}.",
                style = MaterialTheme.typography.bodySmall,
                color = secondary,
            )
            LimitMode.PERCENT -> OutlinedTextField(
                state = percentField,
                label = { Text("Persen dari jatah ${group.label}") },
                suffix = { Text("%") },
                lineLimits = TextFieldLineLimits.SingleLine,
                inputTransformation = PercentInput,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                isError = value > maxPercent,
                supportingText = {
                    Text(
                        when {
                            value > maxPercent -> "Maksimal $maxPercent%; sisanya sudah dipakai kategori lain"
                            value > 0 && allocated > 0 ->
                                "≈ ${formatRupiah(ownAllocation)} dari jatah $monthName ${formatRupiah(allocated)}"
                            allocated > 0 -> "Bisa sampai $maxPercent% dari jatah $monthName ${formatRupiah(allocated)}"
                            else -> "Rupiahnya dihitung setelah ada pemasukan di $monthName"
                        },
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
            LimitMode.AMOUNT -> {
                AmountField(amountField, Modifier.fillMaxWidth(), label = "Nominal per bulan", large = false)
                if (value > 0 && allocated > 0) {
                    Text(
                        "≈ ${formatPercent(value.toFloat() / allocated)} dari jatah ${group.label} " +
                            "$monthName ${formatRupiah(allocated)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondary,
                    )
                }
            }
        }
        val total = state.assigned(group, excludeId = category.id) + ownAllocation
        if (mode != LimitMode.NONE && allocated > 0 && total > allocated) {
            StatusLabel(
                InsightTone.WARNING,
                "Rincian ${group.label} jadi ${formatRupiah(total)}, lebih ${formatRupiah(total - allocated)} " +
                    "dari jatah $monthName",
            )
        }
    }
}

/** Hanya angka, tanpa nol di depan, paling banyak tiga digit (persen). */
private object PercentInput : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        val text = asCharSequence()
        if (text.length > 3 || text.startsWith('0') || !text.all(Char::isDigit)) revertAllChanges()
    }
}

