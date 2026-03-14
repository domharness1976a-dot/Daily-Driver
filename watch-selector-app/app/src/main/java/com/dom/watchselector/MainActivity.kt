package com.dom.watchselector

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.dom.watchselector.ui.theme.WatchSelectorTheme
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WatchSelectorTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    WatchSelectorApp(applicationContext)
                }
            }
        }
    }
}

enum class DayType(val label: String) {
    OFFICE("Office Day"),
    WFH("WFH"),
    WEEKEND("Weekend"),
    SOCIAL("Social")
}

enum class Mood(val label: String) {
    PROFESSIONAL("Professional"),
    PRODUCTIVE("Productive"),
    RELAXED("Relaxed"),
    RESERVED("Reserved"),
    IMPACT("Making an Impact")
}

data class WatchItem(
    val name: String,
    val category: String = "General",
    val suitableDays: Set<DayType> = DayType.entries.toSet(),
    val moods: Set<Mood> = Mood.entries.toSet()
)

data class Suggestion(val watch: WatchItem, val reason: String)

private const val PREFS = "watch_selector_prefs"
private const val KEY_WATCHES = "watches_json"
private const val KEY_HISTORY = "history_json"

@Composable
fun WatchSelectorApp(context: Context) {
    val watches = remember { mutableStateListOf<WatchItem>() }
    val wearHistory = remember { mutableStateListOf<String>() }
    var selectedDay by remember { mutableStateOf<DayType?>(null) }
    var selectedMood by remember { mutableStateOf<Mood?>(null) }
    var suggestion by remember { mutableStateOf<Suggestion?>(null) }

    LaunchedEffect(Unit) {
        watches.clear()
        watches.addAll(WatchStorage.load(context))
        wearHistory.clear()
        wearHistory.addAll(WatchStorage.loadHistory(context))
    }

    fun persistWatches() {
        WatchStorage.save(context, watches.toList())
    }

    fun persistHistory() {
        WatchStorage.saveHistory(context, wearHistory.toList())
    }

    fun randomise() {
        val filteredPool = watches.filter { watch ->
            val dayMatch = selectedDay == null || selectedDay in watch.suitableDays
            val moodMatch = selectedMood == null || selectedMood in watch.moods
            dayMatch && moodMatch
        }

        val recent = wearHistory.take(5).toSet()
        val freshPool = filteredPool.filterNot { it.name in recent }
        val finalPool = if (freshPool.isNotEmpty()) freshPool else filteredPool

        suggestion = finalPool.randomOrNull()?.let { chosen ->
            if (wearHistory.firstOrNull() != chosen.name) {
                wearHistory.remove(chosen.name)
                wearHistory.add(0, chosen.name)
                while (wearHistory.size > 20) wearHistory.removeLast()
                persistHistory()
            }
            Suggestion(chosen, buildReason(chosen, selectedDay, selectedMood, recent.contains(chosen.name)))
        }
    }

    Scaffold { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF090B0F),
                            Color(0xFF131821),
                            Color(0xFF090B0F)
                        )
                    )
                )
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    HeaderCard(total = watches.size)
                }

                item {
                    SuggestionCard(suggestion = suggestion, total = watches.size)
                }

                item {
                    FilterSection(
                        selectedDay = selectedDay,
                        onDaySelect = { selectedDay = if (selectedDay == it) null else it },
                        selectedMood = selectedMood,
                        onMoodSelect = { selectedMood = if (selectedMood == it) null else it }
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { randomise() },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFD0A94C),
                                contentColor = Color(0xFF111317)
                            )
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Randomise")
                        }
                        TextButton(
                            onClick = {
                                selectedDay = null
                                selectedMood = null
                                suggestion = null
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Clear")
                        }
                    }
                }

                item {
                    HistoryCard(wearHistory = wearHistory.toList())
                }

                item {
                    AddWatchSection(
                        onAdd = { watch ->
                            watches.add(0, watch)
                            persistWatches()
                        },
                        onReset = {
                            watches.clear()
                            watches.addAll(defaultCollection())
                            wearHistory.clear()
                            persistWatches()
                            persistHistory()
                            suggestion = null
                        }
                    )
                }

                item {
                    Text(
                        "Your Collection",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (watches.isEmpty()) {
                    item { EmptyCollectionCard() }
                } else {
                    itemsIndexed(watches) { index, watch ->
                        WatchRow(
                            watch = watch,
                            lastWornRank = wearHistory.indexOf(watch.name),
                            onRemove = {
                                watches.removeAt(index)
                                wearHistory.remove(watch.name)
                                persistWatches()
                                persistHistory()
                                if (suggestion?.watch == watch) suggestion = null
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCard(total: Int) {
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = Color(0xFF161C24)),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFFD87C), Color(0xFFB58A2C))
                            ),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Watch, contentDescription = null, tint = Color(0xFF111317))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "Watch Selector",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "A classy daily pick from your collection.",
                        color = Color(0xFFB5C0CF),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1319))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Loaded", color = Color(0xFFB5C0CF), style = MaterialTheme.typography.labelMedium)
                        Text("$total watches", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, tint = Color(0xFFD0A94C))
                        Spacer(Modifier.width(8.dp))
                        Text("Ready for today", color = Color(0xFFD0D7E2))
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionCard(suggestion: Suggestion?, total: Int) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF202834)),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Today’s Pick", color = Color(0xFFD0A94C), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            if (suggestion == null) {
                Text(
                    if (total == 0) "Add a watch to get started." else "Tap randomise to choose what to wear.",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    suggestion.watch.name,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    suggestion.watch.category,
                    color = Color(0xFFD6DEE9),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    suggestion.reason,
                    color = Color(0xFFB9C3D1),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSection(
    selectedDay: DayType?,
    onDaySelect: (DayType) -> Unit,
    selectedMood: Mood?,
    onMoodSelect: (Mood) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF161C24)),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Day Type", color = Color.White, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DayType.entries.forEach { day ->
                    FilterChip(
                        selected = selectedDay == day,
                        onClick = { onDaySelect(day) },
                        label = { Text(day.label) }
                    )
                }
            }

            HorizontalDivider(color = Color(0xFF2A3340))

            Text("Mood", color = Color.White, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Mood.entries.forEach { mood ->
                    FilterChip(
                        selected = selectedMood == mood,
                        onClick = { onMoodSelect(mood) },
                        label = { Text(mood.label) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(wearHistory: List<String>) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF161C24)),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.History, contentDescription = null, tint = Color(0xFFD0A94C))
                Spacer(Modifier.width(8.dp))
                Text("Recent Rotation", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            Text(
                if (wearHistory.isEmpty()) "No wear history yet. First pick will start the rotation."
                else wearHistory.take(5).joinToString("  •  "),
                color = Color(0xFFB9C3D1),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddWatchSection(onAdd: (WatchItem) -> Unit, onReset: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    val selectedDays = remember { mutableStateListOf<DayType>() }
    val selectedMoods = remember { mutableStateListOf<Mood>() }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF161C24)),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Add Watch", color = Color.White, fontWeight = FontWeight.SemiBold)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Watch name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )

            OutlinedTextField(
                value = category,
                onValueChange = { category = it },
                label = { Text("Style or category") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )

            Text("Best for", color = Color(0xFFB9C3D1))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DayType.entries.forEach { day ->
                    FilterChip(
                        selected = selectedDays.contains(day),
                        onClick = {
                            if (selectedDays.contains(day)) selectedDays.remove(day) else selectedDays.add(day)
                        },
                        label = { Text(day.label) }
                    )
                }
            }

            Text("Mood fit", color = Color(0xFFB9C3D1))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Mood.entries.forEach { mood ->
                    FilterChip(
                        selected = selectedMoods.contains(mood),
                        onClick = {
                            if (selectedMoods.contains(mood)) selectedMoods.remove(mood) else selectedMoods.add(mood)
                        },
                        label = { Text(mood.label) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onAdd(
                                WatchItem(
                                    name = name.trim(),
                                    category = category.trim().ifBlank { "General" },
                                    suitableDays = if (selectedDays.isEmpty()) DayType.entries.toSet() else selectedDays.toSet(),
                                    moods = if (selectedMoods.isEmpty()) Mood.entries.toSet() else selectedMoods.toSet()
                                )
                            )
                            name = ""
                            category = ""
                            selectedDays.clear()
                            selectedMoods.clear()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD0A94C),
                        contentColor = Color(0xFF111317)
                    )
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add")
                }
                TextButton(onClick = onReset, modifier = Modifier.weight(1f)) {
                    Text("Reset Default Set")
                }
            }
        }
    }
}

@Composable
private fun EmptyCollectionCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF161C24)),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Checkroom, contentDescription = null, tint = Color(0xFFD0A94C))
            Spacer(Modifier.width(10.dp))
            Text("No watches loaded. Reset the default set or add your own.", color = Color.White)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WatchRow(watch: WatchItem, lastWornRank: Int, onRemove: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF11161D)),
        shape = RoundedCornerShape(22.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(Color(0xFF26303C), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Watch, contentDescription = null, tint = Color(0xFFD0A94C))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(watch.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(watch.category, color = Color(0xFFB5C0CF), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                if (lastWornRank >= 0) {
                    Text(
                        when (lastWornRank) {
                            0 -> "Last worn: most recent"
                            1 -> "Last worn: 2 picks ago"
                            else -> "Last worn: ${lastWornRank + 1} picks ago"
                        },
                        color = Color(0xFFD0A94C),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(Modifier.height(6.dp))
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    watch.suitableDays.take(2).forEach { day ->
                        AssistChip(onClick = {}, label = { Text(day.label) })
                    }
                    watch.moods.take(2).forEach { mood ->
                        AssistChip(onClick = {}, label = { Text(mood.label) })
                    }
                }
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = Color(0xFFE59A9A))
            }
        }
    }
}

private fun buildReason(watch: WatchItem, dayType: DayType?, mood: Mood?, isRecentPick: Boolean): String {
    return when {
        !isRecentPick && dayType == DayType.OFFICE && mood == Mood.PROFESSIONAL -> "Clean, sharp and not recently worn."
        !isRecentPick && dayType == DayType.OFFICE && mood == Mood.IMPACT -> "Strong presence for a visible office day."
        !isRecentPick && dayType == DayType.WFH && mood == Mood.PRODUCTIVE -> "Practical, comfortable and fresh in the rotation."
        !isRecentPick && dayType == DayType.WEEKEND && mood == Mood.RELAXED -> "Easy weekend wear that keeps the rotation moving."
        !isRecentPick && dayType == DayType.SOCIAL && mood == Mood.IMPACT -> "Best fit for making an impression tonight."
        mood == Mood.RESERVED -> "Quiet choice with proper collector credibility."
        mood == Mood.PROFESSIONAL -> "Professional enough without turning bland."
        mood == Mood.PRODUCTIVE -> "Functional energy suits the day well."
        mood == Mood.RELAXED -> "Low effort, right tone."
        mood == Mood.IMPACT -> "Confident pick with real wrist presence."
        dayType == DayType.WFH -> "Useful, comfortable and easy to live with."
        dayType == DayType.WEEKEND -> "Natural weekend reach with no fuss."
        dayType == DayType.SOCIAL -> "This fits a social setting naturally."
        isRecentPick -> "Still fits today, even though it was worn recently."
        else -> when (watch.category.lowercase()) {
            "heritage titanium" -> "Heritage feel with understated class."
            "tool watch" -> "Tough, useful and never out of place."
            "full metal square" -> "Crisp and versatile with clean lines."
            else -> "It suits the tone of today."
        }
    }
}

private object WatchStorage {
    fun load(context: Context): List<WatchItem> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_WATCHES, null) ?: return defaultCollection()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        WatchItem(
                            name = obj.getString("name"),
                            category = obj.optString("category", "General"),
                            suitableDays = decodeDays(obj.optJSONArray("days")),
                            moods = decodeMoods(obj.optJSONArray("moods"))
                        )
                    )
                }
            }
        }.getOrElse { defaultCollection() }
    }

    fun save(context: Context, watches: List<WatchItem>) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val array = JSONArray()
        watches.forEach { watch ->
            val obj = JSONObject().apply {
                put("name", watch.name)
                put("category", watch.category)
                put("days", JSONArray(watch.suitableDays.map { it.name }))
                put("moods", JSONArray(watch.moods.map { it.name }))
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_WATCHES, array.toString()).apply()
    }

    fun loadHistory(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { idx -> array.getString(idx) }
        }.getOrElse { emptyList() }
    }

    fun saveHistory(context: Context, history: List<String>) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_HISTORY, JSONArray(history).toString()).apply()
    }

    private fun decodeDays(array: JSONArray?): Set<DayType> {
        if (array == null || array.length() == 0) return DayType.entries.toSet()
        return buildSet {
            for (i in 0 until array.length()) {
                runCatching { DayType.valueOf(array.getString(i)) }.getOrNull()?.let { add(it) }
            }
        }.ifEmpty { DayType.entries.toSet() }
    }

    private fun decodeMoods(array: JSONArray?): Set<Mood> {
        if (array == null || array.length() == 0) return Mood.entries.toSet()
        return buildSet {
            for (i in 0 until array.length()) {
                runCatching { Mood.valueOf(array.getString(i)) }.getOrNull()?.let { add(it) }
            }
        }.ifEmpty { Mood.entries.toSet() }
    }
}

private fun defaultCollection(): List<WatchItem> = listOf(
    WatchItem(
        name = "DW-6900X-8C2V Extreme",
        category = "Heritage Digital",
        suitableDays = setOf(DayType.WEEKEND, DayType.SOCIAL),
        moods = setOf(Mood.RELAXED, Mood.IMPACT)
    ),
    WatchItem(
        name = "DW-6900 Paracord",
        category = "Custom Utility",
        suitableDays = setOf(DayType.WFH, DayType.WEEKEND, DayType.SOCIAL),
        moods = setOf(Mood.PRODUCTIVE, Mood.RELAXED)
    ),
    WatchItem(
        name = "GX-56MF-1 King",
        category = "Oversized Tool Watch",
        suitableDays = setOf(DayType.WFH, DayType.WEEKEND),
        moods = setOf(Mood.PRODUCTIVE, Mood.IMPACT)
    ),
    WatchItem(
        name = "GW-M5610U Metal",
        category = "Full Metal Square",
        suitableDays = setOf(DayType.OFFICE, DayType.WFH),
        moods = setOf(Mood.PROFESSIONAL, Mood.PRODUCTIVE, Mood.RESERVED)
    ),
    WatchItem(
        name = "MTG-1500-9AJF",
        category = "Premium Ana-Digi",
        suitableDays = setOf(DayType.OFFICE, DayType.SOCIAL),
        moods = setOf(Mood.PROFESSIONAL, Mood.IMPACT)
    ),
    WatchItem(
        name = "MRG-1",
        category = "Heritage Titanium",
        suitableDays = setOf(DayType.OFFICE, DayType.SOCIAL),
        moods = setOf(Mood.PROFESSIONAL, Mood.RESERVED)
    ),
    WatchItem(
        name = "MRG-100",
        category = "Heritage Titanium",
        suitableDays = setOf(DayType.OFFICE, DayType.SOCIAL),
        moods = setOf(Mood.PROFESSIONAL, Mood.RESERVED)
    ),
    WatchItem(
        name = "GW-9400 Rangeman",
        category = "Tool Watch",
        suitableDays = setOf(DayType.WFH, DayType.WEEKEND),
        moods = setOf(Mood.PRODUCTIVE, Mood.IMPACT)
    ),
    WatchItem(
        name = "GWG-1000 Mudmaster",
        category = "Master of G",
        suitableDays = setOf(DayType.WEEKEND, DayType.SOCIAL),
        moods = setOf(Mood.IMPACT, Mood.PRODUCTIVE)
    ),
    WatchItem(
        name = "GWF-1000 Frogman",
        category = "Master of G",
        suitableDays = setOf(DayType.WEEKEND, DayType.SOCIAL),
        moods = setOf(Mood.IMPACT, Mood.RELAXED)
    ),
    WatchItem(
        name = "DW-8200 Frogman",
        category = "Vintage Tool",
        suitableDays = setOf(DayType.WEEKEND, DayType.SOCIAL),
        moods = setOf(Mood.RELAXED, Mood.IMPACT)
    ),
    WatchItem(
        name = "GW-8900A",
        category = "Sport Digital",
        suitableDays = setOf(DayType.WFH, DayType.WEEKEND),
        moods = setOf(Mood.PRODUCTIVE, Mood.RELAXED)
    ),
    WatchItem(
        name = "GA-2100B Casioak Steel Mod",
        category = "Modern Design",
        suitableDays = setOf(DayType.OFFICE, DayType.SOCIAL),
        moods = setOf(Mood.PROFESSIONAL, Mood.IMPACT)
    ),
    WatchItem(
        name = "GW-M5610U Resin Negative",
        category = "Stealth Digital",
        suitableDays = setOf(DayType.WFH, DayType.WEEKEND),
        moods = setOf(Mood.RESERVED, Mood.PRODUCTIVE)
    ),
    WatchItem(
        name = "GR-B200 Gravitymaster",
        category = "Aviation Tool",
        suitableDays = setOf(DayType.WFH, DayType.SOCIAL),
        moods = setOf(Mood.PRODUCTIVE, Mood.IMPACT)
    ),
    WatchItem(
        name = "GBD-800 Green Grey",
        category = "Step Tracker",
        suitableDays = setOf(DayType.WFH, DayType.WEEKEND),
        moods = setOf(Mood.PRODUCTIVE, Mood.RELAXED)
    ),
    WatchItem(
        name = "GBD-200UU-9ER",
        category = "Modern Utility",
        suitableDays = setOf(DayType.WFH, DayType.WEEKEND),
        moods = setOf(Mood.PRODUCTIVE, Mood.RELAXED)
    ),
    WatchItem(
        name = "GW-9500MEC-1 Mudman",
        category = "Master of G",
        suitableDays = setOf(DayType.WFH, DayType.WEEKEND),
        moods = setOf(Mood.PRODUCTIVE, Mood.IMPACT)
    ),
    WatchItem(
        name = "G-9000 Mudman",
        category = "Tool Watch",
        suitableDays = setOf(DayType.WEEKEND, DayType.WFH),
        moods = setOf(Mood.PRODUCTIVE, Mood.RELAXED)
    ),
    WatchItem(
        name = "GMW-B5000BD-1ER",
        category = "Full Metal Square",
        suitableDays = setOf(DayType.OFFICE, DayType.SOCIAL),
        moods = setOf(Mood.PROFESSIONAL, Mood.RESERVED, Mood.IMPACT)
    )
)
