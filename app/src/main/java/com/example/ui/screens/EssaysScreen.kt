package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppLanguage
import com.example.model.EssayFeedbackResult
import com.example.model.EssayPrompt
import com.example.model.EssaySubmission
import com.example.ui.components.PaperBadge
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MintMist
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.StreamUiState

@Composable
fun EssaysScreen(
    prompts: List<EssayPrompt>,
    submissionsState: StreamUiState<List<EssaySubmission>>,
    essayGradeState: AiTaskState<EssayFeedbackResult>,
    onSubmitEssay: (EssayPrompt, String) -> Unit,
    onClearGradeState: () -> Unit
) {
    val language = LocalAppLanguage.current
    val strings = AppStrings.get(language)

    var selectedPaper by rememberSaveable { mutableIntStateOf(0) }
    val filteredPrompts = remember(prompts, selectedPaper) {
        when (selectedPaper) {
            1 -> prompts.filter { it.paper == 1 }
            2 -> prompts.filter { it.paper == 2 }
            else -> prompts
        }
    }

    var selectedPromptId by rememberSaveable { mutableStateOf(prompts.firstOrNull()?.id.orEmpty()) }
    val activePrompt = remember(filteredPrompts, selectedPromptId) {
        filteredPrompts.firstOrNull { it.id == selectedPromptId } ?: filteredPrompts.firstOrNull()
    }

    var essayDraft by rememberSaveable(activePrompt?.id) { mutableStateOf("") }
    var showRubric by rememberSaveable { mutableStateOf(true) }
    var showOutline by rememberSaveable { mutableStateOf(false) }
    var expandedSubmissionId by rememberSaveable { mutableStateOf<String?>(null) }

    val pastSubmissions = (submissionsState as? StreamUiState.Success)?.data.orEmpty()
    val wordCount = remember(essayDraft) {
        essayDraft.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val remainingChars = (30 - essayDraft.trim().length).coerceAtLeast(0)

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Editorial Header Banner
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column {
                        Image(
                            painter = painterResource(id = R.drawable.img_essay_studio),
                            contentDescription = strings.essayStudioTitle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentScale = ContentScale.Crop
                        )
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = strings.essayStudioTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.essayStudioDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Paper Filter
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        0 to strings.allPrompts,
                        1 to strings.paper1Chip,
                        2 to strings.paper2Chip
                    ).forEach { (paper, label) ->
                        FilterChip(
                            selected = selectedPaper == paper,
                            onClick = {
                                selectedPaper = paper
                                onClearGradeState()
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White
                            )
                        )
                    }
                }
            }

            // Prompt Carousel
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(filteredPrompts, key = { it.id }) { prompt ->
                        val isSelected = prompt.id == activePrompt?.id
                        Card(
                            modifier = Modifier
                                .width(270.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    selectedPromptId = prompt.id
                                    onClearGradeState()
                                },
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) {
                                    MaterialTheme.colorScheme.surfaceContainer
                                } else {
                                    Color.White
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PaperBadge(paper = prompt.paper)
                                    Text(
                                        text = strings.marksLabel(prompt.marks),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = prompt.localizedTitle(language),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 3
                                )
                                Text(
                                    text = prompt.localizedChapter(language),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            if (activePrompt != null) {
                val checklist = activePrompt.localizedRubricChecklist(language)
                // Active Prompt & Writing Area
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PaperBadge(paper = activePrompt.paper)
                            Text(
                                text = activePrompt.localizedTitle(language),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = strings.stimulusPrefix(activePrompt.localizedStimulus(language)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }

                            // Rubric toggle
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showRubric = !showRubric }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.checklistHeader(checklist.size),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = if (showRubric) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = strings.checklistHeader(checklist.size)
                                )
                            }

                            AnimatedVisibility(visible = showRubric) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    checklist.forEach { criterion ->
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(15.dp)
                                            )
                                            Text(
                                                text = criterion,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { showOutline = !showOutline },
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.TipsAndUpdates,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (showOutline) strings.hideOutline else strings.showOutline)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            essayDraft = if (essayDraft.isBlank()) {
                                                strings.essayTemplateText
                                            } else {
                                                "${essayDraft.trimEnd()}\n\n${strings.essayTemplateText}"
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .height(36.dp)
                                            .testTag("insert_essay_template_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.FormatListNumbered,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.insertTemplate, style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (essayDraft.isNotBlank()) {
                                        TextButton(
                                            onClick = { essayDraft = "" },
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier.height(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text(strings.clearDraft, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = showOutline) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = activePrompt.localizedModelOutline(language),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = essayDraft,
                                onValueChange = { essayDraft = it },
                                label = { Text(strings.essayFieldLabel) },
                                placeholder = {
                                    Text(strings.essayFieldPlaceholder)
                                },
                                minLines = 6,
                                maxLines = 12,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("essay_draft_input"),
                                shape = MaterialTheme.shapes.medium
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = strings.wordsCount(wordCount),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (remainingChars > 0) {
                                        Text(
                                            text = strings.minCharsHint(remainingChars),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Button(
                                    onClick = { onSubmitEssay(activePrompt, essayDraft) },
                                    enabled = essayGradeState !is AiTaskState.Loading && remainingChars == 0,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("submit_essay_button"),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    if (essayGradeState is AiTaskState.Loading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(strings.gradingProgress)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(strings.gradeWithAi)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // AI Examiner Result Card
            when (essayGradeState) {
                is AiTaskState.Error -> {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = essayGradeState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
                is AiTaskState.Success -> {
                    item {
                        EssayFeedbackCard(feedback = essayGradeState.data)
                    }
                }
                else -> {}
            }

            // Expandable Saved Essay History
            if (pastSubmissions.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.HistoryEdu,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.pastEssaysHeading(pastSubmissions.size),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                items(pastSubmissions, key = { it.id }) { sub ->
                    val displayTitle = prompts
                        .firstOrNull { it.id == sub.promptId }
                        ?.localizedTitle(language)
                        ?: sub.promptTitle
                    val isExpanded = expandedSubmissionId == sub.id
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable {
                                expandedSubmissionId = if (isExpanded) null else sub.id
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PaperBadge(paper = sub.paper.toInt())
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MintMist
                                    ) {
                                        Text(
                                            text = "${sub.scoreOutOf10}/10",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = EmeraldBright,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = strings.tapToExpand,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = displayTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = sub.feedbackSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (isExpanded) Int.MAX_VALUE else 3
                            )
                            if (!isExpanded) {
                                Text(
                                    text = strings.tapToExpand,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun EssayFeedbackCard(feedback: EssayFeedbackResult) {
    val strings = AppStrings.get(LocalAppLanguage.current)

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.examinerScorecard,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = strings.savedXpHint(feedback.scoreOutOf10 * 5),
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldBright
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${feedback.scoreOutOf10}/10",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            // Sub-scores
            RubricScoreBar(strings.knowledgeTerms, feedback.knowledgeScore, 3)
            RubricScoreBar(strings.analysisDiagrams, feedback.analysisScore, 4)
            RubricScoreBar(strings.criticalEval, feedback.evaluationScore, 3)

            if (feedback.strengths.isNotEmpty()) {
                FeedbackBulletSection(strings.strengthsHeading, feedback.strengths, EmeraldBright)
            }
            if (feedback.missingConcepts.isNotEmpty()) {
                FeedbackBulletSection(strings.missingHeading, feedback.missingConcepts, MaterialTheme.colorScheme.primary)
            }
            if (feedback.improvements.isNotEmpty()) {
                FeedbackBulletSection(strings.improvementsHeading, feedback.improvements, MaterialTheme.colorScheme.onSurface)
            }
            if (feedback.modelParagraph.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = strings.modelParagraphHeading,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = feedback.modelParagraph,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RubricScoreBar(label: String, score: Int, maxScore: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium)
            Text(
                text = "$score / $maxScore",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily)
            )
        }
        LinearProgressIndicator(
            progress = { score.toFloat() / maxScore.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            trackColor = MaterialTheme.colorScheme.primaryContainer
        )
    }
}

@Composable
private fun FeedbackBulletSection(title: String, items: List<String>, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = accent
        )
        items.forEach { bullet ->
            Text(
                text = "• $bullet",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
