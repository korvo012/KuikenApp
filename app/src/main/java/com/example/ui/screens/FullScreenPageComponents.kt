package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ClubsModuleType
import com.example.model.MapPin
import com.example.model.OlympiadPdfResource
import com.example.model.SchoolNewsItem

sealed interface FullScreenPage {
  data class Profile(val initialTab: Int = 0) : FullScreenPage

  data object UsersDatabase : FullScreenPage

  data class TeacherProfile(val teacherId: Int) : FullScreenPage

  data class EditTeacher(val teacherId: Int?) : FullScreenPage

  data class SchoolSearch(val initialQuery: String = "") : FullScreenPage

  data class LibraryBookSearch(val initialQuery: String = "") : FullScreenPage

  data class BookReader(val book: com.example.model.GoogleBookItem) : FullScreenPage

  data class ClubsModule(val moduleType: ClubsModuleType) : FullScreenPage

  data class PdfViewer(val resource: OlympiadPdfResource) : FullScreenPage

  data class LocalPdfViewer(
    val filePath: String,
    val title: String,
    val subtitle: String = "",
  ) : FullScreenPage

  data class NewsDetail(val item: SchoolNewsItem) : FullScreenPage

  data class PhotoViewer(
    val photos: List<String>,
    val initialIndex: Int,
    val title: String,
  ) : FullScreenPage

  data class MapViewer(
    val schoolTitle: String,
    val schoolAddress: String,
    val geoUri: String,
    val pins: List<MapPin>,
    val focusLat: Double,
    val focusLng: Double,
  ) : FullScreenPage

  data object FacebookConfig : FullScreenPage

  data class PasswordRecovery(val initialIdentifier: String = "") : FullScreenPage
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenPageScaffold(
  title: String,
  subtitle: String? = null,
  backContentDescription: String,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  screenTestTag: String? = null,
  backButtonTestTag: String = "fullscreen_back_btn",
  constrainMaxWidth: Boolean = true,
  actions: @Composable RowScope.() -> Unit = {},
  content: @Composable () -> Unit,
) {
  BackHandler(onBack = onBack)

  Scaffold(
    modifier =
      modifier
        .fillMaxSize()
        .let { m -> if (screenTestTag != null) m.testTag(screenTestTag) else m },
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      Column {
        TopAppBar(
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
              titleContentColor = MaterialTheme.colorScheme.onSurface,
            ),
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.minimumInteractiveComponentSize().testTag(backButtonTestTag),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = backContentDescription,
              )
            }
          },
          title = {
            Column(modifier = Modifier.fillMaxWidth()) {
              Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (!subtitle.isNullOrBlank()) {
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          },
          actions = actions,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Box(
        modifier =
          if (constrainMaxWidth) Modifier.widthIn(max = 840.dp).fillMaxSize()
          else Modifier.fillMaxSize(),
      ) {
        content()
      }
    }
  }
}
