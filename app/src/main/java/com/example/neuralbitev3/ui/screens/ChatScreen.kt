package com.example.neuralbitev3.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuralbitev3.api.ChatService
import com.example.neuralbitev3.data.ChatCompletionRequest
import com.example.neuralbitev3.data.Message
import com.example.neuralbitev3.data.Prediction
import com.example.neuralbitev3.ui.theme.*
import kotlinx.coroutines.launch

data class ChatMessage(val text: String, val isUser: Boolean)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(prediction: Prediction? = null, isDark: Boolean, onBack: () -> Unit) {
    var messageText by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    
    LaunchedEffect(Unit) {
        if (messages.isEmpty()) {
            val intro = if (prediction?.isRecognized == true) {
                "I've analyzed the **${prediction.detectedFruit}**. The condition is **${prediction.label}**. Ask me anything about storage or safety."
            } else {
                "Hello. I'm your **Neural Bite** advisor. How can I help you today?"
            }
            messages.add(ChatMessage(intro, false))
        }
    }

    val scope = rememberCoroutineScope()
    val chatService = remember { ChatService.create() }
    val listState = rememberLazyListState()
    var isTyping by remember { mutableStateOf(false) }

    val sendMessage: (String) -> Unit = { text ->
        if (text.isNotBlank() && !isTyping) {
            messages.add(ChatMessage(text, true))
            messageText = ""
            isTyping = true
            scope.launch {
                try {
                    val apiMsgs = mutableListOf<Message>()
                    prediction?.let {
                        apiMsgs.add(Message("system", "You are a fruit expert from Neural Bite. User scanned a ${it.detectedFruit} (Result: ${it.label}). Help them based on this."))
                    }
                    apiMsgs.addAll(messages.map { Message(if(it.isUser) "user" else "assistant", it.text) })
                    val resp = chatService.getChatCompletion(
                        "Bearer ${ChatService.API_KEY}", 
                        ChatCompletionRequest("deepseek-ai/DeepSeek-V4-Flash:novita", apiMsgs)
                    )
                    messages.add(ChatMessage(resp.choices.firstOrNull()?.message?.content ?: "Neural link interrupted. Please try again.", false))
                } catch (e: Exception) {
                    messages.add(ChatMessage("Network sync failed: ${e.localizedMessage}", false))
                } finally { isTyping = false }
            }
        }
    }

    val isKeyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    LaunchedEffect(isKeyboardOpen) {
        if (isKeyboardOpen && messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text("AI ADVISOR", color = if (isDark) DarkPrimary else LightPrimary, fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 2.sp)
                        Text("Neural Bite Engine", fontSize = 10.sp, color = Gray400)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = if (isDark) Color.White else Gray900)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDark) Color(0xFF0B0E11) else Color.White
                )
            )
        },
        containerColor = if (isDark) Color(0xFF0B0E11) else Color(0xFFF8F9FA)
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            val suggestions = remember(prediction) {
                if (prediction?.isRecognized == true) {
                    listOf("Is this safe to eat?", "Best way to store this?", "Why is it in this state?")
                } else {
                    listOf("What can you detect?", "How to get better scans?", "Freshness tips")
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).padding(horizontal = 20.dp),
                contentPadding = PaddingValues(vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(messages) { message -> ChatBubble(message, isDark) }
                
                if (messages.size == 1 && !isTyping) {
                    item {
                        Column(modifier = Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("QUICK SYNC", fontSize = 9.sp, fontWeight = FontWeight.Black, color = if (isDark) DarkPrimary else LightAccent, letterSpacing = 1.sp)
                            suggestions.forEach { suggestion ->
                                SuggestionChip(text = suggestion, isDark = isDark, onClick = { sendMessage(suggestion) }, enabled = !isTyping)
                            }
                        }
                    }
                }

                if (isTyping) {
                    item { 
                        Box(Modifier.padding(vertical = 12.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = if(isDark) DarkPrimary else LightPrimary, strokeWidth = 2.dp)
                        }
                    }
                }
            }

            // --- Floating Input Bar ---
            Surface(
                modifier = Modifier
                    .padding(20.dp)
                    .shadow(24.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp)),
                color = if (isDark) Color(0xFF1A1F24) else Color.White
            ) {
                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Type a message...", color = Color.Gray, fontSize = 14.sp) },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = if (isDark) Color.White else Gray900,
                            unfocusedTextColor = if (isDark) Color.White else Gray900
                        ),
                        enabled = !isTyping,
                        maxLines = 4
                    )
                    
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    if(isDark) listOf(DarkPrimary, Color(0xFF00BFA5)) 
                                    else listOf(LightPrimary, Color(0xFF434343))
                                )
                            )
                            .clickable(enabled = !isTyping && messageText.isNotBlank()) { sendMessage(messageText) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, null, tint = if(isDark) Color.Black else Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun SuggestionChip(text: String, isDark: Boolean, onClick: () -> Unit, enabled: Boolean) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) Color(0xFF1A1F24) else Color.White,
        border = BorderStroke(1.dp, if(isDark) Color.White.copy(alpha = 0.05f) else Color(0xFFE2E8F0))
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(if (isDark) DarkPrimary else LightAccent))
            Spacer(Modifier.width(12.dp))
            Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (isDark) Color.White else Gray900)
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage, isDark: Boolean) {
    val isUser = message.isUser
    val align = if (isUser) Alignment.End else Alignment.Start
    
    Column(Modifier.fillMaxWidth(), horizontalAlignment = align) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 20.dp, 
                topEnd = 20.dp, 
                bottomStart = if(isUser) 20.dp else 4.dp, 
                bottomEnd = if(isUser) 4.dp else 20.dp
            ),
            color = if (isUser) {
                if(isDark) DarkPrimary else LightPrimary
            } else {
                if (isDark) Color(0xFF1E2328) else Color(0xFFF1F5F9)
            },
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Text(
                if(isUser) AnnotatedString(message.text) else parseMarkdown(message.text, isDark), 
                color = if(isUser) (if(isDark) Color.Black else Color.White) else (if(isDark) Color.White else Gray900), 
                fontSize = 15.sp, 
                lineHeight = 22.sp,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

fun parseMarkdown(text: String, isDark: Boolean): AnnotatedString {
    return buildAnnotatedString {
        var pos = 0
        val reg = Regex("(\\*\\*|\\*|# |• |`|__)").findAll(text)
        var bold = false; var italic = false
        reg.forEach { m ->
            append(text.substring(pos, m.range.first))
            when (m.value) {
                "**", "__" -> { 
                    bold = !bold
                    if(bold) pushStyle(SpanStyle(fontWeight = FontWeight.Black, color = if (isDark) DarkPrimary else LightPrimary)) else pop() 
                }
                "*" -> { 
                    italic = !italic
                    if(italic) pushStyle(SpanStyle(fontStyle = FontStyle.Italic)) else pop() 
                }
                "# " -> pushStyle(SpanStyle(fontWeight = FontWeight.Black, fontSize = 18.sp, color = if (isDark) DarkPrimary else LightPrimary))
                "• " -> append("  • ")
                "`" -> pushStyle(SpanStyle(background = if (isDark) Color.White.copy(alpha = 0.1f) else Color(0xFFE2E8F0), fontWeight = FontWeight.Bold))
            }
            pos = m.range.last + 1
        }
        append(text.substring(pos))
    }
}
