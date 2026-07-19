package com.example.neuralbitev3.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.neuralbitev3.data.Prediction
import com.example.neuralbitev3.ui.theme.*

@Composable
fun ResultCard(
    prediction: Prediction,
    isDark: Boolean,
    onChatClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (prediction.qualityError != null) {
        QualityErrorCard(prediction.qualityError, isDark, modifier)
        return
    }

    if (!prediction.isRecognized) {
        InvalidObjectCard(onChatClick, isDark, modifier)
        return
    }

    val (title, accentColor, bgColor) = when (prediction.label) {
        "fresh" -> Triple("Optimal Freshness", FreshGreen, if (isDark) FreshGreen.copy(alpha = 0.15f) else Color(0xFFE8F5E9))
        "rotten" -> Triple("Quality Warning", RottenRed, if (isDark) RottenRed.copy(alpha = 0.15f) else Color(0xFFFFEBEE))
        "formalin-mixed" -> Triple("Chemical Alert", FormalinAmber, if (isDark) FormalinAmber.copy(alpha = 0.15f) else Color(0xFFFFF3E0))
        else -> Triple("Caution Advised", AmbiguousOrange, if (isDark) AmbiguousOrange.copy(alpha = 0.15f) else Color(0xFFFFF3E0))
    }

    val displayMessage = prediction.explanation ?: "Detailed analysis complete."

    var animationTriggered by remember { mutableStateOf(false) }
    val animatedProgress by animateFloatAsState(
        targetValue = if (animationTriggered) (prediction.confidence / 100f) else 0f,
        animationSpec = tween(durationMillis = 1200)
    )

    LaunchedEffect(prediction) { animationTriggered = true }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = if (isDark) Color(0xFF15191C) else Color.White,
        border = BorderStroke(1.dp, if(isDark) Color.White.copy(alpha = 0.05f) else Gray100),
        shadowElevation = if (isDark) 0.dp else 16.dp
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            // Header Row
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(60.dp)) {
                    Canvas(Modifier.size(56.dp)) {
                        drawCircle(color = if (isDark) Color(0xFF23282C) else Gray50, style = Stroke(width = 6.dp.toPx()))
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = 6.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        )
                    }
                    Text("${prediction.confidence.toInt()}%", fontSize = 13.sp, fontWeight = FontWeight.Black, color = if(isDark) Color.White else Gray900)
                }
                
                Spacer(Modifier.width(16.dp))
                
                Column(Modifier.weight(1f)) {
                    prediction.detectedFruit?.let {
                        Text(it.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accentColor, letterSpacing = 1.sp)
                    }
                    Text(title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = if(isDark) Color.White else Gray900)
                }

                IconButton(
                    onClick = onChatClick,
                    modifier = Modifier.background(bgColor, CircleShape).size(44.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Chat, null, tint = accentColor, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(20.dp))
            
            Text(displayMessage, fontSize = 14.sp, color = if(isDark) Color(0xFFB0B8C1) else Color(0xFF475467), lineHeight = 20.sp)

            // Probability Bars
            if (prediction.allProbabilities.isNotEmpty()) {
                Spacer(Modifier.height(28.dp))
                Text("SCAN DIAGNOSTICS", fontSize = 10.sp, fontWeight = FontWeight.Black, color = if(isDark) Color.Gray else Color.LightGray, letterSpacing = 1.sp)
                Spacer(Modifier.height(12.dp))
                prediction.allProbabilities.forEach { (label, prob) ->
                    val isMain = label.equals(prediction.label, ignoreCase = true)
                    Column(Modifier.padding(bottom = 12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(label.replace("_", " ").uppercase(), fontSize = 11.sp, fontWeight = if(isMain) FontWeight.Bold else FontWeight.Medium, color = if(isMain) (if(isDark) Color.White else Gray900) else Color.Gray)
                            Text("${prob.toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if(isMain) accentColor else Color.Gray)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { prob / 100f },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = if(isMain) accentColor else (if(isDark) Color(0xFF23282C) else Gray100),
                            trackColor = Color.Transparent
                        )
                    }
                }
            }

            // Evidence Log
            if (prediction.evidencePoints.isNotEmpty()) {
                Spacer(Modifier.height(20.dp))
                Surface(
                    color = if(isDark) Color(0xFF1A1F23) else Gray50,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("EVIDENCE LOG", fontSize = 9.sp, fontWeight = FontWeight.Black, color = accentColor.copy(alpha = 0.7f), letterSpacing = 1.sp)
                        Spacer(Modifier.height(10.dp))
                        prediction.evidencePoints.forEach { point ->
                            Row(Modifier.padding(bottom = 6.dp), verticalAlignment = Alignment.Top) {
                                Box(Modifier.padding(top = 6.dp).size(4.dp).background(accentColor, CircleShape))
                                Spacer(Modifier.width(10.dp))
                                Text(point, fontSize = 12.sp, color = if(isDark) Color(0xFFB0B8C1) else Color(0xFF475467), lineHeight = 18.sp)
                            }
                        }
                    }
                }
            }

            // Attention Map
            prediction.heatmap?.let { map ->
                Spacer(Modifier.height(24.dp))
                Text("ATTENTION HEATMAP", fontSize = 9.sp, fontWeight = FontWeight.Black, color = if(isDark) Color.Gray else Color.LightGray, letterSpacing = 1.sp)
                Spacer(Modifier.height(12.dp))
                VisualScanItem("AI Attention Map", map)
            }
        }
    }
}

@Composable
fun VisualScanItem(label: String, bitmap: Bitmap, modifier: Modifier = Modifier) {
    Column(modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black)
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = label,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun QualityErrorCard(error: String, isDark: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = if(isDark) Color(0xFF1C1414) else Color(0xFFFFFBFA),
        border = BorderStroke(1.dp, RottenRed.copy(alpha = 0.2f))
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(Icons.Rounded.WarningAmber, null, tint = RottenRed, modifier = Modifier.size(32.dp))
            Column {
                Text("SCAN INTERRUPTED", color = RottenRed, fontWeight = FontWeight.Black, fontSize = 10.sp)
                Text(error, color = if(isDark) Color.White else Gray900, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        }
    }
}

@Composable
fun InvalidObjectCard(onChatClick: () -> Unit, isDark: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = if(isDark) Color(0xFF1C1914) else Color(0xFFFFFBF0),
        border = BorderStroke(1.dp, AmbiguousOrange.copy(alpha = 0.2f))
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(Icons.Rounded.SearchOff, null, tint = AmbiguousOrange, modifier = Modifier.size(32.dp))
            Column(Modifier.weight(1f)) {
                Text("SCAN UNCERTAIN", color = AmbiguousOrange, fontWeight = FontWeight.Black, fontSize = 10.sp)
                Text("No Target Detected", color = if(isDark) Color.White else Gray900, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            IconButton(onClick = onChatClick, modifier = Modifier.background(if(isDark) Color(0xFF23211D) else Gray100, CircleShape)) {
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, null, tint = if(isDark) AmbiguousOrange else Color.Gray)
            }
        }
    }
}
