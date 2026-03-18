package com.dom.watchselector

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.dom.watchselector.ui.theme.WatchSelectorTheme
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID

private const val PREFS_NAME = "watch_selector_prefs"
private const val KEY_WATCHES = "watches_v2"
private const val KEY_HISTORY = "history_v2"

private val DAY_OPTIONS = listOf("Any", "Office Day", "WFH", "Weekend", "Social")
private val MOOD_OPTIONS = listOf("Any", "Professional", "Productive", "Relaxed", "Reserved", "Making an Impact")
private val formatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE

data class WatchItem(
    val id: String,
    val name: String,
    val dayTags: List<String>,
    val moodTags: List<String>,
    val imageUri: String? = null,
    val wearCount: Int = 0,
    val lastWorn: String? = null
)

enum class Screen {
    HOME,
    COLLECTION
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        setContent {
            WatchSelectorTheme {
                WatchSelectorApp(prefs)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchSelectorApp(prefs: SharedPreferences) {
    val context = LocalContext.current
    val watches = remember { mutableStateListOf<WatchItem>().apply { addAll(loadWatches(prefs)) } }
    val history = remember { mutableStateListOf<String>().apply { addAll(loadHistory(prefs)) } }

    var currentScreen by remember { mutableStateOf(Screen.HOME) }
    var selectedDay by remember { mutableStateOf("Any") }
    var selectedMood by remember { mutableStateOf("Any") }
    var selectedWatchId by remember { mutableStateOf<String?>(null) }
    var selectionReason by remember { mutableStateOf("Set the tone, then let the collection decide.") }

    var editorName by remember { mutableStateOf("") }
    val editorDays = remember { mutableStateListOf<String>() }
    val editorMoods = remember { mutableStateListOf<String>() }
    var editorImageUri by remember { mutableStateOf<String?>(null) }
    var editingWatchId by remember { mutableStateOf<String?>(null) }

    val documentLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            try {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            editorImageUri = it.toString()
        }
    }

    LaunchedEffect(watches.toList(), history.toList()) {
        saveWatches(prefs, watches)
        saveHistory(prefs, history)
    }

    val selectedWatch = watches.firstOrNull { it.id == selectedWatchId }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text("Watch Rotation") }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = currentScreen == Screen.HOME,
                    onClick = { currentScreen = Screen.HOME },
                    icon = { Icon(Icons.Outlined.Home, contentDescription = null) },
                    label = { Text("Home") }
                )
                NavigationBarItem(
                    selected = currentScreen == Screen.COLLECTION,
                    onClick = { currentScreen = Screen.COLLECTION },
                    icon = { Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null) },
                    label = { Text("My Collection") }
                )
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            when (currentScreen) {
                Screen.HOME -> HomeScreen(
                    watches = watches,
                    history = history,
                    selectedDay = selectedDay,
                    selectedMood = selectedMood,
                    selectedWatch = selectedWatch,
                    selectionReason = selectionReason,
                    onDaySelected = { selectedDay = it },
                    onMoodSelected = { selectedMood = it },
                    onRandomise = {
                        val eligible = watches.filter { watch ->
                            matchesDay(watch, selectedDay) && matchesMood(watch, selectedMood)
                        }
                        val recentIds = history.toSet()
                        val notRecent = eligible.filterNot { it.id in recentIds }
                        val pool = if (notRecent.isNotEmpty()) notRecent else eligible
                        if (pool.isNotEmpty()) {
                            val picked = pool.random()
                            selectedWatchId = picked.id
                            selectionReason = buildReason(picked, selectedDay, selectedMood, picked.id in recentIds)
                        } else {
                            selectedWatchId = null
                            selectionReason = "No watch matches the current filters."
                        }
                    },
                    onLogWear = {
                        selectedWatch?.let { watch ->
                            val today = LocalDate.now().format(formatter)
                            replaceWatch(
                                watches,
                                watch.copy(
                                    wearCount = watch.wearCount + 1,
                                    lastWorn = today
                                )
                            )
                            history.remove(watch.id)
                            history.add(0, watch.id)
                            while (history.size > 8) history.removeAt(history.lastIndex)
                            selectionReason = "Logged today’s wear for ${watch.name}."
                        }
                    },
                    onEditSelected = {
                        selectedWatch?.let { watch ->
                            populateEditor(
                                watch = watch,
                                setName = { editorName = it },
                                days = editorDays,
                                moods = editorMoods,
                                setImageUri = { editorImageUri = it },
                                setEditingWatchId = { editingWatchId = it }
                            )
                            currentScreen = Screen.COLLECTION
                        }
                    }
                )

                Screen.COLLECTION -> CollectionScreen(
                    watches = watches,
                    history = history,
                    editorName = editorName,
                    editorDays = editorDays,
                    editorMoods = editorMoods,
                    editorImageUri = editorImageUri,
                    editingWatchId = editingWatchId,
                    onNameChanged = { editorName = it },
                    onToggleDay = { value -> toggleSelection(editorDays, value) },
                    onToggleMood = { value -> toggleSelection(editorMoods, value) },
                    onPickImage = { documentLauncher.launch(arrayOf("image/*")) },
                    onClearImage = { editorImageUri = null },
                    onSaveWatch = {
                        val trimmed = editorName.trim()
                        if (trimmed.isNotEmpty()) {
                            val existing = watches.firstOrNull { it.id == editingWatchId }
                            val updated = WatchItem(
                                id = existing?.id ?: UUID.randomUUID().toString(),
                                name = trimmed,
                                dayTags = editorDays.toList(),
                                moodTags = editorMoods.toList(),
                                imageUri = editorImageUri,
                                wearCount = existing?.wearCount ?: 0,
                                lastWorn = existing?.lastWorn
                            )
                            if (existing == null) watches.add(updated) else replaceWatch(watches, updated)
                            resetEditor(
                                setName = { editorName = it },
                                days = editorDays,
                                moods = editorMoods,
                                setImageUri = { editorImageUri = it },
                                setEditingWatchId = { editingWatchId = it }
                            )
                        }
                    },
                    onEditWatch = { watch ->
                        populateEditor(
                            watch = watch,
                            setName = { editorName = it },
                            days = editorDays,
                            moods = editorMoods,
                            setImageUri = { editorImageUri = it },
                            setEditingWatchId = { editingWatchId = it }
                        )
                    },
                    onCancelEdit = {
                        resetEditor(
                            setName = { editorName = it },
                            days = editorDays,
                            moods = editorMoods,
                            setImageUri = { editorImageUri = it },
                            setEditingWatchId = { editingWatchId = it }
                        )
                    },
                    onRemoveWatch = { watch ->
                        watches.remove(watch)
                        history.remove(watch.id)
                        if (selectedWatchId == watch.id) {
                            selectedWatchId = null
                            selectionReason = "Selected watch was removed from the collection."
                        }
                    },
                    onLogWear = { watch ->
                        val today = LocalDate.now().format(formatter)
                        replaceWatch(watches, watch.copy(wearCount = watch.wearCount + 1, lastWorn = today))
                        history.remove(watch.id)
                        history.add(0, watch.id)
                        while (history.size > 8) history.removeAt(history.lastIndex)
                    },
                    onResetDefaults = {
                        watches.clear()
                        watches.addAll(defaultWatches())
                        history.clear()
                        selectedWatchId = null
                        selectionReason = "Collection reset to defaults."
                        resetEditor(
                            setName = { editorName = it },
                            days = editorDays,
                            moods = editorMoods,
                            setImageUri = { editorImageUri = it },
                            setEditingWatchId = { editingWatchId = it }
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    watches: List<WatchItem>,
    history: List<String>,
    selectedDay: String,
    selectedMood: String,
    selectedWatch: WatchItem?,
    selectionReason: String,
    onDaySelected: (String) -> Unit,
    onMoodSelected: (String) -> Unit,
    onRandomise: () -> Unit,
    onLogWear: () -> Unit,
    onEditSelected: () -> Unit
) {
    val insights = remember(watches) { buildInsights(watches) }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            HeroCard(
                selectedWatch = selectedWatch,
                reason = selectionReason,
                onRandomise = onRandomise,
                onLogWear = onLogWear,
                onEdit = onEditSelected
            )
        }

        item {
            FilterStrip(
                title = "Day Profile",
                options = DAY_OPTIONS,
                selected = selectedDay,
                onSelected = onDaySelected
            )
        }

        item {
            FilterStrip(
                title = "Mood",
                options = MOOD_OPTIONS,
                selected = selectedMood,
                onSelected = onMoodSelected
            )
        }

        item {
            InsightsCard(insights, watches.size)
        }

        if (history.isNotEmpty()) {
            item {
                PremiumCard {
                    Text("Recent Wear", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = history.mapNotNull { id -> watches.firstOrNull { it.id == id }?.name }.joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CollectionScreen(
    watches: List<WatchItem>,
    history: List<String>,
    editorName: String,
    editorDays: List<String>,
    editorMoods: List<String>,
    editorImageUri: String?,
    editingWatchId: String?,
    onNameChanged: (String) -> Unit,
    onToggleDay: (String) -> Unit,
    onToggleMood: (String) -> Unit,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit,
    onSaveWatch: () -> Unit,
    onEditWatch: (WatchItem) -> Unit,
    onCancelEdit: () -> Unit,
    onRemoveWatch: (WatchItem) -> Unit,
    onLogWear: (WatchItem) -> Unit,
    onResetDefaults: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PremiumCard {
                Text(
                    text = if (editingWatchId == null) "Add to My Collection" else "Edit Watch",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Build a more useful rotation by tagging each piece to the days and moods where it actually fits.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = editorName,
                    onValueChange = onNameChanged,
                    label = { Text("Watch name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp)
                )
                Spacer(Modifier.height(12.dp))
                FilterMultiSelect(
                    title = "Suitable for day",
                    options = DAY_OPTIONS.filterNot { it == "Any" },
                    selectedItems = editorDays,
                    onToggle = onToggleDay
                )
                Spacer(Modifier.height(12.dp))
                FilterMultiSelect(
                    title = "Suitable for mood",
                    options = MOOD_OPTIONS.filterNot { it == "Any" },
                    selectedItems = editorMoods,
                    onToggle = onToggleMood
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(onClick = onPickImage, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Image, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (editorImageUri == null) "Add Image" else "Change Image")
                    }
                }
                if (editorImageUri != null) {
                    Spacer(Modifier.height(12.dp))
                    WatchImagePreview(imageUri = editorImageUri, height = 160.dp)
                    TextButton(onClick = onClearImage) { Text("Remove image") }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onSaveWatch, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Watch, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (editingWatchId == null) "Save Watch" else "Update Watch")
                    }
                }
                if (editingWatchId != null) {
                    TextButton(onClick = onCancelEdit) { Text("Cancel edit") }
                }
                OutlinedButton(onClick = onResetDefaults, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Reset Defaults")
                }
            }
        }

        item {
            Text("Current Collection", style = MaterialTheme.typography.titleLarge)
        }

        items(watches, key = { it.id }) { watch ->
            WatchCollectionCard(
                watch = watch,
                wornRecently = watch.id in history,
                onEdit = { onEditWatch(watch) },
                onRemove = { onRemoveWatch(watch) },
                onLogWear = { onLogWear(watch) }
            )
        }
    }
}

@Composable
private fun HeroCard(
    selectedWatch: WatchItem?,
    reason: String,
    onRandomise: () -> Unit,
    onLogWear: () -> Unit,
    onEdit: () -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), shape),
        shape = shape,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface)
                    )
                )
                .padding(18.dp)
        ) {
            Text("Today’s Pick", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            if (selectedWatch?.imageUri != null) {
                WatchImagePreview(selectedWatch.imageUri, height = 200.dp)
                Spacer(Modifier.height(14.dp))
            }
            Text(
                text = selectedWatch?.name ?: "No watch selected yet",
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = reason,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (selectedWatch != null) {
                Spacer(Modifier.height(12.dp))
                StatPills(selectedWatch)
            }
            Spacer(Modifier.height(16.dp))
            Button(onClick = onRandomise, modifier = Modifier.fillMaxWidth()) {
                Text("Randomise Today’s Watch")
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onLogWear, modifier = Modifier.fillMaxWidth()) {
                    Text("Log Today’s Wear")
                }
            }
            TextButton(onClick = onEdit, modifier = Modifier.align(Alignment.End)) {
                Icon(Icons.Outlined.Edit, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Edit selected")
            }
        }
    }
}

@Composable
private fun InsightsCard(insights: RotationInsights, totalWatches: Int) {
    PremiumCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.AutoGraph, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("Wear Insights", style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.height(12.dp))
        InsightRow("Collection size", "$totalWatches watches")
        InsightRow("Total wears logged", insights.totalWears.toString())
        InsightRow("Most worn", insights.mostWorn)
        InsightRow("Most neglected", insights.mostNeglected)
        InsightRow("Average wears per watch", "%.1f".format(insights.averageWears))
    }
}

@Composable
private fun WatchCollectionCard(
    watch: WatchItem,
    wornRecently: Boolean,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
    onLogWear: () -> Unit
) {
    PremiumCard {
        if (watch.imageUri != null) {
            WatchImagePreview(imageUri = watch.imageUri, height = 170.dp)
            Spacer(Modifier.height(12.dp))
        }
        Text(watch.name, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(
            "Day: ${watch.dayTags.ifEmpty { listOf("Any") }.joinToString()}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "Mood: ${watch.moodTags.ifEmpty { listOf("Any") }.joinToString()}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        StatPills(watch)
        if (wornRecently) {
            Spacer(Modifier.height(8.dp))
            Text("Recently worn", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
                Text("Edit")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onLogWear, modifier = Modifier.fillMaxWidth()) {
                Text("Log wear")
            }
        }
        TextButton(onClick = onRemove) { Text("Remove") }
    }
}

@Composable
private fun PremiumCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun FilterStrip(
    title: String,
    options: List<String>,
    selected: String,
    onSelected: (String) -> Unit
) {
    PremiumCard {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelected(option) },
                    label = { Text(option) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }
    }
}

@Composable
private fun FilterMultiSelect(
    title: String,
    options: List<String>,
    selectedItems: List<String>,
    onToggle: (String) -> Unit
) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = option in selectedItems,
                    onClick = { onToggle(option) },
                    label = { Text(option) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }
    }
}

@Composable
private fun WatchImagePreview(imageUri: String, height: androidx.compose.ui.unit.Dp) {
    AsyncImage(
        model = imageUri,
        contentDescription = null,
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface),
        contentScale = ContentScale.Crop
    )
}

@Composable
private fun StatPills(watch: WatchItem) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        InsightPill("Wears ${watch.wearCount}")
        InsightPill(lastWornLabel(watch.lastWorn))
    }
}

@Composable
private fun InsightPill(text: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun InsightRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
    Spacer(Modifier.height(8.dp))
}

data class RotationInsights(
    val totalWears: Int,
    val averageWears: Double,
    val mostWorn: String,
    val mostNeglected: String
)

private fun buildInsights(watches: List<WatchItem>): RotationInsights {
    if (watches.isEmpty()) return RotationInsights(0, 0.0, "No data", "No data")
    val total = watches.sumOf { it.wearCount }
    val mostWorn = watches.maxByOrNull { it.wearCount }
    val mostNeglected = watches.minByOrNull {
        if (it.lastWorn == null) Long.MIN_VALUE else daysSince(it.lastWorn).toLong().unaryMinus()
    }
    val neglected = watches.sortedWith(compareBy<WatchItem> { it.lastWorn != null }.thenBy { it.lastWorn ?: "" }).firstOrNull()
    return RotationInsights(
        totalWears = total,
        averageWears = if (watches.isNotEmpty()) total.toDouble() / watches.size else 0.0,
        mostWorn = mostWorn?.let { "${it.name} (${it.wearCount})" } ?: "No data",
        mostNeglected = neglected?.let { "${it.name} (${lastWornLabel(it.lastWorn)})" } ?: "No data"
    )
}

private fun buildReason(watch: WatchItem, day: String, mood: String, recentlyWorn: Boolean): String {
    val parts = mutableListOf<String>()
    if (day != "Any") parts.add("fits an $day")
    if (mood != "Any") parts.add("leans $mood")
    if (!recentlyWorn) parts.add("keeps the rotation fresh")
    if (watch.wearCount == 0) parts.add("hasn’t had a first wear logged yet")
    if (parts.isEmpty()) parts.add("feels like the right all-round pick today")
    return parts.joinToString(", ").replaceFirstChar { it.uppercase() } + "."
}

private fun lastWornLabel(lastWorn: String?): String {
    if (lastWorn == null) return "Never logged"
    val days = daysSince(lastWorn)
    return when {
        days <= 0 -> "Worn today"
        days == 1L -> "Worn 1 day ago"
        else -> "Worn $days days ago"
    }
}

private fun daysSince(lastWorn: String): Long {
    return try {
        ChronoUnit.DAYS.between(LocalDate.parse(lastWorn, formatter), LocalDate.now())
    } catch (_: Exception) {
        0L
    }
}

private fun matchesDay(watch: WatchItem, day: String): Boolean = day == "Any" || watch.dayTags.isEmpty() || day in watch.dayTags
private fun matchesMood(watch: WatchItem, mood: String): Boolean = mood == "Any" || watch.moodTags.isEmpty() || mood in watch.moodTags

private fun toggleSelection(target: MutableList<String>, value: String) {
    if (value in target) target.remove(value) else target.add(value)
}

private fun replaceWatch(watches: MutableList<WatchItem>, updated: WatchItem) {
    val index = watches.indexOfFirst { it.id == updated.id }
    if (index >= 0) watches[index] = updated
}

private fun populateEditor(
    watch: WatchItem,
    setName: (String) -> Unit,
    days: MutableList<String>,
    moods: MutableList<String>,
    setImageUri: (String?) -> Unit,
    setEditingWatchId: (String?) -> Unit
) {
    setName(watch.name)
    days.clear(); days.addAll(watch.dayTags)
    moods.clear(); moods.addAll(watch.moodTags)
    setImageUri(watch.imageUri)
    setEditingWatchId(watch.id)
}

private fun resetEditor(
    setName: (String) -> Unit,
    days: MutableList<String>,
    moods: MutableList<String>,
    setImageUri: (String?) -> Unit,
    setEditingWatchId: (String?) -> Unit
) {
    setName("")
    days.clear()
    moods.clear()
    setImageUri(null)
    setEditingWatchId(null)
}

private fun defaultWatches(): List<WatchItem> = listOf(
    WatchItem(UUID.randomUUID().toString(), "MRG-1", listOf("Office Day", "Social"), listOf("Professional", "Reserved", "Making an Impact")),
    WatchItem(UUID.randomUUID().toString(), "MRG-100", listOf("Office Day", "Social"), listOf("Professional", "Reserved")),
    WatchItem(UUID.randomUUID().toString(), "MTG-1500", listOf("Office Day", "Social"), listOf("Professional", "Making an Impact")),
    WatchItem(UUID.randomUUID().toString(), "GW-9400 Rangeman", listOf("WFH", "Weekend"), listOf("Productive", "Relaxed")),
    WatchItem(UUID.randomUUID().toString(), "GWG-1000 Mudmaster", listOf("Weekend", "Social"), listOf("Making an Impact", "Productive")),
    WatchItem(UUID.randomUUID().toString(), "GX-56 King", listOf("Weekend", "WFH"), listOf("Making an Impact", "Relaxed")),
    WatchItem(UUID.randomUUID().toString(), "DW-6900X", listOf("Weekend", "Social"), listOf("Relaxed", "Making an Impact")),
    WatchItem(UUID.randomUUID().toString(), "GA-2100 Casioak", listOf("Office Day", "Social"), listOf("Professional", "Relaxed"))
)

private fun loadWatches(prefs: SharedPreferences): List<WatchItem> {
    val raw = prefs.getString(KEY_WATCHES, null) ?: return defaultWatches()
    return try {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    WatchItem(
                        id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                        name = obj.getString("name"),
                        dayTags = jsonArrayToStringList(obj.optJSONArray("dayTags") ?: JSONArray()),
                        moodTags = jsonArrayToStringList(obj.optJSONArray("moodTags") ?: JSONArray()),
                        imageUri = obj.optString("imageUri").ifBlank { null },
                        wearCount = obj.optInt("wearCount", 0),
                        lastWorn = obj.optString("lastWorn").ifBlank { null }
                    )
                )
            }
        }
    } catch (_: Exception) {
        defaultWatches()
    }
}

private fun saveWatches(prefs: SharedPreferences, watches: List<WatchItem>) {
    val array = JSONArray()
    watches.forEach { watch ->
        val obj = JSONObject().apply {
            put("id", watch.id)
            put("name", watch.name)
            put("dayTags", JSONArray(watch.dayTags))
            put("moodTags", JSONArray(watch.moodTags))
            put("imageUri", watch.imageUri ?: "")
            put("wearCount", watch.wearCount)
            put("lastWorn", watch.lastWorn ?: "")
        }
        array.put(obj)
    }
    prefs.edit().putString(KEY_WATCHES, array.toString()).apply()
}

private fun loadHistory(prefs: SharedPreferences): List<String> {
    val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
    return try {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) add(array.getString(i))
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveHistory(prefs: SharedPreferences, history: List<String>) {
    prefs.edit().putString(KEY_HISTORY, JSONArray(history).toString()).apply()
}

private fun jsonArrayToStringList(array: JSONArray): List<String> = buildList {
    for (i in 0 until array.length()) add(array.getString(i))
}
