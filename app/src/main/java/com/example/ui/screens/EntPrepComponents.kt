package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClubsDataRepository
import com.example.model.AppLanguage
import com.example.model.EntBankQuestion
import com.example.model.EntBankSection
import com.example.model.EntBankVariant
import com.example.model.TestAttemptRecord
import com.example.model.TestWrongQuestionRecord
import com.example.ui.AppStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
internal fun EntPrepSectionsContent(
  language: AppLanguage,
  strings: AppStrings,
  isRegistered: Boolean = true,
  activeUserId: String = "",
  testHistory: List<TestAttemptRecord> = emptyList(),
  onSaveTestAttempt: (TestAttemptRecord) -> Unit = {},
  onClearTestHistory: (String) -> Unit = {},
  onRequireRegistration: () -> Unit = {},
) {
  val context = LocalContext.current
  var sections by remember { mutableStateOf<List<EntBankSection>>(emptyList()) }
  var isLoading by remember { mutableStateOf(true) }
  var showHistoryTab by rememberSaveable { mutableStateOf(false) }
  var selectedSectionId by rememberSaveable { mutableStateOf<String?>(null) }
  var selectedVariantNumber by rememberSaveable { mutableStateOf<Int?>(null) }
  val selectedAnswers = remember { mutableStateMapOf<String, Int>() }

  LaunchedEffect(Unit) {
    sections = ClubsDataRepository.loadEntBank(context)
    isLoading = false
  }

  val userHistoryCount = remember(testHistory, activeUserId) {
    if (activeUserId.isBlank()) 0 else testHistory.count { it.userId == activeUserId }
  }
  val activeSection = remember(sections, selectedSectionId) {
    sections.firstOrNull { it.id == selectedSectionId }
  }
  val activeVariant = remember(activeSection, selectedVariantNumber) {
    activeSection?.variants?.firstOrNull { it.variantNumber == selectedVariantNumber }
  }

  Column(modifier = Modifier.fillMaxWidth()) {
    SingleChoiceSegmentedButtonRow(
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp)
          .testTag("ent_top_mode_row")
    ) {
      SegmentedButton(
        selected = !showHistoryTab,
        onClick = { showHistoryTab = false },
        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("tab_ent_tests"),
      ) {
        Text(
          text = strings.entTestsTabLabel,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }
      SegmentedButton(
        selected = showHistoryTab,
        onClick = { showHistoryTab = true },
        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("tab_ent_history"),
      ) {
        Text(
          text = strings.entHistoryTabLabel(userHistoryCount),
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    if (showHistoryTab) {
      BackHandler { showHistoryTab = false }
      EntTestHistoryView(
        history = testHistory,
        activeUserId = activeUserId,
        language = language,
        strings = strings,
        onClearHistory = onClearTestHistory,
      )
    } else {
      when {
        isLoading -> {
          Box(
            modifier = Modifier.fillMaxWidth().padding(32.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CircularProgressIndicator()
              Text(
                text = strings.entLoadingBankMsg,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        activeSection != null && activeVariant != null -> {
          BackHandler { selectedVariantNumber = null }
          EntVariantQuizView(
            section = activeSection,
            variant = activeVariant,
            selectedAnswers = selectedAnswers,
            isRegistered = isRegistered,
            activeUserId = activeUserId,
            language = language,
            strings = strings,
            onSaveAttempt = onSaveTestAttempt,
            onRequireRegistration = onRequireRegistration,
            onBack = { selectedVariantNumber = null },
            onNextVariant = { nextNum -> selectedVariantNumber = nextNum },
          )
        }
        activeSection != null -> {
          BackHandler { selectedSectionId = null }
          EntVariantsGridView(
            section = activeSection,
            selectedAnswers = selectedAnswers,
            isRegistered = isRegistered,
            language = language,
            strings = strings,
            onRequireRegistration = onRequireRegistration,
            onBack = { selectedSectionId = null },
            onSelectVariant = { num -> selectedVariantNumber = num },
          )
        }
        else -> {
          EntSubjectSectionsListView(
            sections = sections,
            isRegistered = isRegistered,
            language = language,
            strings = strings,
            onRequireRegistration = onRequireRegistration,
            onSelectSection = { sid ->
              selectedSectionId = sid
              selectedVariantNumber = null
            },
          )
        }
      }
    }
  }
}

@Composable
private fun EntSubjectSectionsListView(
  sections: List<EntBankSection>,
  isRegistered: Boolean,
  language: AppLanguage,
  strings: AppStrings,
  onRequireRegistration: () -> Unit,
  onSelectSection: (String) -> Unit,
) {
  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (!isRegistered) {
      item {
        RegistrationRequiredLockBanner(
          strings = strings,
          onGoToAuth = onRequireRegistration,
        )
      }
    }

    item {
      Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = strings.entUniqueQuestionsNote,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }
    }

    items(sections, key = { it.id }) { section ->
      val totalQs = remember(section) { section.variants.sumOf { it.questions.size } }
      val isGeneral = section.isGeneral
      Surface(
        onClick = { onSelectSection(section.id) },
        shape = MaterialTheme.shapes.large,
        color =
          if (isGeneral) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
          else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border =
          BorderStroke(
            width = if (isGeneral) 1.5.dp else 1.dp,
            color =
              if (isGeneral) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
          ),
        modifier =
          Modifier.fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("ent_section_${section.id}"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Surface(
            color =
              if (isGeneral) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.primaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.size(42.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector =
                  if (isGeneral) Icons.AutoMirrored.Filled.Assignment
                  else Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint =
                  if (isGeneral) MaterialTheme.colorScheme.onPrimary
                  else MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
              )
            }
          }

          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (isGeneral) {
              Text(
                text = strings.entGeneralSectionBadge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Text(
              text = section.title.get(language),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = strings.entVariantsCountBadge(section.variants.size, totalQs),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          Icon(
            imageVector = if (!isRegistered) Icons.Filled.Lock else Icons.Filled.ChevronRight,
            contentDescription = if (!isRegistered) strings.lockedRegistrationTitle else null,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }
  }
}

@Composable
private fun EntVariantsGridView(
  section: EntBankSection,
  selectedAnswers: Map<String, Int>,
  isRegistered: Boolean,
  language: AppLanguage,
  strings: AppStrings,
  onRequireRegistration: () -> Unit,
  onBack: () -> Unit,
  onSelectVariant: (Int) -> Unit,
) {
  val variantRows = remember(section) { section.variants.chunked(3) }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("ent_variants_back_btn"),
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.entBackBtn)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = section.title.get(language),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = strings.entUniqueQuestionsNote,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (!isRegistered) {
      item {
        RegistrationRequiredLockBanner(
          strings = strings,
          onGoToAuth = onRequireRegistration,
        )
      }
    }

    items(
      items = variantRows,
      key = { row -> row.first().variantNumber },
      contentType = { "variant_row" },
    ) { rowVariants ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        rowVariants.forEach { variant ->
          val progressPair by
            remember(variant) {
              derivedStateOf {
                var answered = 0
                var correct = 0
                for (q in variant.questions) {
                  val ans = selectedAnswers[q.id]
                  if (ans != null) {
                    answered++
                    if (ans == q.correctIndex) correct++
                  }
                }
                answered to correct
              }
            }
          val answeredCount = progressPair.first
          val correctCount = progressPair.second
          val hasProgress = answeredCount > 0

          Surface(
            onClick = { onSelectVariant(variant.variantNumber) },
            shape = MaterialTheme.shapes.medium,
            color =
              if (hasProgress) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
              else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border =
              BorderStroke(
                1.dp,
                if (hasProgress) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
              ),
            modifier =
              Modifier.weight(1f)
                .minimumInteractiveComponentSize()
                .testTag("ent_variant_${section.id}_${variant.variantNumber}"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                if (!isRegistered) {
                  Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = strings.lockedRegistrationTitle,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp),
                  )
                }
                Text(
                  text = strings.entVariantTitle(variant.variantNumber),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              Text(
                text =
                  if (hasProgress) "$correctCount / ${variant.questions.size}"
                  else strings.entQuestionsCountShort(variant.questions.size),
                style = MaterialTheme.typography.labelSmall,
                color =
                  if (hasProgress) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        repeat(3 - rowVariants.size) { Spacer(modifier = Modifier.weight(1f)) }
      }
    }
  }
}

@Composable
private fun EntVariantQuizView(
  section: EntBankSection,
  variant: EntBankVariant,
  selectedAnswers: MutableMap<String, Int>,
  isRegistered: Boolean,
  activeUserId: String,
  language: AppLanguage,
  strings: AppStrings,
  onSaveAttempt: (TestAttemptRecord) -> Unit,
  onRequireRegistration: () -> Unit,
  onBack: () -> Unit,
  onNextVariant: (Int) -> Unit,
) {
  var quizRunKey by rememberSaveable(section.id, variant.variantNumber) { mutableIntStateOf(0) }
  var elapsedSeconds by rememberSaveable(section.id, variant.variantNumber, quizRunKey) {
    mutableIntStateOf(0)
  }
  var isAttemptSaved by rememberSaveable(section.id, variant.variantNumber, quizRunKey) {
    mutableStateOf(false)
  }
  var showLockedDialog by remember { mutableStateOf(false) }

  if (showLockedDialog) {
    RegistrationRequiredDialog(
      strings = strings,
      onGoToAuth = {
        showLockedDialog = false
        onRequireRegistration()
      },
      onDismiss = { showLockedDialog = false },
    )
  }

  val answeredCount by
    remember(variant) {
      derivedStateOf { variant.questions.count { selectedAnswers.containsKey(it.id) } }
    }
  val correctCount by
    remember(variant) {
      derivedStateOf { variant.questions.count { selectedAnswers[it.id] == it.correctIndex } }
    }
  val hasNextVariant =
    remember(section, variant.variantNumber) {
      section.variants.any { it.variantNumber == variant.variantNumber + 1 }
    }

  LaunchedEffect(section.id, variant.variantNumber, quizRunKey, isRegistered, isAttemptSaved) {
    if (!isRegistered || isAttemptSaved) return@LaunchedEffect
    while (isActive && !isAttemptSaved) {
      delay(1_000L)
      elapsedSeconds++
    }
  }

  fun commitAttemptToHistory() {
    if (!isRegistered || isAttemptSaved || answeredCount == 0 || activeUserId.isBlank()) return
    val wrongs =
      variant.questions.mapIndexedNotNull { idx, q ->
        val sel = selectedAnswers[q.id]
        if (sel == q.correctIndex) null
        else {
          TestWrongQuestionRecord(
            questionNumber = idx + 1,
            questionText = q.question,
            selectedOptionIndex = sel ?: -1,
            selectedOptionText = sel?.let { q.options.getOrNull(it).orEmpty() }.orEmpty(),
            correctOptionIndex = q.correctIndex,
            correctOptionText = q.options.getOrNull(q.correctIndex).orEmpty(),
          )
        }
      }
    val now = System.currentTimeMillis()
    onSaveAttempt(
      TestAttemptRecord(
        id = "attempt_${section.id}_v${variant.variantNumber}_$now",
        userId = activeUserId,
        sectionId = section.id,
        sectionTitleKk = section.title.kk,
        sectionTitleRu = section.title.ru,
        variantNumber = variant.variantNumber,
        totalQuestions = variant.questions.size,
        answeredCount = answeredCount,
        correctCount = correctCount,
        wrongQuestions = wrongs,
        durationSeconds = elapsedSeconds,
        submittedAtMillis = now,
      )
    )
    isAttemptSaved = true
  }

  LaunchedEffect(answeredCount, isRegistered) {
    if (isRegistered && !isAttemptSaved && variant.questions.isNotEmpty() && answeredCount == variant.questions.size) {
      commitAttemptToHistory()
    }
  }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("ent_quiz_back_btn"),
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.entBackBtn)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${section.title.get(language)} • ${strings.entVariantTitle(variant.variantNumber)}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text =
              "${strings.entQuestionsCountShort(variant.questions.size)} • ${strings.entTimerLabel(formatDurationMmSs(elapsedSeconds))}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    if (!isRegistered) {
      item {
        RegistrationRequiredLockBanner(
          strings = strings,
          onGoToAuth = onRequireRegistration,
        )
      }
    } else {
      item {
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.clubsScoreLabel(correctCount, variant.questions.size),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            TextButton(
              onClick = {
                variant.questions.forEach { selectedAnswers.remove(it.id) }
                quizRunKey++
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("ent_reset_quiz_btn"),
            ) {
              Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(text = strings.clubsResetQuizBtn)
            }
          }
        }
      }
    }

    itemsIndexed(variant.questions, key = { _, q -> q.id }) { idx, q ->
      EntBankQuestionCard(
        index = idx + 1,
        question = q,
        selectedOption = if (isRegistered) selectedAnswers[q.id] else null,
        isLocked = !isRegistered,
        strings = strings,
        onSelectOption = { optIdx ->
          if (!isRegistered) {
            showLockedDialog = true
          } else if (!selectedAnswers.containsKey(q.id)) {
            selectedAnswers[q.id] = optIdx
          }
        },
      )
    }

    if (isRegistered && answeredCount > 0) {
      item(key = "ent_answer_sheet") {
        EntAnswerSheetCard(
          variant = variant,
          selectedAnswers = selectedAnswers,
          elapsedSeconds = elapsedSeconds,
          isSaved = isAttemptSaved,
          strings = strings,
          onSaveAttempt = { commitAttemptToHistory() },
        )
      }
    }

    if (hasNextVariant) {
      item {
        Spacer(modifier = Modifier.height(4.dp))
        Button(
          onClick = { onNextVariant(variant.variantNumber + 1) },
          modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(text = strings.entNextVariantBtn(variant.variantNumber + 1))
        }
      }
    }
  }
}

@Composable
private fun EntBankQuestionCard(
  index: Int,
  question: EntBankQuestion,
  selectedOption: Int?,
  isLocked: Boolean,
  strings: AppStrings,
  onSelectOption: (Int) -> Unit,
) {
  ElevatedCard(
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Text(
          text = "$index. ${question.question}",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f).padding(end = 6.dp),
        )
        if (isLocked) {
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = strings.lockedRegistrationTitle,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      question.options.forEachIndexed { idx, opt ->
        val answered = selectedOption != null
        val isSelected = selectedOption == idx
        val isCorrect = idx == question.correctIndex

        val containerColor: Color =
          when {
            isLocked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
            !answered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            isCorrect -> MaterialTheme.colorScheme.primaryContainer
            isSelected -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
          }
        val contentColor: Color =
          when {
            isLocked -> MaterialTheme.colorScheme.onSurfaceVariant
            !answered -> MaterialTheme.colorScheme.onSurface
            isCorrect -> MaterialTheme.colorScheme.onPrimaryContainer
            isSelected -> MaterialTheme.colorScheme.onErrorContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          }

        Surface(
          onClick = { onSelectOption(idx) },
          color = containerColor,
          shape = MaterialTheme.shapes.medium,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("ent_option_${question.id}_$idx"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${'A' + idx}) $opt",
              style = MaterialTheme.typography.bodyMedium,
              color = contentColor,
              modifier = Modifier.weight(1f),
            )
            if (isLocked) {
              Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = strings.lockedRegistrationTitle,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
              )
            } else if (answered && isCorrect) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }
    }
  }
}
