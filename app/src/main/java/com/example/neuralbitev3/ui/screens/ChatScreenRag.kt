package com.example.neuralbitev3.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuralbitev3.nutritionist.ChatIntent
import com.example.neuralbitev3.nutritionist.ChatMessage
import com.example.neuralbitev3.nutritionist.ChatViewModel
import com.example.neuralbitev3.nutritionist.IntakeStep
import com.example.neuralbitev3.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreenRag(
    viewModel: ChatViewModel,
    isDark: Boolean,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val scrollState = rememberLazyListState()

    val bgColor = if (isDark) Color(0xFF0C0F14) else Color(0xFFFAFBFA)

    // Auto-scroll to bottom when new messages arrive
    LaunchedEffect(state.messages.size, state.isGenerating) {
        if (state.messages.isNotEmpty()) {
            scrollState.animateScrollToItem(state.messages.size - 1)
        }
    }

    Scaffold(
        containerColor = bgColor,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = FreshGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "AI Nutritionist",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = if (isDark) Color.White else Color(0xFF1B5E20)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = if (isDark) Color.White else Gray900
                        )
                    }
                },
                actions = {
                    if (state.currentStep == IntakeStep.DONE && !state.isGenerating) {
                        IconButton(onClick = { viewModel.startNewIntake() }) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = "New Plan",
                                tint = FreshGreen
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = bgColor
                )
            )
        },
        bottomBar = {
            if (state.currentStep != IntakeStep.DONE) {
                ChatInput(
                    isDark = isDark,
                    isGenerating = state.isGenerating,
                    onSend = { viewModel.handleIntent(ChatIntent.SendMessage(it)) }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                state = scrollState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(state.messages) { message ->
                    ChatBubble(message, isDark)
                }
                
                if (state.isGenerating) {
                    item {
                        AssistantLoadingBubble(isDark)
                    }
                }
                
                state.error?.let { error ->
                    item {
                        ErrorMessage(error, isDark)
                    }
                }
                
                // Extra space at bottom
                item { Spacer(Modifier.height(8.dp)) }
            }
        }
    }
}

@Composable
fun FormattedText(
    text: String,
    color: Color,
    fontSize: TextUnit = 15.sp
) {
    val annotatedString = buildAnnotatedString {
        val lines = text.split("\n")
        lines.forEachIndexed { index, line ->
            var currentLine = line
            
            // Handle bullet points
            if (currentLine.trim().startsWith("*") || currentLine.trim().startsWith("-")) {
                withStyle(style = SpanStyle(fontWeight = FontWeight.Bold, color = FreshGreen)) {
                    append(" • ")
                }
                currentLine = currentLine.trim().substring(1).trim()
            }

            // Handle bold markdown **text**
            val parts = currentLine.split("**")
            parts.forEachIndexed { partIndex, part ->
                if (partIndex % 2 == 1) {
                    withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(part)
                    }
                } else {
                    append(part)
                }
            }
            
            if (index < lines.size - 1) append("\n")
        }
    }

    Text(
        text = annotatedString,
        color = color,
        fontSize = fontSize,
        lineHeight = (fontSize.value * 1.4f).sp
    )
}

@Composable
fun ChatBubble(message: ChatMessage, isDark: Boolean) {
    val alignment = if (message.isUser) Alignment.End else Alignment.Start
    
    val bubbleColor = if (message.isUser) {
        FreshGreen
    } else {
        if (isDark) Color(0xFF1C1F26) else Color(0xFFF0F4F0)
    }
    
    val textColor = if (message.isUser) {
        Color.White
    } else {
        if (isDark) Color(0xFFE0E0E0) else Color(0xFF2E7D32)
    }
    
    val shape = if (message.isUser) {
        RoundedCornerShape(20.dp, 20.dp, 4.dp, 20.dp)
    } else {
        RoundedCornerShape(20.dp, 20.dp, 20.dp, 4.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        if (!message.isUser) {
            Text(
                "NUTRITIONIST",
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                color = FreshGreen.copy(alpha = 0.7f),
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
                letterSpacing = 1.sp
            )
        }
        
        Box(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(shape)
                .background(bubbleColor)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            FormattedText(
                text = message.text,
                color = textColor
            )
        }
    }
}

@Composable
fun AssistantLoadingBubble(isDark: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp, 20.dp, 20.dp, 4.dp))
            .background(if (isDark) Color(0xFF1C1F26) else Color(0xFFF0F4F0))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = FreshGreen
            )
            Spacer(Modifier.width(12.dp))
            Text(
                "Analyzing...",
                fontSize = 13.sp,
                color = if (isDark) Color.Gray else Color.LightGray,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun ChatInput(
    isDark: Boolean,
    isGenerating: Boolean,
    onSend: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    val containerColor = if (isDark) Color(0xFF161A22) else Color.White

    Surface(
        color = containerColor,
        tonalElevation = 8.dp,
        shadowElevation = 16.dp,
        modifier = Modifier.navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .imePadding(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp, max = 120.dp),
                placeholder = { 
                    Text(
                        "Type your answer...", 
                        color = if (isDark) Color.DarkGray else Color.Gray 
                    ) 
                },
                enabled = !isGenerating,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = FreshGreen,
                    unfocusedBorderColor = if (isDark) Color(0xFF232935) else Color(0xFFE8F5E9),
                    focusedContainerColor = if (isDark) Color(0xFF0C0F14) else Color(0xFFFAFBFA),
                    unfocusedContainerColor = if (isDark) Color(0xFF0C0F14) else Color(0xFFFAFBFA),
                    cursorColor = FreshGreen,
                    focusedTextColor = if (isDark) Color.White else Gray900,
                    unfocusedTextColor = if (isDark) Color.White else Gray900
                ),
                maxLines = 4
            )
            
            Spacer(Modifier.width(12.dp))
            
            IconButton(
                onClick = {
                    if (text.isNotBlank()) {
                        onSend(text)
                        text = ""
                    }
                },
                enabled = !isGenerating && text.isNotBlank(),
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        if (text.isNotBlank()) FreshGreen else (if (isDark) Color(0xFF232935) else Color(0xFFE8F5E9)),
                        CircleShape
                    )
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.Send, 
                    contentDescription = "Send",
                    tint = if (text.isNotBlank()) Color.White else Color.Gray,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun ErrorMessage(message: String, isDark: Boolean) {
    Surface(
        color = if (isDark) Color(0xFF2D1616) else Color(0xFFFFFBFA),
        border = BorderStroke(1.dp, RottenRed.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            color = RottenRed,
            modifier = Modifier.padding(16.dp),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
