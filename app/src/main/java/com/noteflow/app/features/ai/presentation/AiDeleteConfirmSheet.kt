package com.noteflow.app.features.ai.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noteflow.app.features.ai.domain.AiDeleteCandidate
import com.noteflow.app.features.ai.domain.AiDeleteResolution
import com.noteflow.app.features.ai.domain.AiDeleteResolver

private val SurfaceColor = Color(0xFF1C1B1B)
private val SurfaceHigh = Color(0xFF2A2A2A)
private val PrimaryColor = Color(0xFFCABEFF)
private val ErrorColor = Color(0xFFFF6B6B)
private val OnSurfaceVariant = Color(0xFFC8C5CD)

/**
 * شيت تأكيد عام: بيعرض أسماء العناصر اللي هيتعمل عليها حاجة (حذف أو إكمال)،
 * ومفيش تنفيذ غير لما المستخدم يدوس الزرار.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiConfirmSheet(
    candidates: List<AiDeleteCandidate>,
    title: String,
    subtitle: String,
    confirmLabel: String,
    destructive: Boolean,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedId by remember(candidates) { mutableStateOf(candidates.firstOrNull()?.id) }
    val accent = if (destructive) ErrorColor else PrimaryColor

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceColor,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp)
        ) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, fontSize = 12.sp, color = OnSurfaceVariant)
            Spacer(Modifier.height(14.dp))

            candidates.forEach { candidate ->
                val selected = candidate.id == selectedId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) SurfaceHigh else SurfaceHigh.copy(alpha = 0.4f))
                        .clickable { selectedId = candidate.id }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        if (selected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (selected) PrimaryColor else OnSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(candidate.title, fontSize = 14.sp, color = Color.White, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(accent.copy(alpha = 0.18f))
                        .clickable(enabled = selectedId != null) { selectedId?.let(onConfirm) }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (destructive) Icons.Default.Delete else Icons.Default.Check,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(confirmLabel, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = accent)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(SurfaceHigh)
                        .clickable { onDismiss() }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text("إلغاء", fontSize = 14.sp, color = OnSurfaceVariant)
                }
            }
        }
    }
}

/** شيت تأكيد الحذف (غلاف حوالين AiConfirmSheet). */
@Composable
fun AiDeleteConfirmSheet(
    pending: AiDeleteResolution.Confirmation,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val label = AiDeleteResolver.labelOf(pending.targetType)
    val multiple = pending.candidates.size > 1
    AiConfirmSheet(
        candidates = pending.candidates,
        title = "تأكيد الحذف",
        subtitle = if (multiple) "فيه ${pending.candidates.size} $label مطابقين — اختار اللي عايز تحذفه"
        else "هيتم حذف $label دي نهائياً",
        confirmLabel = "احذف",
        destructive = true,
        onConfirm = onConfirm,
        onDismiss = onDismiss
    )
}
