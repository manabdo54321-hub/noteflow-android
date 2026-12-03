package com.noteflow.app.features.habits.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel

private val BgColor = Color(0xFF131313)
private val SurfaceColor = Color(0xFF1C1B1B)
private val SurfaceHigh = Color(0xFF2A2A2A)
private val PrimaryColor = Color(0xFFCABEFF)
private val OnSurfaceVariant = Color(0xFFC8C5CD)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsScreen(
    onBack: () -> Unit,
    viewModel: HabitsViewModel = hiltViewModel()
) {
    val rows by viewModel.rows.collectAsState()
    var showAdd by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = BgColor,
            topBar = {
                TopAppBar(
                    title = { Text("العادات", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowForward, contentDescription = "رجوع", tint = Color.White)
                        }
                    },
                    actions = {
                        IconButton(onClick = { showAdd = true }) {
                            Icon(Icons.Default.Add, contentDescription = "عادة جديدة", tint = PrimaryColor)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = BgColor)
                )
            }
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                if (rows.isEmpty()) {
                    Spacer(modifier = Modifier.height(60.dp))
                    Text("مفيش عادات لسه", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("ابدأ بحاجة صغيرة تكرّرها كل يوم.", color = OnSurfaceVariant, fontSize = 12.sp)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(rows) { row ->
                            HabitRowCard(
                                row = row,
                                onToggle = { viewModel.toggleToday(row.id) },
                                onArchive = { viewModel.archiveHabit(row.id) }
                            )
                        }
                    }
                }
            }
        }

        if (showAdd) {
            var name by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showAdd = false },
                containerColor = SurfaceColor,
                title = { Text("عادة جديدة", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text("اسم العادة") }
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = name.isNotBlank(),
                        onClick = {
                            viewModel.addHabit(name)
                            showAdd = false
                        }
                    ) { Text("أضف", color = if (name.isNotBlank()) PrimaryColor else OnSurfaceVariant) }
                },
                dismissButton = {
                    TextButton(onClick = { showAdd = false }) { Text("إلغاء", color = OnSurfaceVariant) }

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel

private val BgColor = Color(0xFF131313)
private val SurfaceColor = Color(0xFF1C1B1B)
private val SurfaceHigh = Color(0xFF2A2A2A)
private val PrimaryColor = Color(0xFFCABEFF)
private val OnSurfaceVariant = Color(0xFFC8C5CD)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsScreen(
    onBack: () -> Unit,
    viewModel: HabitsViewModel = hiltViewModel()
) {
    val rows by viewModel.rows.collectAsState()
    var showAdd by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = BgColor,
            topBar = {
                TopAppBar(
                    title = { Text("العادات", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowForward, contentDescription = "رجوع", tint = Color.White)
                        }
                    },
                    actions = {
                        IconButton(onClick = { showAdd = true }) {
                            Icon(Icons.Default.Add, contentDescription = "عادة جديدة", tint = PrimaryColor)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = BgColor)
                )
            }
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
                if (rows.isEmpty()) {
                    Spacer(modifier = Modifier.height(60.dp))
                    Text("مفيش عادات لسه", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("ابدأ بحاجة صغيرة تكرّرها كل يوم.", color = OnSurfaceVariant, fontSize = 12.sp)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(rows) { row ->
                            HabitRowCard(
                                row = row,
                                onToggle = { viewModel.toggleToday(row.id) },
                                onArchive = { viewModel.archiveHabit(row.id) }
                            )
                        }
                    }
                }
            }
        }

        if (showAdd) {
            var name by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showAdd = false },
                containerColor = SurfaceColor,
                title = { Text("عادة جديدة", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text("اسم العادة") }
                    )
                },
                confirmButton = {
                    TextButton(
                        enabled = name.isNotBlank(),
                        onClick = {
                            viewModel.addHabit(name)
                            showAdd = false
                        }
                    ) { Text("أضف", color = if (name.isNotBlank()) PrimaryColor else OnSurfaceVariant) }
                },
                dismissButton = {
                    TextButton(onClick = { showAdd = false }) { Text("إلغاء", color = OnSurfaceVariant) }
                }
            )
        }
    }
}

@Composable
private fun HabitRowCard(
    row: HabitsViewModel.HabitRow,
    onToggle: () -> Unit,
    onArchive: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceColor)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(if (row.doneToday) PrimaryColor else SurfaceHigh)
                .clickable { onToggle() },
            contentAlignment = Alignment.Center
        ) {
            if (row.doneToday) {
                Icon(Icons.Default.Check, contentDescription = "تم", tint = Color(0xFF131313), modifier = Modifier.size(16.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(row.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("🔥 ${row.streak}", fontSize = 11.sp, color = OnSurfaceVariant)
                Box(
                    modifier = Modifier.height(4.dp).weight(1f)
                        .clip(RoundedCornerShape(2.dp))
                        .background(SurfaceHigh)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(row.weeklyRate / 100f)
                            .clip(RoundedCornerShape(2.dp))
                            .background(PrimaryColor)
                    )
                }
                Text("${row.weeklyRate}%", fontSize = 11.sp, color = OnSurfaceVariant)
            }
        }
        Text(
            "أرشفة",
            fontSize = 11.sp,
            color = OnSurfaceVariant,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onArchive() }.padding(4.dp)
        )
    }
}
