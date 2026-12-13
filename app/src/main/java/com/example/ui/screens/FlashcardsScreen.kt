package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppLanguage
import com.example.model.Flashcard
import com.example.model.FlashcardProgress
import com.example.ui.components.PaperBadge
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MintMist
import com.example.viewmodel.AiTaskState
import com.example.viewmodel.StreamUiState

private const val CARD_FILTER_ALL = 0
private const val CARD_FILTER_REVIEW = 1
private const val CARD_FILTER_MASTERED = 2

@Composable
fun FlashcardsScreen(
    curatedCards: List<Flashcard>,
    customCards: List<Flashcard>,
    progressState: StreamUiState<Map<String, FlashcardProgress>>,
    customCardsState: AiTaskState<List<Flashcard>>,
    onMarkCard: (Flashcard, Boolean) -> Unit,
    onGenerateAiCards: (Int, String) -> Unit,
    onClearAiCardsState: () -> Unit,
    onAskTutorAboutCard: (Flashcard) -> Unit
) {
    val language = LocalAppLanguage.current
    val strings = AppStrings.get(language)

    var selectedPaper by rememberSaveable { mutableIntStateOf(0) }
    var cardFilter by rememberSaveable { mutableIntStateOf(CARD_FILTER_ALL) }
    var shuffleSeed by rememberSaveable { mutableIntStateOf(0) }
    var currentIndex by rememberSaveable { mutableIntStateOf(0) }
    var isFlipped by rememberSaveable { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }

    val progressMap = (progressState as? StreamUiState.Success)?.data.orEmpty()
    val allCards = remember(curatedCards, customCards) { customCards + curatedCards }

    val paperCards = remember(allCards, selectedPaper) {
        when (selectedPaper) {
            1 -> allCards.filter { it.paper == 1 }
            2 -> allCards.filter { it.paper == 2 }
            else -> allCards
        }
    }

    val filteredCards = remember(paperCards, cardFilter, progressMap, shuffleSeed) {
        val list = paperCards.filter { card ->
            val mastered = progressMap[card.id]?.mastered == true
            when (cardFilter) {
                CARD_FILTER_REVIEW -> !mastered
                CARD_FILTER_MASTERED -> mastered
                else -> true
            }
        }
        if (shuffleSeed == 0) list else list.shuffled(kotlin.random.Random(shuffleSeed))
    }

    val masteredCount = remember(paperCards, progressMap) {
        paperCards.count { progressMap[it.id]?.mastered == true }
    }

    val safeIndex = if (filteredCards.isEmpty()) 0 else currentIndex.coerceIn(0, filteredCards.lastIndex)
    val currentCard = filteredCards.getOrNull(safeIndex)

    LaunchedEffect(customCardsState) {
        if (customCardsState is AiTaskState.Success) {
            showAiDialog = false
            cardFilter = CARD_FILTER_ALL
            shuffleSeed = 0
            currentIndex = 0
            isFlipped = false
            onClearAiCardsState()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.flashcardsTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = strings.cardsMasteredCount(masteredCount, paperCards.size),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                shuffleSeed += 1
                                currentIndex = 0
                                isFlipped = false
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("shuffle_cards_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shuffle,
                                contentDescription = strings.shuffleDeck,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        FilledTonalButton(
                            onClick = { showAiDialog = true },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("generate_ai_cards_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.aiDeckButton)
                        }
                    }
                }
            }

            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        listOf(
                            0 to strings.allPapers,
                            1 to strings.paper1Chip,
                            2 to strings.paper2Chip
                        )
                    ) { (paper, label) ->
                        FilterChip(
                            selected = selectedPaper == paper,
                            onClick = {
                                selectedPaper = paper
                                currentIndex = 0
                                isFlipped = false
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

            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        listOf(
                            CARD_FILTER_ALL to strings.statusAll,
                            CARD_FILTER_REVIEW to strings.filterToReview,
                            CARD_FILTER_MASTERED to strings.filterMastered
                        )
                    ) { (filterCode, label) ->
                        FilterChip(
                            selected = cardFilter == filterCode,
                            onClick = {
                                cardFilter = filterCode
                                currentIndex = 0
                                isFlipped = false
                            },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                containerColor = Color.White
                            )
                        )
                    }
                }
            }

            if (paperCards.isNotEmpty()) {
                item {
                    LinearProgressIndicator(
                        progress = { masteredCount.toFloat() / paperCards.size.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }

            if (currentCard == null) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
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
                                imageVector = Icons.Filled.Style,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(42.dp)
                            )
                            Text(
                                text = strings.noCardsInFilter,
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = {
                                    cardFilter = CARD_FILTER_ALL
                                    currentIndex = 0
                                }
                            ) {
                                Text(strings.statusAll)
                            }
                        }
                    }
                }
            } else {
                val isMastered = progressMap[currentCard.id]?.mastered == true

                item {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = if (isFlipped) {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            } else {
                                Color.White
                            }
                        ),
                        border = BorderStroke(
                            width = if (isMastered) 2.dp else 1.dp,
                            color = if (isMastered) EmeraldBright else MaterialTheme.colorScheme.outline
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 310.dp)
                            .clip(MaterialTheme.shapes.large)
                            .clickable { isFlipped = !isFlipped }
                            .testTag("flashcard_flip_surface")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Crisp orange top accent stripe
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .background(
                                        if (isMastered) EmeraldBright else MaterialTheme.colorScheme.primary
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PaperBadge(paper = currentCard.paper)
                                        if (currentCard.aiGenerated) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = strings.aiDeckTag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${safeIndex + 1} / ${filteredCards.size}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                AnimatedContent(
                                    targetState = isFlipped,
                                    label = "flashcard_flip"
                                ) { flipped ->
                                    if (!flipped) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 26.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = currentCard.localizedChapter(language).uppercase(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                )
                                            }
                                            Text(
                                                text = currentCard.localizedTerm(language),
                                                style = MaterialTheme.typography.displaySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Flip,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = strings.tapToReveal,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Text(
                                                text = currentCard.localizedTerm(language),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = currentCard.localizedDefinition(language),
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.surfaceContainer,
                                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Timeline,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Column {
                                                        Text(
                                                            text = strings.diagramCueHeading,
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                                        )
                                                        Text(
                                                            text = currentCard.localizedDiagramCue(language),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MintMist,
                                                border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.4f))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Lightbulb,
                                                        contentDescription = null,
                                                        tint = EmeraldBright,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Column {
                                                        Text(
                                                            text = strings.examTipHeading,
                                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                            color = Color(0xFF0E4933)
                                                        )
                                                        Text(
                                                            text = currentCard.localizedExamTip(language),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = Color(0xFF0E4933)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = strings.tapToFlipFront,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.align(Alignment.End)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(onClick = { onAskTutorAboutCard(currentCard) }) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.explainWithAi)
                                    }
                                    if (isMastered) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MintMist
                                        ) {
                                            Text(
                                                text = strings.masteredBadge,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = EmeraldBright,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Mastery Actions
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onMarkCard(currentCard, false)
                                isFlipped = false
                                if (safeIndex < filteredCards.lastIndex) currentIndex = safeIndex + 1
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("card_review_again_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.reviewAgain)
                        }
                        Button(
                            onClick = {
                                onMarkCard(currentCard, true)
                                isFlipped = false
                                if (safeIndex < filteredCards.lastIndex) currentIndex = safeIndex + 1
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("card_mastered_button"),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.masteredPlusXp)
                        }
                    }
                }

                // Prev / Next Card Arrows
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = {
                                if (safeIndex > 0) {
                                    currentIndex = safeIndex - 1
                                    isFlipped = false
                                }
                            },
                            enabled = safeIndex > 0
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.previousCard)
                        }
                        TextButton(
                            onClick = {
                                if (safeIndex < filteredCards.lastIndex) {
                                    currentIndex = safeIndex + 1
                                    isFlipped = false
                                }
                            },
                            enabled = safeIndex < filteredCards.lastIndex
                        ) {
                            Text(strings.nextCard)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }
        }
    }

    if (showAiDialog) {
        AiFlashcardGeneratorDialog(
            state = customCardsState,
            onDismiss = {
                onClearAiCardsState()
                showAiDialog = false
            },
            onGenerate = onGenerateAiCards
        )
    }
}

@Composable
private fun AiFlashcardGeneratorDialog(
    state: AiTaskState<List<Flashcard>>,
    onDismiss: () -> Unit,
    onGenerate: (Int, String) -> Unit
) {
    val strings = AppStrings.get(LocalAppLanguage.current)
    var topic by remember { mutableStateOf("") }
    var paper by remember { mutableIntStateOf(1) }

    AlertDialog(
        onDismissRequest = { if (state !is AiTaskState.Loading) onDismiss() },
        containerColor = Color.White,
        title = {
            Text(
                text = strings.aiDeckDialogTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.aiDeckDialogDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = paper == 1,
                        onClick = { paper = 1 },
                        label = { Text(strings.paper1Chip) }
                    )
                    FilterChip(
                        selected = paper == 2,
                        onClick = { paper = 2 },
                        label = { Text(strings.paper2Chip) }
                    )
                }
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text(strings.aiDeckTopicHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_deck_topic_input")
                )
                if (state is AiTaskState.Loading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(strings.generatingCards, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (state is AiTaskState.Error) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onGenerate(paper, topic) },
                enabled = state !is AiTaskState.Loading && topic.trim().length >= 2,
                modifier = Modifier.testTag("confirm_generate_deck_button")
            ) {
                Text(strings.generate)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = state !is AiTaskState.Loading
            ) {
                Text(strings.cancel)
            }
        }
    )
}
