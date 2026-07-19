package com.example.neuralbitev3.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.neuralbitev3.data.Prediction
import com.example.neuralbitev3.nutritionist.AppContainer
import com.example.neuralbitev3.nutritionist.ChatViewModel
import com.example.neuralbitev3.utils.ImageClassifier
import com.example.neuralbitev3.utils.loadBitmap
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    classifier: ImageClassifier,
    isDark: Boolean,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    var showChat by remember { mutableStateOf(value = false) }
    var showRag by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var prediction by remember { mutableStateOf<Prediction?>(null) }
    var imageUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val scope = rememberCoroutineScope()

    var selectedFruit by remember { mutableStateOf("Apple") }
    var expanded by remember { mutableStateOf(false) }
    val fruits = listOf("Apple", "Banana", "Grape", "Mango", "Orange")

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            bitmap = loadBitmap(context, it)
            prediction = null
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            imageUri?.let {
                try {
                    bitmap = loadBitmap(context, it)
                    prediction = null
                } catch (e: Exception) {
                    android.util.Log.e("HomeScreen", "Error loading camera bitmap: ${e.message}")
                    android.widget.Toast.makeText(context, "Error loading image", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            android.util.Log.e("HomeScreen", "Camera capture failed")
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            try {
                val uri = createImageUri(context)
                imageUri = uri
                cameraLauncher.launch(uri)
            } catch (e: Exception) {
                android.util.Log.e("HomeScreen", "Error starting camera: ${e.message}")
                android.widget.Toast.makeText(context, "Could not start camera", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    if (showChat) {
        ChatScreen(
            prediction = prediction,
            isDark = isDark,
            onBack = { showChat = false }
        )
    } else if (showRag) {
        val appContainer = remember { AppContainer(context) }
        val ragViewModel: ChatViewModel = viewModel(factory = appContainer.provideChatViewModelFactory())
        
        ChatScreenRag(
            viewModel = ragViewModel,
            isDark = isDark,
            onBack = { showRag = false }
        )
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = if (isDark) Color(0xFF0C0F14) else Color(0xFFFAFBFA)
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top
            ) {
                // Modern Header with Theme Toggle
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Welcome",
                                fontSize = 14.sp,
                                color = if (isDark) Color.Gray else Color(0xFF666666)
                            )
                            Text(
                                text = "Neural Bite",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                color = if (isDark) Color.White else Color(0xFF1B5E20)
                            )
                        }
                        
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier
                                .size(48.dp)
                                .background(
                                    if (isDark) Color(0xFF1C1F26) else Color(0xFFE8F5E9),
                                    CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Toggle Theme",
                                tint = Color(0xFF4CAF50)
                            )
                        }
                    }
                }

                // AI Nutritionist Feature Card
                item {
                    Spacer(Modifier.height(16.dp))
                    Card(
                        onClick = { showRag = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF1C1F26) else Color(0xFFE8F5E9)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(Color(0xFF4CAF50), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Chat, null, tint = Color.White)
                            }
                            Spacer(Modifier.width(16.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "Personal AI Nutritionist",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = if (isDark) Color.White else Color(0xFF1B5E20)
                                )
                                Text(
                                    "Get tailored meal plans & tips",
                                    fontSize = 12.sp,
                                    color = if (isDark) Color.Gray else Color(0xFF2E7D32).copy(alpha = 0.7f)
                                )
                            }
                            Icon(
                                Icons.Rounded.ChevronRight,
                                null,
                                tint = if (isDark) Color.DarkGray else Color(0xFF4CAF50)
                            )
                        }
                    }
                }

                // Section Title
                item {
                    Spacer(Modifier.height(32.dp))
                    Text(
                        text = "Scan Quality",
                        modifier = Modifier.fillMaxWidth(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color.White else Color(0xFF1B5E20)
                    )
                    Spacer(Modifier.height(16.dp))
                }

                // Fruit Selector Dropdown
                item {
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedFruit,
                            onValueChange = {},
                            readOnly = true,
                            leadingIcon = { Icon(Icons.Rounded.Category, null, tint = Color(0xFF4CAF50)) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF4CAF50),
                                unfocusedBorderColor = if (isDark) Color(0xFF232935) else Color(0xFFE0E0E0),
                                focusedLabelColor = Color(0xFF4CAF50),
                                unfocusedContainerColor = if (isDark) Color(0xFF161A22) else Color.White,
                                focusedContainerColor = if (isDark) Color(0xFF161A22) else Color.White,
                            ),
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        )

                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            modifier = Modifier.background(if (isDark) Color(0xFF1C1F26) else Color.White)
                        ) {
                            fruits.forEach { fruit ->
                                DropdownMenuItem(
                                    text = { Text(fruit, color = if (isDark) Color.White else Color.Black) },
                                    onClick = {
                                        selectedFruit = fruit
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Image Viewport
                item {
                    Spacer(Modifier.height(20.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .clip(RoundedCornerShape(32.dp))
                            .background(if (isDark) Color(0xFF161A22) else Color.White)
                            .border(
                                width = 1.dp,
                                color = if (isDark) Color(0xFF232935) else Color(0xFFE8F5E9),
                                shape = RoundedCornerShape(32.dp)
                            )
                            .clickable {
                                if (bitmap == null) permissionLauncher.launch(android.Manifest.permission.CAMERA)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap!!.asImageBitmap(),
                                contentDescription = "Selected Fruit",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            // Remove image button
                            Box(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .align(Alignment.TopEnd)
                                    .size(36.dp)
                                    .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                                    .clickable { 
                                        bitmap = null
                                        prediction = null
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .background(
                                            if (isDark) Color(0xFF1C1F26) else Color(0xFFF1F8F1),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddAPhoto,
                                        contentDescription = null,
                                        modifier = Modifier.size(32.dp),
                                        tint = Color(0xFF4CAF50)
                                    )
                                }
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    text = "Capture or Upload Image",
                                    color = if (isDark) Color.Gray else Color(0xFF666666),
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "to check freshness quality",
                                    color = if (isDark) Color.DarkGray else Color.LightGray,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // Control Tray
                item {
                    Spacer(Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Button(
                            onClick = { permissionLauncher.launch(android.Manifest.permission.CAMERA) },
                            modifier = Modifier.weight(1f).height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDark) Color(0xFF1C1F26) else Color(0xFFE8F5E9),
                                contentColor = Color(0xFF4CAF50)
                            )
                        ) {
                            Icon(Icons.Rounded.CameraAlt, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Camera", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f).height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDark) Color(0xFF1C1F26) else Color(0xFFE8F5E9),
                                contentColor = Color(0xFF4CAF50)
                            )
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Gallery", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Results and Analyze
                item {
                    AnimatedVisibility(
                        visible = (bitmap != null),
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut()
                    ) {
                        Column {
                            Spacer(Modifier.height(24.dp))
                            if (prediction == null) {
                                Button(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp),
                                    onClick = {
                                        bitmap?.let { image ->
                                            scope.launch {
                                                loading = true
                                                prediction = withContext(Dispatchers.Default) {
                                                    classifier.classify(image, selectedFruit)
                                                }
                                                loading = false
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                                    shape = RoundedCornerShape(20.dp),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                                ) {
                                    if (loading) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                                    } else {
                                        Text("ANALYZE QUALITY", fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                                    }
                                }
                            } else {
                                prediction?.let {
                                    ResultCard(
                                        prediction = it.copy(detectedFruit = selectedFruit),
                                        isDark = isDark,
                                        onChatClick = { showChat = true }
                                    )
                                }
                            }
                        }
                    }
                }
                
                item { Spacer(Modifier.height(40.dp)) }
            }
        }
    }
}

private fun createImageUri(context: Context): Uri {
    val directory = context.externalCacheDir ?: context.cacheDir
    val image = File.createTempFile("camera_image", ".jpg", directory)
    return FileProvider.getUriForFile(context, "${context.packageName}.provider", image)
}
