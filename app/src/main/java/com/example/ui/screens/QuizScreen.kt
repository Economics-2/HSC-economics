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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.i18n.AppLanguage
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
private const val STATUS_ALL = 0
private const val STATUS_UNANSWERED = 1
private const val STATUS_WRONG = 2

@OptIn(ExperimentalMaterial3Api::class)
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
    var statusFilter by rememberSaveable { mutableIntStateOf(STATUS_ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var currentIndex by rememberSaveable { mutableIntStateOf(0) }
    var showJumpSheet by remember { mutableStateOf(false) }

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

    val filteredMcqs = remember(paperMcqs, selectedChapter, statusFilter, searchQuery, progressMap, language) {
        val qTrim = searchQuery.trim().lowercase()
        paperMcqs.filter { q ->
            val chapterMatch = selectedChapter == ALL_CHAPTERS_KEY || q.chapter == selectedChapter
            val rec = progressMap[q.id]
            val statusMatch = when (statusFilter) {
                STATUS_UNANSWERED -> rec == null
                STATUS_WRONG -> rec != null && !rec.answeredCorrectly
                else -> true
            }
            val searchMatch = if (qTrim.isEmpty()) {
                true
            } else {
                q.id.lowercase().contains(qTrim) ||
                    q.localizedQuestion(language).lowercase().contains(qTrim) ||
                    q.localizedChapter(language).lowercase().contains(qTrim) ||
                    q.question.lowercase().contains(qTrim)
            }
            chapterMatch && statusMatch && searchMatch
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header & Bank Totals
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        currentIndex = 0
                    },
                    placeholder = { Text(strings.searchMcqHint, style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    currentIndex = 0
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = strings.clearDraft
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mcq_search_input")
                )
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
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White
                            ),
                            modifier = Modifier.testTag("paper_filter_$paperCode")
                        )
                    }
                }
            }

            // Status Filter Chips (All / Unanswered / Wrong)
            item {
                val wrongCount = remember(paperMcqs, progressMap) {
                    paperMcqs.count { q -> progressMap[q.id]?.answeredCorrectly == false }
                }
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        listOf(
                            Triple(STATUS_ALL, strings.statusAll, "filter_all_chip"),
                            Triple(STATUS_UNANSWERED, strings.unansweredFilter, "filter_unanswered_chip"),
                            Triple(
                                STATUS_WRONG,
                                if (wrongCount > 0) "${strings.wrongFilter} ($wrongCount)" else strings.wrongFilter,
                                "filter_wrong_chip"
                            )
                        )
                    ) { (code, label, tag) ->
                        FilterChip(
                            selected = statusFilter == code,
                            onClick = {
                                statusFilter = code
                                currentIndex = 0
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                containerColor = Color.White
                            ),
                            modifier = Modifier.testTag(tag)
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
                            label = { Text(displayLabel, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                containerColor = Color.White
                            )
                        )
                    }
                }
            }

            if (currentQuestion == null) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                tint = MaterialTheme.colorScheme.primary,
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
                            Button(
                                onClick = {
                                    statusFilter = STATUS_ALL
                                    searchQuery = ""
                                    selectedChapter = ALL_CHAPTERS_KEY
                                    currentIndex = 0
                                }
                            ) {
                                Text(strings.showAllQuestions)
                            }
                        }
                    }
                }
            } else {
                // Progress strip + Jump Grid Button
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.questionProgress(safeIndex + 1, filteredMcqs.size),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${currentQuestion.id.uppercase()} • ${currentQuestion.localizedDifficulty(language)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { showJumpSheet = true }
                                        .testTag("jump_question_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.GridView,
                                            contentDescription = strings.jumpToQuestion,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = strings.jumpToQuestion,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { (safeIndex + 1).toFloat() / filteredMcqs.size.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            trackColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    }
                }

                // Active Question Card
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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

                            val letters = if (language == AppLanguage.BN) {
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
                                        !hasAnswered -> Color.White
                                        isCorrectOption -> MintMist
                                        isChosen && !isCorrectOption -> CoralContainer
                                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                                    }
                                    val borderColor = when {
                                        !hasAnswered -> MaterialTheme.colorScheme.outline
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
                                        border = BorderStroke(
                                            width = if (hasAnswered && (isCorrectOption || isChosen)) 2.dp else 1.dp,
                                            color = borderColor
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 54.dp)
                                            .clip(MaterialTheme.shapes.medium)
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
                                                else MaterialTheme.colorScheme.primaryContainer,
                                                modifier = Modifier.size(32.dp)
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
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = strings.tutorExplanation,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Text(
                                            text = currentQuestion.localizedExplanation(language),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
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
                                            if (safeIndex < filteredMcqs.lastIndex) {
                                                TextButton(
                                                    onClick = { currentIndex = safeIndex + 1 }
                                                ) {
                                                    Text(strings.nextQuestion)
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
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

                // Navigation Controls
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { if (safeIndex > 0) currentIndex = safeIndex - 1 },
                            enabled = safeIndex > 0,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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

    if (showJumpSheet && filteredMcqs.isNotEmpty()) {
        ModalBottomSheet(
            onDismissRequest = { showJumpSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.jumpGridTitle} (${filteredMcqs.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = { showJumpSheet = false },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = strings.cancel)
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 52.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(filteredMcqs, key = { _, q -> q.id }) { idx, q ->
                        val isCurrent = idx == safeIndex
                        val rec = progressMap[q.id]
                        val bg = when {
                            isCurrent -> MaterialTheme.colorScheme.primary
                            rec?.answeredCorrectly == true -> MintMist
                            rec?.answeredCorrectly == false -> CoralContainer
                            else -> Color.White
                        }
                        val fg = when {
                            isCurrent -> Color.White
                            rec?.answeredCorrectly == true -> EmeraldBright
                            rec?.answeredCorrectly == false -> CoralError
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val border = when {
                            isCurrent -> MaterialTheme.colorScheme.primary
                            rec?.answeredCorrectly == true -> EmeraldBright
                            rec?.answeredCorrectly == false -> CoralError
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bg,
                            border = BorderStroke(1.dp, border),
                            modifier = Modifier
                                .height(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    currentIndex = idx
                                    showJumpSheet = false
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = fg
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
