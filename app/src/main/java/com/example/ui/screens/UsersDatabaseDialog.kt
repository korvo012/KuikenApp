package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.data.LocalRegistrationRecord
import com.example.model.MapPin
import com.example.model.UserDirectoryEntry
import com.example.ui.AppStrings
import com.example.ui.IntentHelpers
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UserDatabaseRow(
  val userId: String,
  val fullName: String,
  val login: String,
  val phone: String,
  val email: String,
  val roleLabel: String,
  val areaName: String,
  val birthDate: String = "",
  val gender: String = "",
  val schoolClass: String = "",
  val teachingSubject: String = "",
  val isCloud: Boolean,
  val createdAtMillis: Long,
  val updatedAtMillis: Long,
  val passwordUpdatedAtMillis: Long,
)

fun buildMergedUsersDatabaseRows(
  localUsers: List<LocalRegistrationRecord>,
  cloudDirectory: List<UserDirectoryEntry>,
  cloudPins: List<MapPin>,
): List<UserDatabaseRow> {
  val byKey = LinkedHashMap<String, UserDatabaseRow>()

  cloudDirectory.forEach { entry ->
    val uid = entry.userId.ifBlank { entry.id }
    val key = uid.ifBlank { "cloud_${entry.login.lowercase()}" }
    byKey[key] =
      UserDatabaseRow(
        userId = uid,
        fullName = entry.fullName,
        login = entry.login,
        phone = entry.phone,
        email = entry.email,
        roleLabel = entry.roleLabel,
        areaName = entry.areaName,
        birthDate = entry.birthDate,
        gender = entry.gender,
        schoolClass = entry.schoolClass,
        teachingSubject = entry.teachingSubject,
        isCloud = true,
        createdAtMillis = entry.createdAt?.toDate()?.time ?: 0L,
        updatedAtMillis = entry.updatedAt?.toDate()?.time ?: 0L,
        passwordUpdatedAtMillis = 0L,
      )
  }

  cloudPins.forEach { pin ->
    val uid = pin.userId.ifBlank { pin.id }
    val key = uid.ifBlank { "pin_${pin.login.lowercase()}" }
    if (!byKey.containsKey(key)) {
      byKey[key] =
        UserDatabaseRow(
          userId = uid,
          fullName = pin.fullName,
          login = pin.login,
          phone = "",
          email = "",
          roleLabel = pin.roleLabel,
          areaName = pin.areaName,
          isCloud = true,
          createdAtMillis = pin.createdAt?.toDate()?.time ?: 0L,
          updatedAtMillis = pin.updatedAt?.toDate()?.time ?: 0L,
          passwordUpdatedAtMillis = 0L,
        )
    }
  }

  localUsers.forEach { local ->
    val key = local.userId.ifBlank { "local_${local.login.lowercase()}" }
    if (!byKey.containsKey(key)) {
      byKey[key] =
        UserDatabaseRow(
          userId = local.userId,
          fullName = local.fullName,
          login = local.login,
          phone = local.phone,
          email = local.email,
          roleLabel = local.roleLabel,
          areaName = local.areaName,
          birthDate = local.birthDate,
          gender = local.gender,
          schoolClass = local.schoolClass,
          teachingSubject = local.teachingSubject,
          isCloud = false,
          createdAtMillis = local.createdAtMillis,
          updatedAtMillis = local.updatedAtMillis,
          passwordUpdatedAtMillis = local.passwordUpdatedAtMillis,
        )
    }
  }

  return byKey.values.sortedWith(
    compareByDescending<UserDatabaseRow> { maxOf(it.updatedAtMillis, it.createdAtMillis) }
      .thenBy { it.fullName.lowercase() }
  )
}

internal fun buildUsersDatabaseCsv(
  rows: List<UserDatabaseRow>,
  strings: AppStrings,
): String {
  val sb = StringBuilder()
  sb.append('\uFEFF') // UTF-8 BOM for Google Sheets / Excel Cyrillic compatibility
  val headers =
    listOf(
      "№",
      strings.fullNameLabel,
      strings.loginLabel.substringBefore(" ("),
      strings.phoneLabel,
      strings.emailInputLabel,
      strings.birthDateLabel.substringBefore(" ("),
      strings.genderLabel,
      strings.roleSelectLabel,
      strings.gradeNumberLabel,
      strings.teacherSubjectLabel.substringBefore(" ("),
      strings.areaSelectLabel,
      strings.profileAuthMethodLabel,
      strings.usersDbRegisteredAtLabel,
      strings.usersDbPasswordChangedAtLabel,
    )
  sb.append(headers.joinToString(",") { escapeCsvCell(it) }).append("\r\n")

  val dateFmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
  rows.forEachIndexed { idx, row ->
    val methodText = if (row.isCloud) strings.usersDbCloudMethod else strings.usersDbLocalMethod
    val regText = if (row.createdAtMillis > 0L) dateFmt.format(Date(row.createdAtMillis)) else "—"
    val passUpdText =
      if (row.passwordUpdatedAtMillis > 0L) dateFmt.format(Date(row.passwordUpdatedAtMillis))
      else "—"
    val cells =
      listOf(
        (idx + 1).toString(),
        row.fullName,
        row.login,
        row.phone.ifBlank { "—" },
        row.email.ifBlank { "—" },
        row.birthDate.ifBlank { "—" },
        row.gender.ifBlank { "—" },
        row.roleLabel,
        row.schoolClass.ifBlank { "—" },
        row.teachingSubject.ifBlank { "—" },
        row.areaName,
        methodText,
        regText,
        passUpdText,
      )
    sb.append(cells.joinToString(",") { escapeCsvCell(it) }).append("\r\n")
  }
  return sb.toString()
}

private fun escapeCsvCell(raw: String): String {
  val normalized = raw.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ').trim()
  // Mitigate spreadsheet formula injection when opened in Google Sheets / Excel
  val safe =
    if (normalized.isNotEmpty() && normalized[0] in charArrayOf('=', '+', '-', '@', '\t')) {
      "'$normalized"
    } else {
      normalized
    }
  val escaped = safe.replace("\"", "\"\"")
  return "\"$escaped\""
}

private fun shareCsvToGoogleSheets(
  context: Context,
  csvContent: String,
  fileName: String,
  strings: AppStrings,
) {
  runCatching {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(exportDir, fileName)
    outFile.writeText(csvContent, Charsets.UTF_8)
    val uri =
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, strings.usersDbTitle)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(intent, strings.usersDbShareSheetBtn))
  }.onFailure {
    Toast.makeText(context, strings.usersDbExportErrorMsg, Toast.LENGTH_SHORT).show()
  }
}

@Composable
fun UsersDatabaseDialog(
  strings: AppStrings,
  localUsers: List<LocalRegistrationRecord>,
  cloudDirectory: List<UserDirectoryEntry>,
  cloudPins: List<MapPin>,
  isDeletingUsers: Boolean = false,
  onDeleteAllNonAdminUsers: (() -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val allRows =
    remember(localUsers, cloudDirectory, cloudPins) {
      buildMergedUsersDatabaseRows(localUsers, cloudDirectory, cloudPins)
    }

  var searchQuery by rememberSaveable { mutableStateOf("") }
  var selectedRoleFilter by rememberSaveable { mutableStateOf("") }
  var showDeleteConfirmDialog by rememberSaveable { mutableStateOf(false) }

  val roleFilters =
    remember(allRows) {
      allRows.map { it.roleLabel }.filter { it.isNotBlank() }.distinct().sorted()
    }

  val filteredRows =
    remember(allRows, searchQuery, selectedRoleFilter) {
      val q = searchQuery.trim().lowercase()
      allRows.filter { row ->
        val matchesRole = selectedRoleFilter.isBlank() || row.roleLabel == selectedRoleFilter
        val matchesQuery =
          q.isEmpty() ||
            row.fullName.lowercase().contains(q) ||
            row.login.lowercase().contains(q) ||
            row.phone.lowercase().contains(q) ||
            row.email.lowercase().contains(q) ||
            row.areaName.lowercase().contains(q) ||
            row.schoolClass.lowercase().contains(q) ||
            row.teachingSubject.lowercase().contains(q)
        matchesRole && matchesQuery
      }
    }

  val defaultFileName = remember {
    val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    "kuiken_users_$stamp.csv"
  }

  val saveDocumentLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
      if (uri == null) return@rememberLauncherForActivityResult
      runCatching {
        val csv = buildUsersDatabaseCsv(filteredRows, strings)
        context.contentResolver.openOutputStream(uri)?.use { out ->
          out.write(csv.toByteArray(Charsets.UTF_8))
        } ?: error("Cannot open output stream")
      }.onSuccess {
        Toast.makeText(context, strings.usersDbExportSuccessMsg, Toast.LENGTH_LONG).show()
      }.onFailure {
        Toast.makeText(context, strings.usersDbExportErrorMsg, Toast.LENGTH_SHORT).show()
      }
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = MaterialTheme.shapes.extraLarge,
      tonalElevation = 6.dp,
      color = MaterialTheme.colorScheme.surface,
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 18.dp)
          .widthIn(max = 620.dp)
          .heightIn(max = 740.dp)
          .testTag("users_database_dialog"),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        // Header
        Row(
          modifier =
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.TableChart,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column {
              Text(
                text = strings.usersDbTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = strings.usersDbTotalCount(filteredRows.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("users_db_close_btn"),
          ) {
            Icon(imageVector = Icons.Filled.Close, contentDescription = strings.closePostBtn)
          }
        }

        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Security note banner
          Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(10.dp),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(18.dp).padding(top = 2.dp),
              )
              Text(
                text = strings.usersDbSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }

          // Search box
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(strings.usersDbSearchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
              if (searchQuery.isNotEmpty()) {
                IconButton(
                  onClick = { searchQuery = "" },
                  modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Filled.Close, contentDescription = null)
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("users_db_search_input"),
          )

          // Role filter chips
          if (roleFilters.isNotEmpty()) {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FilterChip(
                selected = selectedRoleFilter.isBlank(),
                onClick = { selectedRoleFilter = "" },
                label = { Text(strings.filterAll) },
              )
              roleFilters.forEach { role ->
                FilterChip(
                  selected = selectedRoleFilter == role,
                  onClick = {
                    selectedRoleFilter = if (selectedRoleFilter == role) "" else role
                  },
                  label = { Text(role) },
                )
              }
            }
          }

          // Google Drive / Google Sheets CSV export buttons
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = { saveDocumentLauncher.launch(defaultFileName) },
              enabled = filteredRows.isNotEmpty(),
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("users_db_save_csv_btn"),
            ) {
              Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = strings.usersDbExportDriveBtn,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium,
              )
            }
            OutlinedButton(
              onClick = {
                val csv = buildUsersDatabaseCsv(filteredRows, strings)
                shareCsvToGoogleSheets(context, csv, defaultFileName, strings)
              },
              enabled = filteredRows.isNotEmpty(),
              modifier =
                Modifier.weight(1f)
                  .minimumInteractiveComponentSize()
                  .testTag("users_db_share_csv_btn"),
            ) {
              Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = strings.usersDbShareSheetBtn,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }

          if (onDeleteAllNonAdminUsers != null) {
            OutlinedButton(
              onClick = { showDeleteConfirmDialog = true },
              enabled = allRows.isNotEmpty() && !isDeletingUsers,
              colors =
                ButtonDefaults.outlinedButtonColors(
                  contentColor = MaterialTheme.colorScheme.error,
                ),
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("users_db_delete_all_btn"),
            ) {
              if (isDeletingUsers) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.error,
                )
              } else {
                Icon(
                  imageVector = Icons.Filled.DeleteSweep,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              }
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = strings.usersDbDeleteAllBtn,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider()

        Box(
          modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 460.dp),
        ) {
          if (filteredRows.isEmpty()) {
            Box(
              modifier = Modifier.fillMaxWidth().padding(28.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = strings.adminNoUsersMsg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          } else {
            val dateFmt = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
            LazyColumn(
              modifier = Modifier.fillMaxWidth().testTag("users_db_list"),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(filteredRows, key = { "${it.isCloud}_${it.userId}_${it.login}" }) { row ->
                ElevatedCard(
                  shape = MaterialTheme.shapes.medium,
                  colors =
                    CardDefaults.elevatedCardColors(
                      containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text(
                        text = "${row.fullName} (@${row.login})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                      )
                      Surface(
                        color =
                          if (row.isCloud) MaterialTheme.colorScheme.primaryContainer
                          else MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                          Icon(
                            imageVector =
                              if (row.isCloud) Icons.Filled.CloudDone else Icons.Filled.PhoneAndroid,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint =
                              if (row.isCloud) MaterialTheme.colorScheme.onPrimaryContainer
                              else MaterialTheme.colorScheme.onSecondaryContainer,
                          )
                          Text(
                            text =
                              if (row.isCloud) strings.usersDbCloudMethod
                              else strings.usersDbLocalMethod,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color =
                              if (row.isCloud) MaterialTheme.colorScheme.onPrimaryContainer
                              else MaterialTheme.colorScheme.onSecondaryContainer,
                          )
                        }
                      }
                    }

                    val roleWithSpec =
                      listOf(
                        row.roleLabel,
                        row.schoolClass,
                        row.teachingSubject,
                        row.areaName,
                      ).filter { it.isNotBlank() }.joinToString(" • ")
                    Text(
                      text = roleWithSpec,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val personalMeta =
                      listOf(row.birthDate, row.gender).filter { it.isNotBlank() }.joinToString(" • ")
                    if (personalMeta.isNotBlank()) {
                      Text(
                        text = personalMeta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }

                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        if (row.phone.isNotBlank()) {
                          Text(
                            text = row.phone,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                          )
                        }
                        if (row.email.isNotBlank()) {
                          Text(
                            text = row.email,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                      Row {
                        if (row.phone.isNotBlank()) {
                          IconButton(
                            onClick = { IntentHelpers.dialPhone(context, row.phone, strings.noAppError) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                          ) {
                            Icon(
                              imageVector = Icons.Filled.Call,
                              contentDescription = strings.callAction,
                              tint = MaterialTheme.colorScheme.primary,
                              modifier = Modifier.size(18.dp),
                            )
                          }
                        }
                        if (row.email.isNotBlank()) {
                          IconButton(
                            onClick = {
                              IntentHelpers.sendEmail(context, row.email, strings.appTitle, strings.noAppError)
                            },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                          ) {
                            Icon(
                              imageVector = Icons.Filled.Email,
                              contentDescription = strings.emailAction,
                              tint = MaterialTheme.colorScheme.tertiary,
                              modifier = Modifier.size(18.dp),
                            )
                          }
                        }
                      }
                    }

                    if (row.createdAtMillis > 0L || row.passwordUpdatedAtMillis > 0L) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                      ) {
                        if (row.createdAtMillis > 0L) {
                          Text(
                            text = "${strings.usersDbRegisteredAtLabel}: ${dateFmt.format(Date(row.createdAtMillis))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        if (row.passwordUpdatedAtMillis > 0L) {
                          Text(
                            text = "${strings.usersDbPasswordChangedAtLabel}: ${dateFmt.format(Date(row.passwordUpdatedAtMillis))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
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
      }
    }
  }

  if (showDeleteConfirmDialog && onDeleteAllNonAdminUsers != null) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirmDialog = false },
      title = {
        Text(
          text = strings.usersDbDeleteConfirmTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = strings.usersDbDeleteConfirmMsg,
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirmDialog = false
            onDeleteAllNonAdminUsers()
          },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("users_db_delete_confirm_btn"),
        ) {
          Text(text = strings.usersDbDeleteConfirmAction)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showDeleteConfirmDialog = false },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text(text = strings.cancelAction)
        }
      },
    )
  }
}
