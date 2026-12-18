package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.RescueRushScreen
import com.example.ui.RescueRushViewModel
import com.example.ui.theme.RescueRushTheme

class MainActivity : ComponentActivity() {
  private val viewModel: RescueRushViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    setContent {
      RescueRushTheme {
        RescueRushScreen(viewModel = viewModel)
      }
    }
  }
}
