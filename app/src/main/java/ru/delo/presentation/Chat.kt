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

@Composable fun Bubble(text: String, mine: Boolean) {
    Row(Modifier.fillMaxWidth(),horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Surface(color = if (mine) lime else MaterialTheme.colorScheme.surface,
            contentColor = if (mine) forest else MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(18.dp,18.dp,if (mine) 3.dp else 18.dp,if (mine) 18.dp else 3.dp)) {
            Text(text,Modifier.widthIn(max = 306.dp).padding(15.dp),lineHeight = 22.sp)
        }
    }
}
@Composable fun ColumnScope.Chat(vm: Desk) {
    val scroll = rememberLazyListState()
    val keyboard = LocalSoftwareKeyboardController.current
    fun send(s: String) { if (s.isNotBlank() && !vm.busy) { keyboard?.hide(); vm.send(s) } }
    LaunchedEffect(vm.turns) { if (vm.turns.isNotEmpty()) scroll.scrollToItem(vm.turns.size * 2 - 1) }
    Spacer(Modifier.height(18.dp))
    Head("Помощник")
    Small("По вашим сделкам  ·  время по Москве")
    LazyColumn(Modifier.weight(1f).fillMaxWidth(),state = scroll,
        verticalArrangement = Arrangement.spacedBy(12.dp),contentPadding = PaddingValues(vertical = 16.dp)) {
        if (vm.turns.isEmpty()) item {
            Bubble("Покажу ближайшие контакты и суммы сделок. Спросите «Что сегодня?» или напишите «Найди Вектор».",false)
        }
        vm.turns.forEach { t ->
            item { Bubble(t.question,true) }
            item { Bubble(t.answer,false) }
        }
    }
    Alert(vm.error) { vm.navigate(Page.CHAT) }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(listOf("Сводка","Сегодня","Просрочено","Завтра","Крупные сделки","Выиграно","Помощь")) { s ->
            SuggestionChip(onClick = { send(s) },label = { Text(s) },enabled = !vm.busy)
        }
    }
    RussianTextField(vm.draft,{ vm.draft = it },Modifier.fillMaxWidth().padding(bottom = 12.dp),
        placeholder = { Text("Спросите о сделках") },limit = 300,maxLines = 3,shape = cardShape,
        imeAction = ImeAction.Send,
        keyboardActions = KeyboardActions(onSend = { send(vm.draft) }),
        trailingIcon = { IconButton({ send(vm.draft) },enabled = vm.draft.isNotBlank() && !vm.busy) {
            Icon(Icons.Default.Send,"Отправить")
        } })
}

