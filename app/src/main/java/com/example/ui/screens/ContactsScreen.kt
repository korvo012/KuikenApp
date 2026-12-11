package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.KuikenGeoDefaults
import com.example.model.ThemePreference
import com.example.ui.AppStrings
import com.example.ui.IntentHelpers
import com.example.ui.MainUiState
import com.example.ui.theme.LocalResponsiveUiSpec

@Composable
fun ContactsScreen(
  uiState: MainUiState,
  strings: AppStrings,
  onSetLanguage: (AppLanguage) -> Unit,
  onSetTheme: (ThemePreference) -> Unit,
  onOpenPortalUrl: (String) -> Unit,
  onLoginLocal: (String, String) -> Unit,
  onClearLocalErrors: () -> Unit,
  onLogoutLocal: () -> Unit,
  onSaveFacebookConfig: (String, String) -> Unit,
  onResetFacebookConfig: () -> Unit,
  isNonAdminSignedIn: Boolean = false,
  isVerifiedCloudAdmin: Boolean = false,
  onOpenUsersDatabase: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lang = uiState.language
  val facts = uiState.schoolFacts
  var showAdminLoginDialog by remember { mutableStateOf(false) }
  var showMapDialog by remember { mutableStateOf(false) }

  LaunchedEffect(isNonAdminSignedIn) {
    if (isNonAdminSignedIn) {
      showAdminLoginDialog = false
    }
  }

  val spec = LocalResponsiveUiSpec.current

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = spec.horizontalPadding, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = strings.contactsHeader,
          style = MaterialTheme.typography.headlineSmall,
        )
      }

      item {
        OutlinedCard(
          modifier = Modifier.fillMaxWidth().testTag("school_passport_card"),
          colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.outlineVariant),
          shape = MaterialTheme.shapes.large,
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = facts.fullName.get(lang),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = facts.department.get(lang),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider()

            PassportRow(
              icon = Icons.Filled.Person,
              label = strings.directorLabel,
              value = facts.director,
            )
            PassportRow(
              icon = Icons.Filled.LocationOn,
              label = strings.addressLabel,
              value = facts.address.get(lang),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              StatBadge(
                icon = Icons.Filled.Groups,
                label = strings.capacityLabel,
                value = "${facts.studentCapacity}",
                modifier = Modifier.weight(1f),
              )
              StatBadge(
                icon = Icons.Filled.Apartment,
                label = strings.floorsLabel,
                value = "${facts.floors}",
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          ContactActionTile(
            icon = Icons.Filled.Call,
            title = strings.callAction,
            subtitle = facts.phoneDisplay,
            testTag = "contact_call_tile",
            onClick = { IntentHelpers.dialPhone(context, facts.phoneDial, strings.noAppError) },
          )
          ContactActionTile(
            icon = Icons.Filled.Email,
            title = strings.emailAction,
            subtitle = facts.email,
            testTag = "contact_email_tile",
            onClick = {
              IntentHelpers.sendEmail(
                context,
                facts.email,
                facts.shortName.get(lang),
                strings.noAppError,
              )
            },
          )
          ContactActionTile(
            icon = Icons.Filled.LocationOn,
            title = strings.mapAction,
            subtitle = facts.address.get(lang),
            testTag = "contact_map_tile",
            onClick = { showMapDialog = true },
          )
          ContactActionTile(
            icon = Icons.Filled.CameraAlt,
            title = strings.instagramAction,
            subtitle = facts.instagramHandle,
            testTag = "contact_instagram_tile",
            onClick = {
              IntentHelpers.openUrlExternal(context, facts.instagramUrl, strings.noAppError)
            },
          )
          ContactActionTile(
            icon = Icons.Filled.Public,
            title = strings.websiteAction,
            subtitle = facts.websiteUrl,
            testTag = "contact_website_tile",
            onClick = { onOpenPortalUrl(facts.websiteUrl) },
          )
          OutlinedCard(
            modifier = Modifier.fillMaxWidth().testTag("project_author_card"),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = MaterialTheme.shapes.small,
                  modifier = Modifier.size(42.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = Icons.Filled.Person,
                      contentDescription = strings.projectAuthorRole,
                      tint = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = strings.projectAuthorRole,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = strings.projectAuthorName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
              Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.small,
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(MaterialTheme.shapes.small)
                    .clickable {
                      IntentHelpers.openUrlExternal(
                        context,
                        strings.projectAuthorInstagramUrl,
                        strings.noAppError,
                      )
                    }
                    .testTag("author_instagram_btn"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = strings.instagramAction,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = strings.instagramAction,
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = strings.projectAuthorInstagramHandle,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.primary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          }
        }
      }

      item {
        OutlinedCard(
          modifier = Modifier.fillMaxWidth().testTag("appearance_settings_card"),
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Language,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(text = strings.appearanceTitle, style = MaterialTheme.typography.titleMedium)
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = strings.languageLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                  selected = uiState.language == AppLanguage.KK,
                  onClick = { onSetLanguage(AppLanguage.KK) },
                  shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("lang_kk_btn"),
                ) {
                  Text(
                    text = "Қазақша",
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                SegmentedButton(
                  selected = uiState.language == AppLanguage.RU,
                  onClick = { onSetLanguage(AppLanguage.RU) },
                  shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("lang_ru_btn"),
                ) {
                  Text(
                    text = "Русский",
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = strings.themeLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val themes =
                  listOf(
                    ThemePreference.SYSTEM to strings.themeSystem,
                    ThemePreference.LIGHT to strings.themeLight,
                    ThemePreference.DARK to strings.themeDark,
                  )
                themes.forEachIndexed { idx, (pref, label) ->
                  SegmentedButton(
                    selected = uiState.themePreference == pref,
                    onClick = { onSetTheme(pref) },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = themes.size),
                    modifier =
                      Modifier.minimumInteractiveComponentSize()
                        .testTag("theme_${pref.key}_btn"),
                  ) {
                    Text(
                      text = label,
                      maxLines = 1,
                      softWrap = false,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                }
              }
            }
          }
        }
      }

      if (uiState.isAdmin || isVerifiedCloudAdmin) {
        item {
          ElevatedCard(
            modifier = Modifier.fillMaxWidth().testTag("contacts_users_database_card"),
            shape = MaterialTheme.shapes.large,
            colors =
              CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
              ),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.TableChart,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = strings.usersDbTitle,
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text = strings.usersDbSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Button(
                onClick = onOpenUsersDatabase,
                modifier =
                  Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("open_contacts_users_db_btn"),
              ) {
                Icon(
                  imageVector = Icons.Filled.TableChart,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = strings.usersDbOpenBtn)
              }
            }
          }
        }
      }

      if (!isNonAdminSignedIn) {
        item {
          ElevatedCard(
            modifier = Modifier.fillMaxWidth().testTag("contacts_admin_card"),
            shape = MaterialTheme.shapes.large,
            colors =
              CardDefaults.elevatedCardColors(
                containerColor =
                  if (uiState.isAdmin) MaterialTheme.colorScheme.tertiaryContainer
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
              ),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.AdminPanelSettings,
                  contentDescription = null,
                  tint =
                    if (uiState.isAdmin) MaterialTheme.colorScheme.onTertiaryContainer
                    else MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text =
                      if (uiState.isAdmin) strings.adminModeActiveTitle else strings.adminLoginDialogTitle,
                    style = MaterialTheme.typography.titleMedium,
                  )
                  Text(
                    text =
                      if (uiState.isAdmin) strings.adminModeSubtitle else strings.adminLoginHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              if (uiState.isAdmin) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                OutlinedButton(
                  onClick = onLogoutLocal,
                  modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(text = strings.signOutBtn)
                }
              } else {
                Button(
                  onClick = {
                    onClearLocalErrors()
                    showAdminLoginDialog = true
                  },
                  modifier =
                    Modifier.fillMaxWidth()
                      .minimumInteractiveComponentSize()
                      .testTag("contacts_admin_login_btn"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(text = strings.adminLoginBtn)
                }
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }

  if (showAdminLoginDialog && !isNonAdminSignedIn) {
    AdminLoginDialog(
      strings = strings,
      isAdmin = uiState.isAdmin,
      loginError = uiState.localLoginError,
      onClearError = onClearLocalErrors,
      onLogin = onLoginLocal,
      onDismiss = { showAdminLoginDialog = false },
    )
  }

  if (showMapDialog) {
    FullScreenMapDialog(
      schoolTitle = facts.shortName.get(lang),
      schoolAddress = facts.address.get(lang),
      pins = emptyList(),
      focusLat = KuikenGeoDefaults.SCHOOL_LAT,
      focusLng = KuikenGeoDefaults.SCHOOL_LNG,
      strings = strings,
      onOpenExternalMap = {
        IntentHelpers.openGeoMap(context, facts.geoUri, strings.noAppError)
      },
      onDismiss = { showMapDialog = false },
    )
  }
}

@Composable
private fun PassportRow(icon: ImageVector, label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(20.dp).padding(top = 2.dp),
    )
    Column {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
  }
}

@Composable
private fun StatBadge(
  icon: ImageVector,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = MaterialTheme.shapes.medium,
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(22.dp),
      )
      Column {
        Text(
          text = value,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun ContactActionTile(
  icon: ImageVector,
  title: String,
  subtitle: String,
  testTag: String,
  onClick: () -> Unit,
) {
  OutlinedCard(
    modifier =
      Modifier.fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .testTag(testTag),
    colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = MaterialTheme.shapes.medium,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.size(42.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(20.dp),
          )
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}
