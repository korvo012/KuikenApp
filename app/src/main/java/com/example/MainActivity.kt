package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppDestination
import com.example.ui.KuikenApp
import com.example.ui.MainViewModel
import com.example.ui.theme.KuikenMektepTheme
import com.example.ui.theme.isKuikenDarkTheme

class MainActivity : ComponentActivity() {
  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
    )
    handleNavigationIntent(intent)
    var appliedSystemBarDark = false
    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val isDark = isKuikenDarkTheme(uiState.themePreference)

      LaunchedEffect(isDark) {
        if (isDark != appliedSystemBarDark) {
          appliedSystemBarDark = isDark
          enableEdgeToEdge(
            statusBarStyle =
              if (isDark) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
              else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle =
              if (isDark) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
              else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
          )
        }
      }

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
    val route = intent?.getStringExtra(EXTRA_START_DESTINATION)
    if (route != null) {
      val target = AppDestination.entries.firstOrNull { it.route == route }
      if (target != null) {
        viewModel.selectDestination(target)
      }
    }
    val openProfileTab = intent?.getIntExtra(EXTRA_OPEN_PROFILE_TAB, -1) ?: -1
    if (openProfileTab >= 0) {
      viewModel.requestOpenProfileTab(openProfileTab)
    }
  }

  companion object {
    const val EXTRA_START_DESTINATION = "extra_start_destination"
    const val EXTRA_OPEN_PROFILE_TAB = "extra_open_profile_tab"
  }
}
