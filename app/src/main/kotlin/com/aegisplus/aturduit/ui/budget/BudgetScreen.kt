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
import androidx.compose.foundation.text.input.TextFieldLineLimits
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aegisplus.aturduit.data.BudgetGroup
import com.aegisplus.aturduit.data.Category
import com.aegisplus.aturduit.data.TransactionType
import com.aegisplus.aturduit.domain.Allocation
import com.aegisplus.aturduit.domain.InsightTone
import com.aegisplus.aturduit.ui.charts.BarSegment
import com.aegisplus.aturduit.ui.charts.SegmentedBar
import com.aegisplus.aturduit.ui.components.CategoryAvatar
import com.aegisplus.aturduit.ui.components.CategoryIcons
import com.aegisplus.aturduit.ui.components.GroupSwatch
import com.aegisplus.aturduit.ui.components.SectionCard
import com.aegisplus.aturduit.ui.components.StatusLabel
import com.aegisplus.aturduit.ui.components.Swatch
import com.aegisplus.aturduit.ui.home.screenPadding
import com.aegisplus.aturduit.ui.theme.LocalChartColors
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
                    CategoryListCard(
                        title = group.label,
                        hint = group.hint,
                        swatch = LocalChartColors.current.of(group),
                        categories = state.categories.filter { it.group == group },
                        onAdd = { editing = newCategory(TransactionType.EXPENSE, group) },
                        onEdit = { editing = it },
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

@Composable
private fun CategoryListCard(
    title: String,
    hint: String,
    swatch: Color,
    categories: List<Category>,
    onAdd: () -> Unit,
    onEdit: (Category) -> Unit,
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
        categories.forEach { category ->
            ListItem(
                onClick = { onEdit(category) },
                leadingContent = { CategoryAvatar(category, size = 36.dp) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            ) {
                Text(category.name)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

private const val MAX_NAME_LENGTH = 30

@Composable
private fun CategoryDialog(
    initial: Category,
    onDismiss: () -> Unit,
    onSave: (Category) -> Unit,
    onDelete: () -> Unit,
) {
    val isNew = initial.id == 0L
    val nameField = rememberTextFieldState(initial.name)
    val name = nameField.text.toString()
    var group by remember { mutableStateOf(initial.group) }
    var iconKey by remember { mutableStateOf(initial.iconKey) }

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
                if (initial.type == TransactionType.EXPENSE) {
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
                onClick = { onSave(initial.copy(name = name.trim(), group = group, iconKey = iconKey)) },
                enabled = name.isNotBlank(),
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
