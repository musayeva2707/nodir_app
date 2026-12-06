@file:OptIn(ExperimentalLayoutApi::class)

package uz.nodir.app.studio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import uz.nodir.app.Routes
import uz.nodir.app.ai.ChatMessage
import uz.nodir.app.ai.ChatRole
import uz.nodir.app.ai.Concept
import uz.nodir.app.ui.components.DesignImage
import uz.nodir.app.ui.components.NodirTopBar
import uz.nodir.app.ui.components.SuggestionChip
import uz.nodir.app.ui.components.TextAction
import uz.nodir.app.ui.components.jewelryBackdrop
import uz.nodir.app.ui.theme.NodirColors
import uz.nodir.app.ui.theme.NodirShapes
import uz.nodir.app.ui.theme.NodirType

/** A-06: a short conversation that ends with designs right in the chat. */
@Composable
fun ChatScreen(studio: StudioViewModel, nav: NavHostController) {
    val s by studio.state.collectAsStateWithLifecycle()
    var input by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) studio.sendChatImage(uri)
    }

    LaunchedEffect(Unit) { studio.startChat() }
    LaunchedEffect(s.chat.size, s.chatBusy) {
        val count = s.chat.size + if (s.chatBusy) 1 else 0
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    val busy = s.chatBusy || s.chat.any { it.generating }
    val userTurns = s.chat.count { it.role == ChatRole.User }
    val showMeReady = (s.chatReady || userTurns >= 3) && !busy

    fun send(text: String) {
        if (busy) return
        studio.sendChat(text)
        input = ""
    }

    fun edit(c: Concept) {
        studio.keep(c, source = "chat")
        nav.navigate(Routes.Edit)
    }

    Column(Modifier.fillMaxSize().background(NodirColors.Background).imePadding()) {
        NodirTopBar(
            title = "Design assistant",
            subtitle = if (s.demoMode) "Demo mode" else "Powered by Claude",
            onBack = { nav.popBackStack() },
            actions = {
                IconButton(onClick = { studio.startChat(fresh = true) }, enabled = !busy) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Start over")
                }
            },
        )
        HorizontalDivider(color = NodirColors.Border)
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(s.chat, key = { it.id }) { m ->
                val isLastAssistant = m.role == ChatRole.Assistant && m.id == s.chat.lastOrNull()?.id
                MessageBubble(
                    m,
                    showQuickReplies = isLastAssistant && !busy,
                    onQuickReply = { send(it) },
                    onEdit = ::edit,
                )
            }
            if (s.chatBusy) {
                item(key = "typing") { TypingBubble() }
            }
        }
        if (showMeReady) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(NodirColors.Primary)
                        .clickable { studio.showMe() }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Show me designs", style = NodirType.Button, color = Color.White)
                }
            }
        }
        HorizontalDivider(color = NodirColors.Border)
        Row(
            Modifier.fillMaxWidth().background(NodirColors.Surface).padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !busy) {
                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Attach a picture", tint = NodirColors.Primary)
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(500) },
                placeholder = { Text("Type your answer…") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { send(input) }),
            )
            IconButton(onClick = { send(input) }, enabled = input.isNotBlank() && !busy) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = if (input.isNotBlank() && !busy) NodirColors.Primary else NodirColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun MessageBubble(m: ChatMessage, showQuickReplies: Boolean, onQuickReply: (String) -> Unit, onEdit: (Concept) -> Unit) {
    val mine = m.role == ChatRole.User
    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (mine) Alignment.End else Alignment.Start) {
        if (m.images.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { m.images.forEach { ReferenceThumb(it, size = 96.dp) } }
            Spacer(Modifier.size(6.dp))
        }
        if (m.text.isNotBlank()) {
            Row(
                Modifier
                    .widthIn(max = 300.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 18.dp, topEnd = 18.dp,
                            bottomStart = if (mine) 18.dp else 4.dp, bottomEnd = if (mine) 4.dp else 18.dp,
                        ),
                    )
                    .background(if (mine) NodirColors.Primary else NodirColors.Surface)
                    .then(if (mine) Modifier else Modifier.border(1.dp, NodirColors.Border, RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 4.dp, bottomEnd = 18.dp)))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (m.generating) {
                    CircularProgressIndicator(Modifier.size(16.dp), color = NodirColors.Primary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                }
                Text(m.text, style = NodirType.Body, color = if (mine) Color.White else NodirColors.TextPrimary)
            }
        }
        if (m.concepts.isNotEmpty()) {
            Spacer(Modifier.size(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(m.concepts, key = { it.id }) { c -> ChatConcept(c, onEdit) }
            }
        }
        if (showQuickReplies && m.quickReplies.isNotEmpty()) {
            Spacer(Modifier.size(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                m.quickReplies.forEach { SuggestionChip(it, onClick = { onQuickReply(it) }) }
            }
        }
    }
}

@Composable
private fun ChatConcept(c: Concept, onEdit: (Concept) -> Unit) {
    Column(
        Modifier
            .width(170.dp)
            .clip(NodirShapes.Card)
            .background(NodirColors.Surface)
            .border(1.dp, NodirColors.Border, NodirShapes.Card)
            .clickable { onEdit(c) },
    ) {
        Box(Modifier.fillMaxWidth().size(170.dp).jewelryBackdrop()) {
            DesignImage(c.version, Modifier.fillMaxSize(), description = c.title)
        }
        Column(Modifier.padding(10.dp)) {
            Text(c.title, style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(c.summary, style = NodirType.Caption, color = NodirColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            TextAction("Edit this", onClick = { onEdit(c) })
        }
    }
}

@Composable
private fun TypingBubble() {
    Row(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(NodirColors.Surface)
            .border(1.dp, NodirColors.Border, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(3) {
            Shimmer(Modifier.size(8.dp).clip(RoundedCornerShape(50)), color = NodirColors.TextSecondary)
        }
    }
}
