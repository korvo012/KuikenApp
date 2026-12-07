package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.SchoolRepository
import com.example.model.BellStatus
import com.example.model.KuikenGeoDefaults
import com.example.model.LiveBellSummary
import com.example.model.LocalizedText
import com.example.model.SchoolLifeCategory
import com.example.model.SchoolNewsItem
import com.example.model.SchoolShift
import com.example.ui.AppStrings
import com.example.ui.IntentHelpers
import com.example.ui.MainUiState
import com.example.ui.theme.LocalResponsiveUiSpec
import com.google.firebase.auth.FirebaseUser
import java.util.Calendar
import kotlinx.coroutines.flow.StateFlow

@Composable
fun HomeScreen(
  uiState: MainUiState,
  liveBellFlow: StateFlow<LiveBellSummary>,
  strings: AppStrings,
  currentUser: FirebaseUser?,
  onSaveLocalRegistration:
    (String, String, String, String, String, String, String, Double, Double) -> Unit,
  onLoginLocal: (String, String) -> Unit,
  onClearLocalErrors: () -> Unit,
  onLogoutLocal: () -> Unit,
  onAuthChanged: () -> Unit,
  onOpenPortal: (String) -> Unit,
  onOpenNewsFeed: () -> Unit,
  onOpenSchedule: () -> Unit,
  onOpenSchoolLife: (SchoolLifeCategory) -> Unit,
  onOpenContacts: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lang = uiState.language
  var showQuickFullMap by remember { mutableStateOf(false) }

  val spec = LocalResponsiveUiSpec.current

  BoxWithConstraints(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = spec.horizontalPadding, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(spec.itemSpacing),
    ) {
      if (uiState.isAdmin) {
        item(key = "admin_banner", contentType = "admin_banner") {
          AdminModeBanner(
            strings = strings,
            onSignOut = onLogoutLocal,
          )
        }
      }

      item(key = "hero_card", contentType = "hero_card") {
        SchoolHeroCard(
          fullName = uiState.schoolFacts.fullName.get(lang),
          districtBadge = strings.schoolSubtitle,
          subtitle = uiState.schoolFacts.address.get(lang),
          openPortalLabel = strings.openPortal,
          onOpenPortal = { onOpenPortal(uiState.schoolFacts.websiteUrl) },
        )
      }

      item(key = "live_bell_card", contentType = "live_bell") {
        LiveBellCard(
          liveBellFlow = liveBellFlow,
          strings = strings,
          onOpenSchedule = onOpenSchedule,
        )
      }

      item(key = "quick_sections", contentType = "quick_sections") {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = strings.quickSectionsTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          QuickSectionGrid(
            strings = strings,
            onSelectCategory = onOpenSchoolLife,
            onOpenNewsFeed = onOpenNewsFeed,
          )
        }
      }

      item(key = "quick_contact_banner", contentType = "quick_contact") {
        QuickContactBanner(
          strings = strings,
          phoneDisplay = uiState.schoolFacts.phoneDisplay,
          onCall = {
            IntentHelpers.dialPhone(context, uiState.schoolFacts.phoneDial, strings.noAppError)
          },
          onEmail = {
            IntentHelpers.sendEmail(
              context,
              uiState.schoolFacts.email,
              uiState.schoolFacts.shortName.get(lang),
              strings.noAppError,
            )
          },
          onMap = { showQuickFullMap = true },
          onOpenContacts = onOpenContacts,
        )
      }

      item(key = "map_and_registration", contentType = "map_and_reg") {
        KuikenMapAndRegistrationSection(
          language = lang,
          strings = strings,
          schoolTitle = uiState.schoolFacts.shortName.get(lang),
          schoolAddress = uiState.schoolFacts.address.get(lang),
          geoUri = uiState.schoolFacts.geoUri,
          currentUser = currentUser,
          localRegistration = uiState.localRegistration,
          localLoginError = uiState.localLoginError,
          localRegError = uiState.localRegError,
          isAdmin = uiState.isAdmin,
          adminRegisteredUsers = uiState.adminRegisteredUsers,
          onSaveLocalRegistration = onSaveLocalRegistration,
          onLoginLocal = onLoginLocal,
          onClearLocalErrors = onClearLocalErrors,
          onLogoutLocal = onLogoutLocal,
          onAuthChanged = onAuthChanged,
        )
      }

      item(key = "home_bottom_spacer", contentType = "spacer") {
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }

  if (showQuickFullMap) {
    FullScreenMapDialog(
      schoolTitle = uiState.schoolFacts.shortName.get(lang),
      schoolAddress = uiState.schoolFacts.address.get(lang),
      pins = emptyList(),
      focusLat = KuikenGeoDefaults.SCHOOL_LAT,
      focusLng = KuikenGeoDefaults.SCHOOL_LNG,
      strings = strings,
      onOpenExternalMap = {
        IntentHelpers.openGeoMap(context, uiState.schoolFacts.geoUri, strings.noAppError)
      },
      onDismiss = { showQuickFullMap = false },
    )
  }
}

@Composable
private fun AdminModeBanner(
  strings: AppStrings,
  onSignOut: () -> Unit,
) {
  ElevatedCard(
    modifier = Modifier.fillMaxWidth().testTag("admin_mode_banner"),
    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    shape = MaterialTheme.shapes.large,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier.weight(1f).padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.AdminPanelSettings,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onTertiaryContainer,
          modifier = Modifier.size(26.dp),
        )
        Column {
          Text(
            text = strings.adminModeActiveTitle,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
          )
          Text(
            text = strings.adminModeSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
          )
        }
      }
      OutlinedButton(
        onClick = onSignOut,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("admin_banner_logout_btn"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Logout,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = strings.signOutBtn)
      }
    }
  }
}

@Composable
private fun SchoolHeroCard(
  fullName: String,
  districtBadge: String,
  subtitle: String,
  openPortalLabel: String,
  onOpenPortal: () -> Unit,
) {
  val spec = LocalResponsiveUiSpec.current
  Card(
    modifier = Modifier.fillMaxWidth().testTag("home_hero_card"),
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth().heightIn(min = if (spec.isNarrowPhone) 190.dp else 210.dp)
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_school_hero),
        contentDescription = fullName,
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
      )
      Box(
        modifier =
          Modifier.matchParentSize()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color.Black.copy(alpha = 0.16f),
                    Color.Black.copy(alpha = 0.80f),
                  )
              )
            )
      )
      Column(
        modifier = Modifier.fillMaxWidth().padding(spec.cardPadding),
        verticalArrangement = Arrangement.spacedBy(if (spec.isCompactWidth) 26.dp else 36.dp),
      ) {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
          shape = RoundedCornerShape(50),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.LocationOn,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = districtBadge,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = fullName,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
          BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val stackFooter = maxWidth < 300.dp
            if (stackFooter) {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.9f),
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Button(
                  onClick = onOpenPortal,
                  modifier =
                    Modifier.fillMaxWidth()
                      .minimumInteractiveComponentSize()
                      .testTag("hero_open_portal_btn"),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                  Text(
                    text = openPortalLabel,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            } else {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.88f),
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f).padding(end = 10.dp),
                )
                Button(
                  onClick = onOpenPortal,
                  modifier =
                    Modifier.minimumInteractiveComponentSize().testTag("hero_open_portal_btn"),
                  contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                  Text(
                    text = openPortalLabel,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun LiveBellCard(
  liveBellFlow: StateFlow<LiveBellSummary>,
  strings: AppStrings,
  onOpenSchedule: () -> Unit,
) {
  val bell by liveBellFlow.collectAsStateWithLifecycle()
  val spec = LocalResponsiveUiSpec.current
  val dayName =
    when (bell.dayOfWeek) {
      Calendar.MONDAY -> strings.weekdayFullNames.getOrElse(0) { "" }
      Calendar.TUESDAY -> strings.weekdayFullNames.getOrElse(1) { "" }
      Calendar.WEDNESDAY -> strings.weekdayFullNames.getOrElse(2) { "" }
      Calendar.THURSDAY -> strings.weekdayFullNames.getOrElse(3) { "" }
      Calendar.FRIDAY -> strings.weekdayFullNames.getOrElse(4) { "" }
      Calendar.SATURDAY -> strings.weekdayFullNames.getOrElse(5) { "" }
      Calendar.SUNDAY -> strings.weekdayFullNames.getOrElse(6) { "" }
      else -> ""
    }
  val shiftTitle =
    if (bell.activeShift == SchoolShift.FIRST) strings.shiftFirst else strings.shiftSecond
  val headerStatusLine =
    if (bell.status == BellStatus.WEEKEND) {
      "$dayName • ${bell.currentTimeFormatted}"
    } else {
      "$shiftTitle • ${bell.currentTimeFormatted}"
    }
  val timeSourceLabel =
    if (bell.isOnlineTime) strings.onlineTimeBadge else strings.phoneTimeBadge

  val headline =
    when (bell.status) {
      BellStatus.WEEKEND -> "$dayName — ${strings.weekendLabel}"
      BellStatus.ACTIVE_LESSON ->
        "${strings.currentPrefix}: ${bell.currentPeriod?.lessonNumber ?: 1}-${strings.lessonLabel}"
      BellStatus.BREAK ->
        "${strings.breakLabel} • ${strings.nextLessonPrefix}: ${bell.nextPeriod?.lessonNumber ?: ""}"
      BellStatus.BEFORE_SCHOOL ->
        "${strings.beforeSchoolLabel} • ${bell.nextPeriod?.lessonNumber ?: 1}-${strings.lessonLabel.substringBefore(" ")}"
      BellStatus.AFTER_SCHOOL -> strings.afterSchoolLabel
    }

  val containerColor =
    when (bell.status) {
      BellStatus.ACTIVE_LESSON -> MaterialTheme.colorScheme.primaryContainer
      BellStatus.BREAK -> MaterialTheme.colorScheme.tertiaryContainer
      BellStatus.WEEKEND,
      BellStatus.BEFORE_SCHOOL,
      BellStatus.AFTER_SCHOOL -> MaterialTheme.colorScheme.secondaryContainer
    }
  val contentColor =
    when (bell.status) {
      BellStatus.ACTIVE_LESSON -> MaterialTheme.colorScheme.onPrimaryContainer
      BellStatus.BREAK -> MaterialTheme.colorScheme.onTertiaryContainer
      BellStatus.WEEKEND,
      BellStatus.BEFORE_SCHOOL,
      BellStatus.AFTER_SCHOOL -> MaterialTheme.colorScheme.onSecondaryContainer
    }

  ElevatedCard(
    modifier = Modifier.fillMaxWidth().testTag("home_live_bell_card"),
    colors = CardDefaults.elevatedCardColors(containerColor = containerColor),
    shape = MaterialTheme.shapes.large,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(spec.cardPadding),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f).padding(end = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector =
              if (bell.status == BellStatus.WEEKEND) Icons.Filled.Weekend
              else Icons.Filled.NotificationsActive,
            contentDescription = strings.liveBellTitle,
            tint = contentColor,
            modifier = Modifier.size(20.dp),
          )
          Column {
            Text(
              text = headerStatusLine,
              style = MaterialTheme.typography.labelLarge,
              color = contentColor,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = timeSourceLabel,
              style = MaterialTheme.typography.labelSmall,
              color = contentColor.copy(alpha = 0.78f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        FilledTonalButton(
          onClick = onOpenSchedule,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("home_schedule_btn"),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Schedule,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.fullScheduleBtn,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      AnimatedContent(
        targetState = headline,
        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(150)) },
        label = "bell_status",
      ) { title ->
        val detailLine =
          when (bell.status) {
            BellStatus.WEEKEND -> strings.weekendSubtitle
            BellStatus.ACTIVE_LESSON ->
              bell.currentPeriod?.formattedRange().orEmpty()
            BellStatus.BREAK,
            BellStatus.BEFORE_SCHOOL ->
              bell.nextPeriod?.let {
                "${strings.nextLessonPrefix}: ${it.lessonNumber} (${it.formattedRange()})"
              } ?: ""
            BellStatus.AFTER_SCHOOL -> strings.bellDurationNote
          }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val stackRemainingBadge = maxWidth < 310.dp && bell.minutesRemaining > 0
          if (stackRemainingBadge) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              if (detailLine.isNotEmpty()) {
                Text(
                  text = detailLine,
                  style = MaterialTheme.typography.bodyMedium,
                  color = contentColor.copy(alpha = 0.85f),
                )
              }
              Surface(
                color = contentColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
              ) {
                Text(
                  text = strings.minutesLeft(bell.minutesRemaining),
                  style = MaterialTheme.typography.labelLarge,
                  color = contentColor,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Bottom,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                  text = title,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = contentColor,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                if (detailLine.isNotEmpty()) {
                  Text(
                    text = detailLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.85f),
                  )
                }
              }
              if (bell.status == BellStatus.WEEKEND) {
                Surface(
                  color = contentColor.copy(alpha = 0.14f),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Text(
                    text = strings.weekendShortBadge,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  )
                }
              } else if (bell.minutesRemaining > 0) {
                Surface(
                  color = contentColor.copy(alpha = 0.14f),
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Text(
                    text = strings.minutesLeft(bell.minutesRemaining),
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  )
                }
              }
            }
          }
        }
      }

      if (bell.status == BellStatus.ACTIVE_LESSON || bell.status == BellStatus.BREAK) {
        LinearProgressIndicator(
          progress = { bell.progressFraction.coerceIn(0f, 1f) },
          modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
          color = contentColor,
          trackColor = contentColor.copy(alpha = 0.2f),
        )
      }
    }
  }
}

@Composable
private fun QuickSectionGrid(
  strings: AppStrings,
  onSelectCategory: (SchoolLifeCategory) -> Unit,
  onOpenNewsFeed: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      QuickTile(
        title = strings.clubsShort,
        icon = Icons.Filled.Palette,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        testTag = "quick_clubs_tile",
        modifier = Modifier.weight(1f),
        onClick = { onSelectCategory(SchoolLifeCategory.CLUBS) },
      )
      QuickTile(
        title = strings.canteenShort,
        icon = Icons.Filled.Restaurant,
        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        testTag = "quick_canteen_tile",
        modifier = Modifier.weight(1f),
        onClick = { onSelectCategory(SchoolLifeCategory.CANTEEN) },
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      QuickTile(
        title = strings.libraryShort,
        icon = Icons.AutoMirrored.Filled.MenuBook,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        testTag = "quick_library_tile",
        modifier = Modifier.weight(1f),
        onClick = { onSelectCategory(SchoolLifeCategory.LIBRARY) },
      )
      QuickTile(
        title = strings.schoolNewsShort,
        icon = Icons.Filled.Newspaper,
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        testTag = "quick_news_tile",
        modifier = Modifier.weight(1f),
        onClick = onOpenNewsFeed,
      )
    }
  }
}

@Composable
private fun QuickTile(
  title: String,
  icon: ImageVector,
  containerColor: Color,
  contentColor: Color,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .testTag(testTag),
    color = containerColor,
    shape = MaterialTheme.shapes.medium,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(38.dp)
            .clip(CircleShape)
            .background(contentColor.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = contentColor,
          modifier = Modifier.size(20.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = contentColor,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
    }
  }
}


@Composable
internal fun EditNewsItemDialog(
  initial: SchoolNewsItem,
  strings: AppStrings,
  onDismiss: () -> Unit,
  onSave: (SchoolNewsItem, Boolean) -> Unit,
) {
  var titleKk by remember(initial) { mutableStateOf(initial.title.kk) }
  var titleRu by remember(initial) { mutableStateOf(initial.title.ru) }
  var category by remember(initial) { mutableStateOf(initial.category.kk) }
  var dateLabel by remember(initial) { mutableStateOf(initial.dateLabel) }
  var summary by remember(initial) { mutableStateOf(initial.summary.kk) }
  var articleUrl by remember(initial) { mutableStateOf(initial.articleUrl) }
  var imageUrl by remember(initial) { mutableStateOf(initial.imageUrl.orEmpty()) }
  var videoUrl by remember(initial) { mutableStateOf(initial.videoUrl.orEmpty()) }
  var publishToFacebook by remember(initial) { mutableStateOf(true) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Text(
        text = strings.adminEditNewsTitle,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = titleKk,
          onValueChange = { titleKk = it },
          label = { Text(strings.adminNewsTitleKkLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_news_title_kk"),
        )
        OutlinedTextField(
          value = titleRu,
          onValueChange = { titleRu = it },
          label = { Text(strings.adminNewsTitleRuLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = category,
          onValueChange = { category = it },
          label = { Text(strings.adminNewsCategoryLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = dateLabel,
          onValueChange = { dateLabel = it },
          label = { Text(strings.adminNewsDateLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = summary,
          onValueChange = { summary = it },
          label = { Text(strings.adminNewsSummaryLabel) },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth().testTag("dialog_news_summary"),
        )
        OutlinedTextField(
          value = imageUrl,
          onValueChange = { imageUrl = it },
          label = { Text(strings.adminNewsImageUrlLabel) },
          placeholder = { Text("https://...") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_news_image_url"),
        )
        OutlinedTextField(
          value = videoUrl,
          onValueChange = { videoUrl = it },
          label = { Text(strings.adminNewsVideoUrlLabel) },
          placeholder = { Text("https://youtu.be/...") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_news_video_url"),
        )
        OutlinedTextField(
          value = articleUrl,
          onValueChange = { articleUrl = it },
          label = { Text(strings.adminNewsUrlLabel) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Surface(
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Share,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = strings.publishToFacebookToggle,
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Medium,
                )
              }
              Text(
                text = strings.publishToFacebookHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = publishToFacebook,
              onCheckedChange = { publishToFacebook = it },
              modifier = Modifier.testTag("dialog_publish_facebook_switch"),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val cleanKk = titleKk.trim().ifBlank { titleRu.trim() }
          val cleanRu = titleRu.trim().ifBlank { cleanKk }
          val cleanVideo = videoUrl.trim().takeIf { it.isNotBlank() }
          val cleanImage =
            imageUrl.trim().takeIf { it.isNotBlank() }
              ?: SchoolRepository.youtubeThumbnailUrl(cleanVideo)
          val cleanDate =
            dateLabel.trim().ifBlank {
              SchoolRepository.formatNewsTimestamp(System.currentTimeMillis())
            }
          val computedTs =
            if (initial.publishedAtMillis > 0L && cleanDate == initial.dateLabel.trim()) {
              initial.publishedAtMillis
            } else {
              SchoolRepository.parseDateLabelToMillis(cleanDate).takeIf { it > 0L }
                ?: System.currentTimeMillis()
            }
          val updatedMedia =
            if (cleanImage != null) (listOf(cleanImage) + initial.mediaUrls).distinct()
            else initial.mediaUrls
          if (cleanKk.isNotBlank()) {
            onSave(
              initial.copy(
                title = LocalizedText(kk = cleanKk, ru = cleanRu),
                dateLabel = cleanDate,
                category =
                  LocalizedText(
                    kk = category.trim().ifBlank { "Facebook" },
                    ru = category.trim().ifBlank { "Facebook" },
                  ),
                summary =
                  LocalizedText(
                    kk = summary.trim().ifBlank { cleanKk },
                    ru = summary.trim().ifBlank { cleanRu },
                  ),
                imageUrl = cleanImage,
                videoUrl = cleanVideo,
                articleUrl = articleUrl.trim().ifBlank { SchoolRepository.defaultFacebookUrl() },
                publishedAtMillis = computedTs,
                mediaUrls = updatedMedia,
              ),
              publishToFacebook,
            )
          }
        },
        enabled = titleKk.isNotBlank() || titleRu.isNotBlank(),
        modifier = Modifier.testTag("dialog_news_save"),
      ) {
        Text(strings.saveAction)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancelAction)
      }
    },
  )
}

@Composable
internal fun AdminLoginDialog(
  strings: AppStrings,
  isAdmin: Boolean,
  loginError: Boolean,
  onClearError: () -> Unit,
  onLogin: (String, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var loginInput by rememberSaveable { mutableStateOf("admin") }
  var passwordInput by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }

  LaunchedEffect(isAdmin) {
    if (isAdmin) onDismiss()
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.AdminPanelSettings,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = strings.adminLoginDialogTitle,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.SemiBold,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = strings.adminLoginHint,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = loginInput,
          onValueChange = {
            loginInput = it
            onClearError()
          },
          label = { Text(strings.loginLabel) },
          leadingIcon = { Icon(Icons.Filled.AccountCircle, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("admin_dialog_login_input"),
        )
        OutlinedTextField(
          value = passwordInput,
          onValueChange = {
            passwordInput = it
            onClearError()
          },
          label = { Text(strings.passwordLabel) },
          leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
          trailingIcon = {
            IconButton(
              onClick = { passwordVisible = !passwordVisible },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector =
                  if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                contentDescription = null,
              )
            }
          },
          visualTransformation =
            if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("admin_dialog_password_input"),
        )
        if (loginError) {
          Text(
            text = strings.loginFailedMsg,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onLogin(loginInput.trim(), passwordInput) },
        enabled = loginInput.isNotBlank() && passwordInput.isNotBlank(),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("admin_dialog_submit_btn"),
      ) {
        Text(text = strings.loginBtn)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = strings.cancelAction)
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickContactBanner(
  strings: AppStrings,
  phoneDisplay: String,
  onCall: () -> Unit,
  onEmail: () -> Unit,
  onMap: () -> Unit,
  onOpenContacts: () -> Unit,
) {
  val spec = LocalResponsiveUiSpec.current
  Card(
    modifier = Modifier.fillMaxWidth().testTag("home_contact_card"),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
      ),
    shape = MaterialTheme.shapes.large,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(spec.cardPadding),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
          Text(
            text = strings.navContacts,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = phoneDisplay,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        AssistChip(
          onClick = onOpenContacts,
          label = {
            Text(
              text = strings.readOnSite,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("home_all_contacts_chip"),
        )
      }

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = if (spec.isCompactWidth) 2 else 3,
      ) {
        FilledTonalButton(
          onClick = onCall,
          modifier =
            Modifier.weight(1f).minimumInteractiveComponentSize().testTag("home_call_btn"),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        ) {
          Icon(Icons.Filled.Call, contentDescription = strings.callAction, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.callAction,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        FilledTonalButton(
          onClick = onEmail,
          modifier =
            Modifier.weight(1f).minimumInteractiveComponentSize().testTag("home_email_btn"),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        ) {
          Icon(Icons.Filled.Email, contentDescription = strings.emailAction, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.emailAction,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        FilledTonalButton(
          onClick = onMap,
          modifier =
            Modifier.weight(1f).minimumInteractiveComponentSize().testTag("home_map_btn"),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        ) {
          Icon(Icons.Filled.LocationOn, contentDescription = strings.mapAction, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = strings.mapAction,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}
