package com.bhupendra.flashquiz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.bhupendra.flashquiz.ui.FlashcardQuizApp
import com.bhupendra.flashquiz.ui.theme.FlashcardQuizTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FlashcardQuizTheme {
                FlashcardQuizApp()
            }
        }
    }
}
