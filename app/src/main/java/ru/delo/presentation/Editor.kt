package ru.delo.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import ru.delo.domain.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable fun Editor(vm: Desk) {
    val d = vm.current
    var name by rememberSaveable(d.id) { mutableStateOf(d.name) }
    var amount by rememberSaveable(d.id) { mutableStateOf(if (d.amount > 0) d.amount.toString() else "") }
    var due by rememberSaveable(d.id) { mutableStateOf(LocalDate.parse(d.due)) }
    var stage by rememberSaveable(d.id) { mutableStateOf(d.stage) }
    var note by rememberSaveable(d.id) { mutableStateOf(d.note) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val fresh = d.id == 0L
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },title = { Text("Удалить сделку?") },
        text = { Text("«${d.name}» исчезнет из списка. Восстановить запись нельзя.") },
        confirmButton = { TextButton({ confirm = false; vm.commit(d,true) }) { Text("Удалить") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Отмена") } })
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextButton({ vm.navigate(Page.DEALS) }) { Text("‹  Все сделки") }
        Head(if (fresh) "Новая сделка" else "Карточка сделки")
        RussianTextField(name,{ name = it },Modifier.fillMaxWidth(),
            label = { Text("Клиент или проект") },singleLine = true,limit = 100)
        OutlinedTextField(amount,{ amount = it.filter { c -> c in '0'..'9' }.take(9) },
            Modifier.fillMaxWidth(),label = { Text("Сумма, ₽") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Small("Этап сделки")
        stages.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (value,title) ->
                    FilterChip(stage == value,{ stage = value },{ Text(title) },Modifier.weight(1f))
                }
            }
        }
        Surface(onClick = {
            android.app.DatePickerDialog(context,{ _,y,m,day -> due = LocalDate.of(y,m+1,day) },
                due.year,due.monthValue-1,due.dayOfMonth).show()
        },shape = cardShape) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Small("Дата контакта · МСК")
                Text(due.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")),fontWeight = FontWeight.Bold)
            }
        }
        RussianTextField(note,{ note = it },Modifier.fillMaxWidth(),
            label = { Text("Заметка") }, minLines = 2, limit = 500)
        Alert(vm.error)
        Primary("Сохранить", !vm.busy) {
            val n = amount.toLongOrNull() ?: 0
            if (name.isBlank() || n <= 0) vm.error = "Введите название и сумму больше нуля"
            else vm.commit(Deal(d.id,name.trim(),n,due.toString(),stage,note))
        }
        if (!fresh) TextButton({ confirm = true },Modifier.fillMaxWidth(),enabled = !vm.busy) {
            Text("Удалить сделку",color = MaterialTheme.colorScheme.error)
        }
    }
}
