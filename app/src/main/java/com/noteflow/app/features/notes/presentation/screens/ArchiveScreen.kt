package com.noteflow.app.features.notes.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.LayoutDirection
import androidx.hilt.navigation.compose.hiltViewModel
import com.noteflow.app.features.notes.domain.model.Note
import com.noteflow.app.features.notes.presentation.NoteViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BgColor = Color(0xFF131313)
private val SurfaceColor = Color(0xFF1C1B1B)
private val PrimaryColor = Color(0xFFCABEFF)
private val OnSurfaceVariant = Color(0xFFC8C5CD)

/**
 * الأرشيف: كل الملاحظات المؤرشفة، مع استرجاع. الأرشفة نفسها من قائمة ⋮ في المحرر.
 */
@Composable
fun ArchiveScreen(
    onBack: () -> Unit = {},
    onNoteClick: (Long) -> Unit,
    viewModel: NoteViewModel = hiltViewModel()
) {
    val archived by viewModel.archivedNotes.collectAsState()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BgColor)
                .testTag("archive_screen")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "رجوع", tint = OnSurfaceVariant)
                }
                Text(
                    "الأرشيف",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Text(
                "الملاحظات المؤرشفة مش بتظهر في قائمة الملاحظات، وبترجع بأي وقت.",
                fontSize = 12.sp,
                color = OnSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            if (archived.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(64.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("مفيش ملاحظات مؤرشفة", color = OnSurfaceVariant, fontSize = 15.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    items(archived, key = { it.id }) { note ->
                        ArchivedNoteCard(
                            note = note,
                            onOpen = { onNoteClick(note.id) },
                            onRestore = { viewModel.restoreNote(note) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchivedNoteCard(note: Note, onOpen: () -> Unit, onRestore: () -> Unit) {
    val archivedLabel = remember(note.archivedAt) {
        note.archivedAt?.let {
            SimpleDateFormat("d MMMM yyyy", Locale("ar")).format(Date(it))
        } ?: ""
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceColor)
            .clickable { onOpen() }
            .padding(16.dp)
    ) {
        Text(
            text = note.title.ifBlank { "بدون عنوان" },
            fontWeight = FontWeight.Bold,
            color = Color.White,
            fontSize = 16.sp
        )
        if (archivedLabel.isNotBlank()) {
            Text("اتأرشفت في $archivedLabel", fontSize = 11.sp, color = OnSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(onClick = onRestore) {
            Icon(
                Icons.Default.Unarchive,
                contentDescription = "استرجاع: ${note.title}",
                tint = PrimaryColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("استرجاع", color = PrimaryColor, fontSize = 13.sp)
        }
    }
}
