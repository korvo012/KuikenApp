package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.model.EntGeneralTrack
import com.example.model.EntProfilePair
import com.example.model.LocalizedText
import com.example.model.TestAttemptRecord
import com.example.model.TestWrongQuestionRecord
import com.example.ui.AppStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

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
  var generalTrackName by rememberSaveable { mutableStateOf(EntGeneralTrack.STANDARD.name) }
  var selectedPairId by rememberSaveable {
    mutableStateOf(ClubsDataRepository.entProfilePairs.first().id)
  }

  val selectedAnswers = remember { mutableStateMapOf<String, Set<Int>>() }
  val submittedRuns = remember { mutableStateMapOf<String, Boolean>() }

  LaunchedEffect(Unit) {
    sections = ClubsDataRepository.loadEntBank(context)
    isLoading = false
  }

  val generalTrack = remember(generalTrackName) {
    runCatching { EntGeneralTrack.valueOf(generalTrackName) }.getOrDefault(EntGeneralTrack.STANDARD)
  }
  val selectedPair = remember(selectedPairId) {
    ClubsDataRepository.entProfilePairs.firstOrNull { it.id == selectedPairId }
      ?: ClubsDataRepository.entProfilePairs.first()
  }

  val userHistoryCount = remember(testHistory, activeUserId) {
    if (activeUserId.isBlank()) 0 else testHistory.count { it.userId == activeUserId }
  }
  val activeSection = remember(sections, selectedSectionId) {
    sections.firstOrNull { it.id == selectedSectionId }
  }
  val activeRunScope =
    remember(activeSection, generalTrack, selectedPair, selectedVariantNumber) {
      val s = activeSection ?: return@remember ""
      val v = selectedVariantNumber ?: return@remember ""
      if (s.isGeneral) "gen_${generalTrack.name.lowercase()}_${selectedPair.id}_v$v"
      else "${s.id}_v$v"
    }
  val activeVariant =
    remember(sections, activeSection, selectedVariantNumber, generalTrack, selectedPair) {
      val sec = activeSection ?: return@remember null
      val vNum = selectedVariantNumber ?: return@remember null
      if (sec.isGeneral) {
        ClubsDataRepository.buildGeneralEntVariant(
          sections = sections,
          track = generalTrack,
          pair = if (generalTrack == EntGeneralTrack.STANDARD) selectedPair else null,
          variantNumber = vNum,
        )
      } else {
        sec.variants.firstOrNull { it.variantNumber == vNum }
      }
    }

  val activeQuizTitle =
    remember(activeSection, generalTrack, selectedPair, language, strings) {
      val sec = activeSection ?: return@remember LocalizedText("", "")
      if (!sec.isGeneral) sec.title
      else if (generalTrack == EntGeneralTrack.CREATIVE) {
        LocalizedText(
          kk = "${sec.title.kk} • Шығармашылық",
          ru = "${sec.title.ru} • Творческий",
        )
      } else {
        LocalizedText(
          kk = "${sec.title.kk} • ${selectedPair.title.kk}",
          ru = "${sec.title.ru} • ${selectedPair.title.ru}",
        )
      }
    }

  Column(modifier = Modifier.fillMaxSize()) {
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

    Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
      if (showHistoryTab) {
        BackHandler { showHistoryTab = false }
        EntTestHistoryView(
          history = testHistory,
          activeUserId = activeUserId,
          language = language,
          strings = strings,
          onClearHistory = onClearTestHistory,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        when {
          isLoading -> {
            Box(
              modifier = Modifier.fillMaxSize().padding(32.dp),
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
              quizTitle = activeQuizTitle,
              runScopeKey = activeRunScope,
              variant = activeVariant,
              selectedAnswers = selectedAnswers,
              submittedRuns = submittedRuns,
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
              allSections = sections,
              section = activeSection,
              generalTrack = generalTrack,
              selectedPair = selectedPair,
              selectedAnswers = selectedAnswers,
              submittedRuns = submittedRuns,
              isRegistered = isRegistered,
              language = language,
              strings = strings,
              onSelectTrack = { generalTrackName = it.name },
              onSelectPair = { selectedPairId = it.id },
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
  val orderedSections = remember(sections) { sections.sortedByDescending { it.isGeneral } }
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

    items(orderedSections, key = { it.id }) { section ->
      val isGeneral = section.isGeneral
      val badgeText =
        if (isGeneral) strings.entVariantsCountBadge(30, 120 * 30)
        else {
          val totalQs = section.variants.sumOf { it.questions.size }
          strings.entVariantsCountBadge(section.variants.size, totalQs)
        }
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
              text = badgeText,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EntVariantsGridView(
  allSections: List<EntBankSection>,
  section: EntBankSection,
  generalTrack: EntGeneralTrack,
  selectedPair: EntProfilePair,
  selectedAnswers: Map<String, Set<Int>>,
  submittedRuns: Map<String, Boolean>,
  isRegistered: Boolean,
  language: AppLanguage,
  strings: AppStrings,
  onSelectTrack: (EntGeneralTrack) -> Unit,
  onSelectPair: (EntProfilePair) -> Unit,
  onRequireRegistration: () -> Unit,
  onBack: () -> Unit,
  onSelectVariant: (Int) -> Unit,
) {
  val variantList =
    remember(allSections, section, generalTrack, selectedPair) {
      if (!section.isGeneral) section.variants
      else {
        (1..30).map { vNum ->
          ClubsDataRepository.buildGeneralEntVariant(
            sections = allSections,
            track = generalTrack,
            pair = if (generalTrack == EntGeneralTrack.STANDARD) selectedPair else null,
            variantNumber = vNum,
          )
        }
      }
    }
  val variantRows = remember(variantList) { variantList.chunked(3) }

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

    if (section.isGeneral) {
      item {
        ElevatedCard(
          shape = MaterialTheme.shapes.large,
          colors =
            CardDefaults.elevatedCardColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
          modifier = Modifier.fillMaxWidth().testTag("ent_general_config_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              SegmentedButton(
                selected = generalTrack == EntGeneralTrack.STANDARD,
                onClick = { onSelectTrack(EntGeneralTrack.STANDARD) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("ent_general_track_standard"),
              ) {
                Text(
                  text = strings.entTrackStandardLabel,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  style = MaterialTheme.typography.labelMedium,
                )
              }
              SegmentedButton(
                selected = generalTrack == EntGeneralTrack.CREATIVE,
                onClick = { onSelectTrack(EntGeneralTrack.CREATIVE) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("ent_general_track_creative"),
              ) {
                Text(
                  text = strings.entTrackCreativeLabel,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  style = MaterialTheme.typography.labelMedium,
                )
              }
            }

            Surface(
              color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = strings.entCoreSubjectsTitle,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                  text =
                    if (generalTrack == EntGeneralTrack.CREATIVE) strings.entCreativeSubjectsNote
                    else strings.entCoreStandardSummary,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }

            if (generalTrack == EntGeneralTrack.STANDARD) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = strings.entProfilePairSelectTitle,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  ClubsDataRepository.entProfilePairs.forEach { pair ->
                    val isSel = pair.id == selectedPair.id
                    FilterChip(
                      selected = isSel,
                      onClick = { onSelectPair(pair) },
                      label = {
                        Text(
                          text = pair.title.get(language),
                          style = MaterialTheme.typography.labelSmall,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      },
                      modifier = Modifier.testTag("ent_pair_chip_${pair.id}"),
                    )
                  }
                }
              }
            }
          }
        }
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
          val runKey =
            if (section.isGeneral) {
              "gen_${generalTrack.name.lowercase()}_${selectedPair.id}_v${variant.variantNumber}"
            } else {
              "${section.id}_v${variant.variantNumber}"
            }
          val isSubmitted = submittedRuns[runKey] == true
          val progressTriple by
            remember(variant, runKey, isSubmitted) {
              derivedStateOf {
                var answered = 0
                var earned = 0
                val maxPts = variant.questions.sumOf { it.points.coerceAtLeast(1) }
                for (q in variant.questions) {
                  val ans = selectedAnswers[q.id].orEmpty()
                  if (ans.isNotEmpty()) {
                    answered++
                    if (isSubmitted) {
                      earned += ClubsDataRepository.scoreQuestion(q, ans)
                    }
                  }
                }
                Triple(answered, earned, maxPts)
              }
            }
          val answeredCount = progressTriple.first
          val earnedPoints = progressTriple.second
          val maxPoints = progressTriple.third
          val hasProgress = answeredCount > 0 || isSubmitted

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
                  when {
                    isSubmitted -> "$earnedPoints / $maxPoints"
                    hasProgress -> "$answeredCount / ${variant.questions.size}"
                    else -> strings.entQuestionsCountShort(variant.questions.size)
                  },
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

private sealed interface QuizListItem {
  data object Header : QuizListItem
  data object StatusOrLockBanner : QuizListItem
  data class SubjectJumpStrip(val subjects: List<Triple<String, LocalizedText, Int>>) : QuizListItem
  data class SubjectHeader(val subjectTitle: LocalizedText, val count: Int, val maxPts: Int) : QuizListItem
  data class QuestionRow(val questionNumber: Int, val question: EntBankQuestion) : QuizListItem
  data object NextVariantRow : QuizListItem
}

@Composable
private fun EntVariantQuizView(
  section: EntBankSection,
  quizTitle: LocalizedText,
  runScopeKey: String,
  variant: EntBankVariant,
  selectedAnswers: MutableMap<String, Set<Int>>,
  submittedRuns: MutableMap<String, Boolean>,
  isRegistered: Boolean,
  activeUserId: String,
  language: AppLanguage,
  strings: AppStrings,
  onSaveAttempt: (TestAttemptRecord) -> Unit,
  onRequireRegistration: () -> Unit,
  onBack: () -> Unit,
  onNextVariant: (Int) -> Unit,
) {
  var quizRunKey by rememberSaveable(runScopeKey) { mutableIntStateOf(0) }
  var elapsedSeconds by rememberSaveable(runScopeKey, quizRunKey) { mutableIntStateOf(0) }
  var isAttemptSaved by rememberSaveable(runScopeKey, quizRunKey) { mutableStateOf(false) }
  var showLockedDialog by remember { mutableStateOf(false) }
  var showConfirmFinishDialog by remember { mutableStateOf(false) }
  var selectedSubjectFilter by rememberSaveable(runScopeKey) { mutableStateOf("") }

  val isRevealed = submittedRuns[runScopeKey] == true
  val listState = rememberLazyListState()
  val coroutineScope = rememberCoroutineScope()

  val answeredCount by
    remember(variant) {
      derivedStateOf { variant.questions.count { !selectedAnswers[it.id].isNullOrEmpty() } }
    }
  val maxPoints = remember(variant) { variant.questions.sumOf { it.points.coerceAtLeast(1) } }
  val earnedPoints by
    remember(variant, isRevealed) {
      derivedStateOf {
        if (!isRevealed) 0
        else variant.questions.sumOf { ClubsDataRepository.scoreQuestion(it, selectedAnswers[it.id].orEmpty()) }
      }
    }
  val exactCorrectCount by
    remember(variant, isRevealed) {
      derivedStateOf {
        if (!isRevealed) 0
        else variant.questions.count { ClubsDataRepository.isQuestionExactMatch(it, selectedAnswers[it.id].orEmpty()) }
      }
    }
  val hasNextVariant = variant.variantNumber < 30

  val distinctSubjects =
    remember(variant) {
      val seen = LinkedHashMap<String, Triple<String, LocalizedText, Int>>()
      variant.questions.forEach { q ->
        val sid = q.subjectId.ifBlank { section.id }
        val existing = seen[sid]
        if (existing == null) {
          val t =
            if (q.subjectTitleKk.isNotBlank()) LocalizedText(q.subjectTitleKk, q.subjectTitleRu)
            else section.title
          seen[sid] = Triple(sid, t, 1)
        } else {
          seen[sid] = existing.copy(third = existing.third + 1)
        }
      }
      seen.values.toList()
    }
  val hasMultipleSubjects = distinctSubjects.size > 1

  val listRowsData =
    remember(variant, isRegistered, hasNextVariant, selectedSubjectFilter, distinctSubjects) {
      val rows = mutableListOf<QuizListItem>()
      val questionIndexToListPos = mutableMapOf<Int, Int>()
      val subjectFirstListPos = mutableMapOf<String, Int>()
      rows.add(QuizListItem.Header)
      rows.add(QuizListItem.StatusOrLockBanner)
      if (hasMultipleSubjects) {
        rows.add(QuizListItem.SubjectJumpStrip(distinctSubjects))
      }

      var lastSid = ""
      variant.questions.forEachIndexed { idx, q ->
        val sid = q.subjectId.ifBlank { section.id }
        if (selectedSubjectFilter.isNotEmpty() && sid != selectedSubjectFilter) {
          return@forEachIndexed
        }
        if (hasMultipleSubjects && sid != lastSid) {
          lastSid = sid
          val subjQs = variant.questions.filter { it.subjectId == sid }
          val subjTitle = LocalizedText(q.subjectTitleKk, q.subjectTitleRu)
          subjectFirstListPos[sid] = rows.size
          rows.add(
            QuizListItem.SubjectHeader(
              subjectTitle = subjTitle,
              count = subjQs.size,
              maxPts = subjQs.sumOf { it.points.coerceAtLeast(1) },
            )
          )
        }
        questionIndexToListPos[idx] = rows.size
        rows.add(QuizListItem.QuestionRow(questionNumber = idx + 1, question = q))
      }
      if (hasNextVariant) {
        rows.add(QuizListItem.NextVariantRow)
      }
      Triple(rows.toList(), questionIndexToListPos.toMap(), subjectFirstListPos.toMap())
    }
  val rows = listRowsData.first
  val questionIndexToListPos = listRowsData.second

  LaunchedEffect(runScopeKey, quizRunKey, isRegistered, isRevealed) {
    if (!isRegistered || isRevealed) return@LaunchedEffect
    while (isActive && !isRevealed) {
      delay(1_000L)
      elapsedSeconds++
    }
  }

  fun commitFinishAndCheck() {
    if (!isRegistered) {
      showLockedDialog = true
      return
    }
    submittedRuns[runScopeKey] = true
    if (isAttemptSaved || activeUserId.isBlank()) return

    val computedEarned =
      variant.questions.sumOf { ClubsDataRepository.scoreQuestion(it, selectedAnswers[it.id].orEmpty()) }
    val computedExact =
      variant.questions.count { ClubsDataRepository.isQuestionExactMatch(it, selectedAnswers[it.id].orEmpty()) }
    val wrongs =
      variant.questions.mapIndexedNotNull { idx, q ->
        val selSet = selectedAnswers[q.id].orEmpty()
        val earned = ClubsDataRepository.scoreQuestion(q, selSet)
        val maxPts = q.points.coerceAtLeast(1)
        if (earned == maxPts) null
        else {
          val correctSet = q.correctIndices.ifEmpty { listOf(q.correctIndex) }
          val selSummary =
            if (selSet.isEmpty()) ""
            else
              selSet.sorted().joinToString("; ") { optIdx ->
                "${'A' + optIdx}) ${q.options.getOrNull(optIdx).orEmpty()}"
              }
          val correctSummary =
            correctSet.sorted().joinToString("; ") { optIdx ->
              "${'A' + optIdx}) ${q.options.getOrNull(optIdx).orEmpty()}"
            }
          val firstSel = selSet.minOrNull() ?: -1
          TestWrongQuestionRecord(
            questionNumber = idx + 1,
            questionText = q.question,
            selectedOptionIndex = firstSel,
            selectedOptionText = if (firstSel >= 0) q.options.getOrNull(firstSel).orEmpty() else "",
            correctOptionIndex = q.correctIndex,
            correctOptionText = q.options.getOrNull(q.correctIndex).orEmpty(),
            selectedSummaryText = selSummary,
            correctSummaryText = correctSummary,
            earnedPoints = earned,
            maxPoints = maxPts,
          )
        }
      }
    val now = System.currentTimeMillis()
    onSaveAttempt(
      TestAttemptRecord(
        id = "attempt_${runScopeKey}_$now",
        userId = activeUserId,
        sectionId = section.id,
        sectionTitleKk = quizTitle.kk,
        sectionTitleRu = quizTitle.ru,
        variantNumber = variant.variantNumber,
        totalQuestions = variant.questions.size,
        answeredCount = answeredCount,
        correctCount = computedExact,
        wrongQuestions = wrongs,
        durationSeconds = elapsedSeconds,
        submittedAtMillis = now,
        earnedScore = computedEarned,
        maxScore = maxPoints,
      )
    )
    isAttemptSaved = true
  }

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

  if (showConfirmFinishDialog) {
    AlertDialog(
      onDismissRequest = { showConfirmFinishDialog = false },
      title = {
        Text(
          text = strings.entFinishIncompleteTitle,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text = strings.entFinishIncompleteMsg(answeredCount, variant.questions.size),
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showConfirmFinishDialog = false
            commitFinishAndCheck()
          },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("ent_confirm_finish_btn"),
        ) {
          Text(strings.entFinishAndCheckBtn)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showConfirmFinishDialog = false },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text(strings.entContinueTestBtn)
        }
      },
    )
  }

  var pendingJumpQuestionIdx by remember { mutableStateOf<Int?>(null) }

  LaunchedEffect(pendingJumpQuestionIdx, questionIndexToListPos) {
    val targetIdx = pendingJumpQuestionIdx ?: return@LaunchedEffect
    val targetPos = questionIndexToListPos[targetIdx]
    if (targetPos != null) {
      pendingJumpQuestionIdx = null
      listState.animateScrollToItem(targetPos)
    }
  }

  Column(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      state = listState,
      modifier = Modifier.fillMaxWidth().weight(1f),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(
        items = rows,
        key = { item ->
          when (item) {
            QuizListItem.Header -> "hdr"
            QuizListItem.StatusOrLockBanner -> "status"
            is QuizListItem.SubjectJumpStrip -> "subj_strip"
            is QuizListItem.SubjectHeader -> "subj_hdr_${item.subjectTitle.kk}"
            is QuizListItem.QuestionRow -> "q_${item.question.id}"
            QuizListItem.NextVariantRow -> "next_var"
          }
        },
      ) { item ->
        when (item) {
          QuizListItem.Header -> {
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
                  text = "${quizTitle.get(language)} • ${strings.entVariantTitle(variant.variantNumber)}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 2,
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

          QuizListItem.StatusOrLockBanner -> {
            if (!isRegistered) {
              RegistrationRequiredLockBanner(
                strings = strings,
                onGoToAuth = onRequireRegistration,
              )
            } else {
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
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text =
                        if (isRevealed) {
                          "${strings.entScorePointsLabel(earnedPoints, maxPoints)} • ${strings.clubsScoreLabel(exactCorrectCount, variant.questions.size)}"
                        } else {
                          strings.entAnswerSheetProgress(answeredCount, variant.questions.size)
                        },
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    if (!isRevealed) {
                      Text(
                        text = strings.entAnsweredCheckPendingNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                      )
                    }
                  }
                  TextButton(
                    onClick = {
                      variant.questions.forEach { selectedAnswers.remove(it.id) }
                      submittedRuns.remove(runScopeKey)
                      isAttemptSaved = false
                      quizRunKey++
                    },
                    modifier =
                      Modifier.minimumInteractiveComponentSize().testTag("ent_reset_quiz_btn"),
                  ) {
                    Icon(
                      Icons.Filled.Refresh,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = strings.clubsResetQuizBtn)
                  }
                }
              }
            }
          }

          is QuizListItem.SubjectJumpStrip -> {
            LazyRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              item {
                FilterChip(
                  selected = selectedSubjectFilter.isEmpty(),
                  onClick = { selectedSubjectFilter = "" },
                  label = { Text(strings.entAllSubjectsChip) },
                  modifier = Modifier.testTag("ent_subject_filter_all"),
                )
              }
              items(item.subjects, key = { it.first }) { (sid, title, count) ->
                FilterChip(
                  selected = selectedSubjectFilter == sid,
                  onClick = {
                    selectedSubjectFilter = if (selectedSubjectFilter == sid) "" else sid
                  },
                  label = { Text("${title.get(language)} ($count)") },
                  modifier = Modifier.testTag("ent_subject_filter_$sid"),
                )
              }
            }
          }

          is QuizListItem.SubjectHeader -> {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = item.subjectTitle.get(language),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text = "${strings.entQuestionsCountShort(item.count)} • ${item.maxPts} б.",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          is QuizListItem.QuestionRow -> {
            EntBankQuestionCard(
              index = item.questionNumber,
              question = item.question,
              selectedOptions = if (isRegistered) selectedAnswers[item.question.id].orEmpty() else emptySet(),
              isRevealed = isRevealed && isRegistered,
              isLocked = !isRegistered,
              strings = strings,
              onToggleOption = { optIdx ->
                if (!isRegistered) {
                  showLockedDialog = true
                } else if (!isRevealed) {
                  if (item.question.isMultipleChoice) {
                    val cur = selectedAnswers[item.question.id].orEmpty().toMutableSet()
                    if (!cur.add(optIdx)) cur.remove(optIdx)
                    if (cur.isEmpty()) selectedAnswers.remove(item.question.id)
                    else selectedAnswers[item.question.id] = cur.toSet()
                  } else {
                    selectedAnswers[item.question.id] = setOf(optIdx)
                  }
                }
              },
            )
          }

          QuizListItem.NextVariantRow -> {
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

    if (isRegistered && variant.questions.isNotEmpty()) {
      EntBottomAnswerSheet(
        variant = variant,
        selectedAnswers = selectedAnswers,
        elapsedSeconds = elapsedSeconds,
        isRevealed = isRevealed,
        isSaved = isAttemptSaved,
        strings = strings,
        onJumpToQuestion = { qIdx ->
          coroutineScope.launch {
            val targetPos = questionIndexToListPos[qIdx]
            if (targetPos != null) {
              listState.animateScrollToItem(targetPos)
            } else {
              pendingJumpQuestionIdx = qIdx
              selectedSubjectFilter = ""
            }
          }
        },
        onFinishAndCheck = {
          if (answeredCount < variant.questions.size) {
            showConfirmFinishDialog = true
          } else {
            commitFinishAndCheck()
          }
        },
      )
    }
  }
}

@Composable
private fun EntBankQuestionCard(
  index: Int,
  question: EntBankQuestion,
  selectedOptions: Set<Int>,
  isRevealed: Boolean,
  isLocked: Boolean,
  strings: AppStrings,
  onToggleOption: (Int) -> Unit,
) {
  val correctSet =
    remember(question) { question.correctIndices.ifEmpty { listOf(question.correctIndex) }.toSet() }
  val earned =
    if (isRevealed) ClubsDataRepository.scoreQuestion(question, selectedOptions) else 0

  ElevatedCard(
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("ent_question_card_${question.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (question.isMultipleChoice || question.points > 1) {
        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f),
          shape = RoundedCornerShape(8.dp),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.entMultiChoiceBadge,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            if (isRevealed) {
              Text(
                text = "• $earned/${question.points}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }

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
        val isSelected = idx in selectedOptions
        val isCorrectOption = idx in correctSet

        val containerColor: Color =
          when {
            isLocked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
            !isRevealed && isSelected -> MaterialTheme.colorScheme.secondaryContainer
            !isRevealed -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            isCorrectOption -> MaterialTheme.colorScheme.primaryContainer
            isSelected -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
          }
        val contentColor: Color =
          when {
            isLocked -> MaterialTheme.colorScheme.onSurfaceVariant
            !isRevealed && isSelected -> MaterialTheme.colorScheme.onSecondaryContainer
            !isRevealed -> MaterialTheme.colorScheme.onSurface
            isCorrectOption -> MaterialTheme.colorScheme.onPrimaryContainer
            isSelected -> MaterialTheme.colorScheme.onErrorContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          }
        val borderStroke =
          when {
            !isRevealed && isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            isRevealed && isCorrectOption -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
            isRevealed && isSelected && !isCorrectOption ->
              BorderStroke(1.dp, MaterialTheme.colorScheme.error)
            else -> null
          }

        Surface(
          onClick = { onToggleOption(idx) },
          color = containerColor,
          border = borderStroke,
          shape = MaterialTheme.shapes.medium,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("ent_option_${question.id}_$idx"),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (!isLocked) {
              val leadingIcon =
                when {
                  isRevealed && isCorrectOption -> Icons.Filled.CheckCircle
                  isRevealed && isSelected -> Icons.Filled.Cancel
                  question.isMultipleChoice && isSelected -> Icons.Filled.CheckBox
                  question.isMultipleChoice -> Icons.Filled.CheckBoxOutlineBlank
                  isSelected -> Icons.Filled.RadioButtonChecked
                  else -> Icons.Filled.RadioButtonUnchecked
                }
              val iconTint =
                when {
                  isRevealed && isCorrectOption -> MaterialTheme.colorScheme.primary
                  isRevealed && isSelected -> MaterialTheme.colorScheme.error
                  isSelected -> MaterialTheme.colorScheme.primary
                  else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
              Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp),
              )
            }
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
            }
          }
        }
      }
    }
  }
}
