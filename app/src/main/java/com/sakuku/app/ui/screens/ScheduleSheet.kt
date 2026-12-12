package com.sakuku.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakuku.app.data.local.ScheduleCategory
import com.sakuku.app.data.local.ScheduleEntity
import com.sakuku.app.domain.MoneyFormatter
import com.sakuku.app.domain.ScheduleCalculator
import com.sakuku.app.ui.components.LiquidGlassBottomSheetOverlay
import com.sakuku.app.ui.components.WordRevealHeading
import com.sakuku.app.ui.theme.SakuKuNumericStyles
import com.sakuku.app.ui.theme.SakuKuThemeTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val sheetDateLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
private val sheetDateFmt = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", sheetDateLocale)

@Composable
fun ScheduleSheet(
    editingSchedule: ScheduleEntity?,
    initialDate: LocalDate,
    onDismiss: () -> Unit,
    onSubmit: (
        existingId: String?,
        title: String,
        category: ScheduleCategory,
        dateEpochDay: Long,
        startMinute: Int,
        endMinute: Int,
        location: String,
        note: String,
        amount: Long?,
        reminderMinutesBefore: Int,
        dynamicIslandEnabled: Boolean
    ) -> Unit,
    onDelete: (String) -> Unit
) {
    val colors = SakuKuThemeTokens.colors

    var title by remember(editingSchedule?.id) { mutableStateOf(editingSchedule?.title ?: "") }
    var category by remember(editingSchedule?.id) { mutableStateOf(editingSchedule?.category ?: ScheduleCategory.WORK) }
    var dateEpochDay by remember(editingSchedule?.id, initialDate) {
        mutableLongStateOf(editingSchedule?.dateEpochDay ?: initialDate.toEpochDay())
    }
    var startMinute by remember(editingSchedule?.id) { mutableIntStateOf(editingSchedule?.startMinute ?: 9 * 60) }
    var endMinute by remember(editingSchedule?.id) { mutableIntStateOf(editingSchedule?.endMinute ?: 17 * 60) }
    var location by remember(editingSchedule?.id) { mutableStateOf(editingSchedule?.location ?: "") }
    var note by remember(editingSchedule?.id) { mutableStateOf(editingSchedule?.note ?: "") }
    var amountDigits by remember(editingSchedule?.id) {
        mutableStateOf(editingSchedule?.amount?.toString() ?: "")
    }
    var reminderMinutes by remember(editingSchedule?.id) {
        mutableIntStateOf(editingSchedule?.reminderMinutesBefore ?: 15)
    }
    var dynamicIslandEnabled by remember(editingSchedule?.id) {
        mutableStateOf(editingSchedule?.dynamicIslandEnabled ?: true)
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val selectedDate = LocalDate.ofEpochDay(dateEpochDay)
    val glassFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.65f),
        unfocusedContainerColor = Color.White.copy(alpha = if (colors.isDark) 0.06f else 0.45f),
        focusedBorderColor = colors.accentBlue,
        unfocusedBorderColor = colors.border,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedLabelColor = colors.accentBlue,
        unfocusedLabelColor = colors.textMuted
    )

    LiquidGlassBottomSheetOverlay(
        visible = true,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                WordRevealHeading(
                    text = if (editingSchedule == null) "Tambah Jadwal & Pengingat" else "Ubah Jadwal",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editingSchedule != null) {
                        SheetGlassIconBtn(
                            icon = Icons.Outlined.DeleteOutline,
                            desc = "Hapus jadwal",
                            tint = colors.expense,
                            onClick = { onDelete(editingSchedule.id) }
                        )
                    }
                    SheetGlassIconBtn(
                        icon = Icons.Outlined.Close,
                        desc = "Tutup",
                        tint = colors.textPrimary,
                        onClick = onDismiss
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it.take(64)
                    errorMessage = null
                },
                label = { Text("Nama Jadwal / Pengingat") },
                placeholder = { Text("Contoh: Shift Kerja Pagi / Bayar WiFi") },
                isError = errorMessage != null && title.isBlank(),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = glassFieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val cats = listOf(
                    ScheduleCategory.WORK to "Jadwal Kerja",
                    ScheduleCategory.MEETING to "Rapat",
                    ScheduleCategory.BILL to "Tagihan",
                    ScheduleCategory.PERSONAL to "Pribadi"
                )
                items(cats) { (cat, label) ->
                    GlassPillSelectChip(
                        label = label,
                        selected = category == cat,
                        onClick = { category = cat }
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Tanggal: ${selectedDate.format(sheetDateFmt)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPillSelectChip("-1", false, { dateEpochDay -= 1 }, Modifier.weight(0.8f))
                    GlassPillSelectChip("Hari Ini", dateEpochDay == LocalDate.now().toEpochDay(), { dateEpochDay = LocalDate.now().toEpochDay() }, Modifier.weight(1.2f))
                    GlassPillSelectChip("Besok", dateEpochDay == LocalDate.now().plusDays(1).toEpochDay(), { dateEpochDay = LocalDate.now().plusDays(1).toEpochDay() }, Modifier.weight(1f))
                    GlassPillSelectChip("+1", false, { dateEpochDay += 1 }, Modifier.weight(0.8f))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Mulai: ${ScheduleCalculator.formatMinuteOfDay(startMinute)}",
                        style = SakuKuNumericStyles.rowAmount,
                        color = colors.textPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlassPillSelectChip("-30m", false, {
                            startMinute = (startMinute - 30).coerceAtLeast(0)
                            if (endMinute < startMinute) endMinute = (startMinute + 60).coerceAtMost(1435)
                        }, Modifier.weight(1f))
                        GlassPillSelectChip("+30m", false, {
                            startMinute = (startMinute + 30).coerceAtMost(1410)
                            if (endMinute < startMinute) endMinute = (startMinute + 60).coerceAtMost(1435)
                        }, Modifier.weight(1f))
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Selesai: ${ScheduleCalculator.formatMinuteOfDay(endMinute)}",
                        style = SakuKuNumericStyles.rowAmount,
                        color = colors.textPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlassPillSelectChip("-30m", false, {
                            endMinute = (endMinute - 30).coerceAtLeast(startMinute)
                        }, Modifier.weight(1f))
                        GlassPillSelectChip("+30m", false, {
                            endMinute = (endMinute + 30).coerceAtMost(1435)
                        }, Modifier.weight(1f))
                    }
                }
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it.take(60) },
                label = { Text("Lokasi / Tempat (Opsional)") },
                placeholder = { Text("Contoh: Kantor Pusat / WFH") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = glassFieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = amountDigits,
                onValueChange = { amountDigits = MoneyFormatter.sanitizeDigits(it) },
                label = {
                    Text(
                        if (category == ScheduleCategory.BILL) "Nominal Tagihan (Rp, Opsional)"
                        else "Nominal Honor / Target (Rp, Opsional)"
                    )
                },
                placeholder = { Text("Contoh: 250000") },
                supportingText = {
                    val parsed = MoneyFormatter.parsePositiveRupiahInput(amountDigits)
                    if (parsed != null) Text(MoneyFormatter.formatRupiah(parsed), color = colors.primary)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = glassFieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(140) },
                label = { Text("Catatan (Opsional)") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = glassFieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Pengingat Sebelum Mulai",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val options = listOf(-1 to "Mati", 0 to "Tepat waktu", 10 to "10 mnt", 15 to "15 mnt", 30 to "30 mnt", 60 to "1 jam")
                    items(options) { (mins, label) ->
                        GlassPillSelectChip(
                            label = label,
                            selected = reminderMinutes == mins,
                            accent = colors.primary,
                            onClick = { reminderMinutes = mins }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Tampilkan di Dynamic Island", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text("Kirim live countdown ke Dynamic Island / HyperOS", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                }
                Switch(
                    checked = dynamicIslandEnabled,
                    onCheckedChange = { dynamicIslandEnabled = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = colors.primary, checkedThumbColor = Color.White)
                )
            }

            if (errorMessage != null) {
                Text(text = errorMessage!!, style = MaterialTheme.typography.bodySmall, color = colors.expense)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(colors.accentBlue, colors.primary)))
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.42f)), RoundedCornerShape(20.dp))
                    .clickable {
                        if (title.trim().isEmpty()) {
                            errorMessage = "Judul jadwal wajib diisi"
                        } else if (endMinute < startMinute) {
                            errorMessage = "Jam selesai harus setelah jam mulai"
                        } else {
                            onSubmit(
                                editingSchedule?.id,
                                title.trim(),
                                category,
                                dateEpochDay,
                                startMinute,
                                endMinute,
                                location.trim(),
                                note.trim(),
                                MoneyFormatter.parsePositiveRupiahInput(amountDigits),
                                reminderMinutes,
                                dynamicIslandEnabled
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (editingSchedule == null) "Simpan Jadwal" else "Perbarui Jadwal",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}
