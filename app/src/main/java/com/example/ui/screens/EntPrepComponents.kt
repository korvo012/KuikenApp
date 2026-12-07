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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import com.example.ui.AppStrings

@Composable
internal fun EntPrepSectionsContent(
  language: AppLanguage,
  strings: AppStrings,
) {
  val context = LocalContext.current
  var sections by remember { mutableStateOf<List<EntBankSection>>(emptyList()) }
  var isLoading by remember { mutableStateOf(true) }
  var selectedSectionId by rememberSaveable { mutableStateOf<String?>(null) }
  var selectedVariantNumber by rememberSaveable { mutableStateOf<Int?>(null) }
  val selectedAnswers = remember { mutableStateMapOf<String, Int>() }

  LaunchedEffect(Unit) {
    sections = ClubsDataRepository.loadEntBank(context)
    isLoading = false
  }

  val activeSection = remember(sections, selectedSectionId) {
    sections.firstOrNull { it.id == selectedSectionId }
  }
  val activeVariant = remember(activeSection, selectedVariantNumber) {
    activeSection?.variants?.firstOrNull { it.variantNumber == selectedVariantNumber }
  }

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
        language = language,
        strings = strings,
        onBack = { selectedVariantNumber = null },
        onNextVariant = { nextNum -> selectedVariantNumber = nextNum },
      )
    }
    activeSection != null -> {
      BackHandler { selectedSectionId = null }
      EntVariantsGridView(
        section = activeSection,
        selectedAnswers = selectedAnswers,
        language = language,
        strings = strings,
        onBack = { selectedSectionId = null },
        onSelectVariant = { num -> selectedVariantNumber = num },
      )
    }
    else -> {
      EntSubjectSectionsListView(
        sections = sections,
        language = language,
        strings = strings,
        onSelectSection = { sid ->
          selectedSectionId = sid
          selectedVariantNumber = null
        },
      )
    }
  }
}

@Composable
private fun EntSubjectSectionsListView(
  sections: List<EntBankSection>,
  language: AppLanguage,
  strings: AppStrings,
  onSelectSection: (String) -> Unit,
) {
  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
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
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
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
  language: AppLanguage,
  strings: AppStrings,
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
              Text(
                text = strings.entVariantTitle(variant.variantNumber),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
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
  language: AppLanguage,
  strings: AppStrings,
  onBack: () -> Unit,
  onNextVariant: (Int) -> Unit,
) {
  val correctCount by
    remember(variant) {
      derivedStateOf { variant.questions.count { selectedAnswers[it.id] == it.correctIndex } }
    }
  val hasNextVariant =
    remember(section, variant.variantNumber) {
      section.variants.any { it.variantNumber == variant.variantNumber + 1 }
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
            text = strings.entQuestionsCountShort(variant.questions.size),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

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
            onClick = { variant.questions.forEach { selectedAnswers.remove(it.id) } },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = strings.clubsResetQuizBtn)
          }
        }
      }
    }

    itemsIndexed(variant.questions, key = { _, q -> q.id }) { idx, q ->
      EntBankQuestionCard(
        index = idx + 1,
        question = q,
        selectedOption = selectedAnswers[q.id],
        onSelectOption = { optIdx ->
          if (!selectedAnswers.containsKey(q.id)) {
            selectedAnswers[q.id] = optIdx
          }
        },
      )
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
      Text(
        text = "$index. ${question.question}",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )

      question.options.forEachIndexed { idx, opt ->
        val answered = selectedOption != null
        val isSelected = selectedOption == idx
        val isCorrect = idx == question.correctIndex

        val containerColor: Color =
          when {
            !answered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            isCorrect -> MaterialTheme.colorScheme.primaryContainer
            isSelected -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
          }
        val contentColor: Color =
          when {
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
            if (answered && isCorrect) {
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
