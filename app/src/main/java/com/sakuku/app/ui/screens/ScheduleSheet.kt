package com.sakuku.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sakuku.app.data.local.ScheduleCategory
import com.sakuku.app.data.local.ScheduleEntity
import com.sakuku.app.domain.MoneyFormatter
import com.sakuku.app.domain.ScheduleCalculator
import com.sakuku.app.ui.theme.SakuKuNumericStyles
import com.sakuku.app.ui.theme.SakuKuRadius
import com.sakuku.app.ui.theme.SakuKuSpacing
import com.sakuku.app.ui.theme.SakuKuThemeTokens
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val sheetDateLocale = Locale.Builder().setLanguage("id").setRegion("ID").build()
private val sheetDateFmt = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", sheetDateLocale)

@OptIn(ExperimentalMaterial3Api::class)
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = SakuKuSpacing.md, vertical = SakuKuSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingSchedule == null) "Tambah Jadwal & Pengingat" else "Ubah Jadwal",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary
                )
                if (editingSchedule != null) {
                    IconButton(onClick = { onDelete(editingSchedule.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Hapus jadwal",
                            tint = colors.expense
                        )
                    }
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
                shape = RoundedCornerShape(SakuKuRadius.input),
                modifier = Modifier.fillMaxWidth()
            )

            // Category chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val cats = listOf(
                    ScheduleCategory.WORK to "Jadwal Kerja",
                    ScheduleCategory.MEETING to "Rapat",
                    ScheduleCategory.BILL to "Tagihan",
                    ScheduleCategory.PERSONAL to "Pribadi"
                )
                items(cats) { (cat, label) ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(label) },
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    )
                }
            }

            // Date selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Tanggal: ${selectedDate.format(sheetDateFmt)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { dateEpochDay -= 1 },
                        shape = RoundedCornerShape(SakuKuRadius.chip),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) { Text("-1 Hari") }
                    OutlinedButton(
                        onClick = { dateEpochDay = LocalDate.now().toEpochDay() },
                        shape = RoundedCornerShape(SakuKuRadius.chip),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) { Text("Hari Ini") }
                    OutlinedButton(
                        onClick = { dateEpochDay = LocalDate.now().plusDays(1).toEpochDay() },
                        shape = RoundedCornerShape(SakuKuRadius.chip),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) { Text("Besok") }
                    OutlinedButton(
                        onClick = { dateEpochDay += 1 },
                        shape = RoundedCornerShape(SakuKuRadius.chip),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                    ) { Text("+1") }
                }
            }

            // Time selector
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
                        OutlinedButton(
                            onClick = {
                                startMinute = (startMinute - 30).coerceAtLeast(0)
                                if (endMinute < startMinute) endMinute = (startMinute + 60).coerceAtMost(1435)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("-30m") }
                        OutlinedButton(
                            onClick = {
                                startMinute = (startMinute + 30).coerceAtMost(1410)
                                if (endMinute < startMinute) endMinute = (startMinute + 60).coerceAtMost(1435)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("+30m") }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Selesai: ${ScheduleCalculator.formatMinuteOfDay(endMinute)}",
                        style = SakuKuNumericStyles.rowAmount,
                        color = colors.textPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { endMinute = (endMinute - 30).coerceAtLeast(startMinute) },
                            modifier = Modifier.weight(1f)
                        ) { Text("-30m") }
                        OutlinedButton(
                            onClick = { endMinute = (endMinute + 30).coerceAtMost(1435) },
                            modifier = Modifier.weight(1f)
                        ) { Text("+30m") }
                    }
                }
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it.take(60) },
                label = { Text("Lokasi / Tempat (Opsional)") },
                placeholder = { Text("Contoh: Kantor Pusat / WFH") },
                singleLine = true,
                shape = RoundedCornerShape(SakuKuRadius.input),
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
                    if (parsed != null) Text(MoneyFormatter.formatRupiah(parsed))
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                shape = RoundedCornerShape(SakuKuRadius.input),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(140) },
                label = { Text("Catatan (Opsional)") },
                singleLine = true,
                shape = RoundedCornerShape(SakuKuRadius.input),
                modifier = Modifier.fillMaxWidth()
            )

            // Reminder lead time chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Pengingat Sebelum Mulai",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val options = listOf(
                        -1 to "Mati",
                        0 to "Tepat waktu",
                        10 to "10 mnt",
                        15 to "15 mnt",
                        30 to "30 mnt",
                        60 to "1 jam"
                    )
                    items(options) { (mins, label) ->
                        FilterChip(
                            selected = reminderMinutes == mins,
                            onClick = { reminderMinutes = mins },
                            label = { Text(label) },
                            modifier = Modifier.defaultMinSize(minHeight = 44.dp)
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
                    Text(
                        text = "Tampilkan di Dynamic Island",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Kirim live countdown ke Dynamic Island / HyperOS Super Island",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted
                    )
                }
                Switch(
                    checked = dynamicIslandEnabled,
                    onCheckedChange = { dynamicIslandEnabled = it }
                )
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.expense
                )
            }

            Button(
                onClick = {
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
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                shape = RoundedCornerShape(SakuKuRadius.input),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = if (editingSchedule == null) "Simpan Jadwal" else "Perbarui Jadwal",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
