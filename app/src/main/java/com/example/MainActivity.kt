package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppDestination
import com.example.ui.KuikenApp
import com.example.ui.MainViewModel
import com.example.ui.theme.KuikenMektepTheme

class MainActivity : ComponentActivity() {
  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleNavigationIntent(intent)
    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()

      KuikenMektepTheme(themePreference = uiState.themePreference) {
        KuikenApp(uiState = uiState, viewModel = viewModel)
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleNavigationIntent(intent)
  }

  private fun handleNavigationIntent(intent: Intent?) {
    val route = intent?.getStringExtra(EXTRA_START_DESTINATION) ?: return
    val target = AppDestination.entries.firstOrNull { it.route == route } ?: return
    viewModel.selectDestination(target)
  }

  companion object {
    const val EXTRA_START_DESTINATION = "extra_start_destination"
  }
}
