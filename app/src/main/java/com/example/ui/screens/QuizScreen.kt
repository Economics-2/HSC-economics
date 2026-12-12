package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppLanguage
import com.example.model.McqProgress
import com.example.model.McqQuestion
import com.example.ui.components.PaperBadge
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralOnContainer
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MintMist
import com.example.viewmodel.StreamUiState

private const val ALL_CHAPTERS_KEY = "__ALL__"

@Composable
fun QuizScreen(
    allMcqs: List<McqQuestion>,
    mcqProgressState: StreamUiState<Map<String, McqProgress>>,
    initialPaperFilter: Int,
    onSelectAnswer: (McqQuestion, Int) -> Unit,
    onAskTutorAboutMcq: (McqQuestion) -> Unit
) {
    val language = LocalAppLanguage.current
    val strings = AppStrings.get(language)

    var selectedPaper by rememberSaveable { mutableIntStateOf(initialPaperFilter) }
    var selectedChapter by rememberSaveable { mutableStateOf(ALL_CHAPTERS_KEY) }
    var unansweredOnly by rememberSaveable { mutableStateOf(false) }
    var currentIndex by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(initialPaperFilter) {
        selectedPaper = initialPaperFilter
        selectedChapter = ALL_CHAPTERS_KEY
        currentIndex = 0
    }

    val progressMap = (mcqProgressState as? StreamUiState.Success)?.data.orEmpty()

    val paperMcqs = remember(allMcqs, selectedPaper) {
        when (selectedPaper) {
            1 -> allMcqs.filter { it.paper == 1 }
            2 -> allMcqs.filter { it.paper == 2 }
            else -> allMcqs
        }
    }

    val chapters = remember(paperMcqs, language) {
        val unique = paperMcqs
            .distinctBy { it.chapter }
            .map { it.chapter to it.localizedChapter(language) }
        listOf(ALL_CHAPTERS_KEY to strings.allChapters) + unique
    }

    val filteredMcqs = remember(paperMcqs, selectedChapter, unansweredOnly, progressMap) {
        paperMcqs.filter { q ->
            val chapterMatch = selectedChapter == ALL_CHAPTERS_KEY || q.chapter == selectedChapter
            val statusMatch = !unansweredOnly || !progressMap.containsKey(q.id)
            chapterMatch && statusMatch
        }
    }

    val safeIndex = if (filteredMcqs.isEmpty()) 0 else currentIndex.coerceIn(0, filteredMcqs.lastIndex)
    val currentQuestion = filteredMcqs.getOrNull(safeIndex)
    val recorded = currentQuestion?.let { progressMap[it.id] }
    var localSelection by remember(currentQuestion?.id) {
        mutableStateOf(recorded?.selectedOption?.toInt())
    }
    LaunchedEffect(recorded?.selectedOption, currentQuestion?.id) {
        if (recorded != null) {
            localSelection = recorded.selectedOption.toInt()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (allMcqs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header & Bank Totals
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.mcqBankTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = strings.mcqBankSummary(
                                progressMap.size,
                                allMcqs.size,
                                progressMap.values.count { it.answeredCorrectly }
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = unansweredOnly,
                        onClick = {
                            unansweredOnly = !unansweredOnly
                            currentIndex = 0
                        },
                        label = { Text(strings.unansweredFilter) },
                        modifier = Modifier.testTag("filter_unanswered_chip")
                    )
                }
            }

            // Paper Selector Chips
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        listOf(
                            0 to strings.all500,
                            1 to strings.paper1Chip250,
                            2 to strings.paper2Chip250
                        )
                    ) { (paperCode, label) ->
                        FilterChip(
                            selected = selectedPaper == paperCode,
                            onClick = {
                                selectedPaper = paperCode
                                selectedChapter = ALL_CHAPTERS_KEY
                                currentIndex = 0
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("paper_filter_$paperCode")
                        )
                    }
                }
            }

            // Chapter Filter Row
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(chapters, key = { it.first }) { (canonicalKey, displayLabel) ->
                        FilterChip(
                            selected = selectedChapter == canonicalKey,
                            onClick = {
                                selectedChapter = canonicalKey
                                currentIndex = 0
                            },
                            label = { Text(displayLabel, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            if (currentQuestion == null) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldBright,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = strings.allAnsweredTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = strings.allAnsweredDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(onClick = { unansweredOnly = false; currentIndex = 0 }) {
                                Text(strings.showAllQuestions)
                            }
                        }
                    }
                }
            } else {
                // Progress strip
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.questionProgress(safeIndex + 1, filteredMcqs.size),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${currentQuestion.id.uppercase()} • ${currentQuestion.localizedDifficulty(language)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (safeIndex + 1).toFloat() / filteredMcqs.size.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }

                // Active Question Card
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PaperBadge(paper = currentQuestion.paper)
                                Text(
                                    text = currentQuestion.localizedChapter(language),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Text(
                                text = currentQuestion.localizedQuestion(language),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            val letters = if (language == com.example.i18n.AppLanguage.BN) {
                                listOf("ক", "খ", "গ", "ঘ")
                            } else {
                                listOf("A", "B", "C", "D")
                            }
                            val hasAnswered = localSelection != null
                            val localizedOpts = currentQuestion.localizedOptions(language)

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                localizedOpts.forEachIndexed { idx, optionText ->
                                    val isChosen = localSelection == idx
                                    val isCorrectOption = idx == currentQuestion.correctIndex

                                    val containerColor = when {
                                        !hasAnswered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                        isCorrectOption -> MintMist
                                        isChosen && !isCorrectOption -> CoralContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    }
                                    val borderColor = when {
                                        !hasAnswered -> MaterialTheme.colorScheme.outlineVariant
                                        isCorrectOption -> EmeraldBright
                                        isChosen && !isCorrectOption -> CoralError
                                        else -> MaterialTheme.colorScheme.outlineVariant
                                    }
                                    val textColor = when {
                                        !hasAnswered -> MaterialTheme.colorScheme.onSurface
                                        isCorrectOption -> Color(0xFF0E4933)
                                        isChosen && !isCorrectOption -> CoralOnContainer
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }

                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = containerColor,
                                        border = BorderStroke(1.5.dp, borderColor),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clickable {
                                                localSelection = idx
                                                onSelectAnswer(currentQuestion, idx)
                                            }
                                            .testTag("mcq_option_$idx")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (hasAnswered && isCorrectOption) EmeraldBright
                                                else if (hasAnswered && isChosen) CoralError
                                                else MaterialTheme.colorScheme.surface,
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    if (hasAnswered && isCorrectOption) {
                                                        Icon(
                                                            imageVector = Icons.Filled.CheckCircle,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    } else if (hasAnswered && isChosen) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Close,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    } else {
                                                        Text(
                                                            text = letters.getOrElse(idx) { "" },
                                                            style = MaterialTheme.typography.labelMedium.copy(
                                                                fontFamily = JetBrainsMonoFontFamily,
                                                                fontWeight = FontWeight.Bold
                                                            ),
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                            }

                                            Text(
                                                text = optionText,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (hasAnswered && (isCorrectOption || isChosen)) FontWeight.SemiBold else FontWeight.Normal
                                                ),
                                                color = textColor,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(visible = localSelection != null) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Lightbulb,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = strings.tutorExplanation,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                        Text(
                                            text = currentQuestion.localizedExplanation(language),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        TextButton(
                                            onClick = { onAskTutorAboutMcq(currentQuestion) },
                                            modifier = Modifier.testTag("ask_tutor_mcq_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.askAiTutorDeeper)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Navigation Controls
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { if (safeIndex > 0) currentIndex = safeIndex - 1 },
                            enabled = safeIndex > 0,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("prev_mcq_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.previous)
                        }
                        Button(
                            onClick = {
                                if (safeIndex < filteredMcqs.lastIndex) {
                                    currentIndex = safeIndex + 1
                                }
                            },
                            enabled = safeIndex < filteredMcqs.lastIndex,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("next_mcq_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(strings.nextQuestion)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
