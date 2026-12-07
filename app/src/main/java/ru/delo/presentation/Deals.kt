package ru.delo.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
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

@Composable fun DealCard(deal: Deal, select: () -> Unit) {
    val late = deal.active && deal.due < today().toString()
    Surface(onClick = select,shape = cardShape,modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(17.dp),verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(deal.name,Modifier.weight(1f),maxLines = 2, overflow = TextOverflow.Ellipsis,
                    fontSize = 17.sp,fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text(money(deal.amount),fontWeight = FontWeight.SemiBold)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val color = when (deal.stage) {
                    "WON" -> lime
                    "NEW" -> Color(0xFFE2EFE9)
                    "TALK" -> Color(0xFFE6E3FC)
                    else -> Color(0xFFE6E6E6)
                }
                Surface(color = color, shape = CircleShape) {
                    Text(stages.getValue(deal.stage),Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        color = forest,fontSize = 12.sp,lineHeight = 15.sp)
                }
                Spacer(Modifier.weight(1f))
                if (deal.active) Text(dateLabel(deal.due),fontSize = 13.sp,
                    color = if (late) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
@Composable fun Summary(rows: List<Deal>) {
    val active = rows.filter { it.active }
    val late = active.count { it.due < today().toString() }
    val day = active.count { it.due == today().toString() }
    Surface(shape = RoundedCornerShape(24.dp),color = forest) {
        Column(Modifier.fillMaxWidth().padding(21.dp),verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("В работе  /  ${active.size}",color = Color.White,fontSize = 15.sp)
            Text(money(active.sumOf { it.amount }),fontSize = 32.sp,fontWeight = FontWeight.Bold,
                lineHeight = 36.sp,color = lime,letterSpacing = (-0.7).sp)
            HorizontalDivider(Modifier.padding(vertical = 5.dp),color = Color.White.copy(alpha = .22f))
            Row(Modifier.fillMaxWidth(),horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Сегодня  $day",color = Color.White)
                Text("Просрочено  $late",color = Color.White)
            }
        }
    }
}
@Composable fun Deals(vm: Desk) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var history by remember { mutableStateOf(false) }
    val previous = vm.ids.mapNotNull { id -> vm.items.find { it.id == id } }
    val inSearch = vm.query.isNotBlank()
    val rows = if (inSearch) vm.results else vm.items
    val scroll = rememberLazyListState()
    LaunchedEffect(vm.query,history) { scroll.scrollToItem(0) }
    fun hide() { history = false; focus.clearFocus(); keyboard?.hide() }
    Row(Modifier.fillMaxWidth().padding(top = 16.dp,bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,horizontalArrangement = Arrangement.SpaceBetween) {
        Head("Сделки")
        FilledIconButton(onClick = { vm.edit(Deal(due = today().toString())) },enabled = !vm.busy) {
            Icon(Icons.Default.Add,"Добавить сделку")
        }
    }
    RussianTextField(vm.query, { history = false; vm.search(it) },
        Modifier.fillMaxWidth().onFocusChanged { history = it.isFocused },
        placeholder = { Text("Найти сделку") },singleLine = true,shape = RoundedCornerShape(18.dp),
        leadingIcon = { Icon(Icons.Default.Search,null) },
        trailingIcon = {
            if (vm.query.isNotEmpty()) IconButton(onClick = { vm.search("",true); hide() }) {
                Icon(Icons.Default.Clear,"Очистить")
            }
        },imeAction = ImeAction.Search,
        keyboardActions = KeyboardActions(onSearch = { hide(); vm.search(vm.query,true) }))
    Spacer(Modifier.height(12.dp))
    if (vm.searching) LinearProgressIndicator(Modifier.fillMaxWidth())
    LazyColumn(state = scroll,verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 22.dp)) {
        if (history && previous.isNotEmpty()) {
            item {
                Row(Modifier.fillMaxWidth(),verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    Small("Недавние")
                    TextButton(onClick = vm::clearHistory) { Text("Очистить историю") }
                }
            }
            items(previous) { d ->
                Text(d.name,Modifier.fillMaxWidth().clickable { hide(); vm.edit(d,true) }.padding(10.dp))
            }
            item { HorizontalDivider() }
        }
        if (vm.error.isNotBlank()) {
            item { Alert(vm.error) { vm.search(vm.query,true) } }
        } else if (!vm.searching && !vm.busy) {
            if (!inSearch) item { Summary(vm.items) }
            item { Small(if (inSearch) "Результаты · ${rows.size}" else "Все сделки · ${rows.size}") }
            if (rows.isEmpty()) item {
                Column(Modifier.padding(vertical = 12.dp),verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (inSearch) "Ничего не найдено" else "Добавьте первую сделку",
                        fontSize = 20.sp,fontWeight = FontWeight.Bold)
                    Small(if (inSearch) "Измените название или попробуйте слово из заметки."
                        else "Нажмите «+», укажите сумму и дату следующего контакта.")
                }
            }
            items(rows,key = { it.id }) { d -> DealCard(d) { hide(); vm.edit(d,inSearch) } }
        }
    }
}
