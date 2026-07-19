package com.example.neuralbitev3

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import com.example.neuralbitev3.ui.screens.HomeScreen
import com.example.neuralbitev3.ui.theme.NeuralBiteV3Theme
import com.example.neuralbitev3.utils.ImageClassifier

class MainActivity : ComponentActivity() {
    private lateinit var classifier: ImageClassifier

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        classifier = ImageClassifier(this)
        
        enableEdgeToEdge()
        setContent {
            var isDark by remember { mutableStateOf(false) }
            
            NeuralBiteV3Theme(darkTheme = isDark) {
                HomeScreen(
                    classifier = classifier,
                    isDark = isDark,
                    onToggleTheme = { isDark = !isDark }
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        classifier.close()
    }
}
