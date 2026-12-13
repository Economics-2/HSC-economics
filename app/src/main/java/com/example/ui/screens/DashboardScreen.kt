package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppLanguage
import com.example.model.LeaderboardEntry
import com.example.model.UserProgressStats
import com.example.ui.components.MonoStatPill
import com.example.ui.components.PaperMasteryCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OrangeDeep
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.OrangeVibrant
import com.example.viewmodel.StreamUiState

@Composable
fun DashboardScreen(
    displayName: String,
    currentUserId: String,
    statsState: StreamUiState<UserProgressStats?>,
    leaderboardState: StreamUiState<List<LeaderboardEntry>>,
    totalFlashcardsCount: Int,
    onOpenQuizPaper: (Int) -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenEssays: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenTutor: () -> Unit
) {
    val strings = AppStrings.get(LocalAppLanguage.current)

    val stats = (statsState as? StreamUiState.Success)?.data
    val p1Attempted = (stats?.paper1Attempted ?: 0L).toInt()
    val p1Correct = (stats?.paper1Correct ?: 0L).toInt()
    val p2Attempted = (stats?.paper2Attempted ?: 0L).toInt()
    val p2Correct = (stats?.paper2Correct ?: 0L).toInt()
    val totalAttempted = p1Attempted + p2Attempted
    val totalCorrect = p1Correct + p2Correct
    val totalXp = stats?.totalXp ?: 0L
    val masteredCards = (stats?.flashcardsMastered ?: 0L).toInt()
    val essaysCount = (stats?.essaysCompleted ?: 0L).toInt()

    val leaderboardList = (leaderboardState as? StreamUiState.Success)?.data.orEmpty()
    val myRankIndex = leaderboardList.indexOfFirst { it.userId == currentUserId }
    val rankLabel = if (myRankIndex >= 0) "#${myRankIndex + 1}" else "--"

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Crisp White & Vibrant Orange Editorial Hero Card
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(OrangePrimary, OrangeDeep)
                                )
                            )
                            .drawBehind {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.08f),
                                    radius = size.width * 0.42f,
                                    center = Offset(size.width * 0.92f, size.height * 0.25f)
                                )
                                drawCircle(
                                    color = OrangeVibrant.copy(alpha = 0.25f),
                                    radius = size.width * 0.24f,
                                    center = Offset(size.width * 0.08f, size.height * 0.92f)
                                )
                            }
                    ) {
                        Box {
                            Image(
                                painter = painterResource(id = R.drawable.img_econ_hero),
                                contentDescription = strings.bankProgressTitle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(145.dp),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(145.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                OrangeDeep.copy(alpha = 0.22f),
                                                OrangePrimary.copy(alpha = 0.78f)
                                            )
                                        )
                                    )
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = strings.rankChip(totalXp, rankLabel),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = OrangePrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = strings.welcomeBack(displayName),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = strings.heroBannerDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.92f)
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strings.bankProgressTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                    Text(
                                        text = "$totalAttempted / 500",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (totalAttempted / 500f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(999.dp)),
                                    color = Color.White,
                                    trackColor = Color.White.copy(alpha = 0.28f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MonoStatPill(
                                    value = "$totalCorrect",
                                    label = strings.statCorrectMcqs,
                                    containerColor = Color.White.copy(alpha = 0.18f),
                                    contentColor = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                MonoStatPill(
                                    value = "$masteredCards/$totalFlashcardsCount",
                                    label = strings.statCardsMastered,
                                    containerColor = Color.White.copy(alpha = 0.18f),
                                    contentColor = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                MonoStatPill(
                                    value = "$essaysCount",
                                    label = strings.statEssaysGraded,
                                    containerColor = Color.White.copy(alpha = 0.18f),
                                    contentColor = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Button(
                                onClick = { onOpenQuizPaper(0) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = OrangePrimary
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("hero_continue_mcq_button")
                            ) {
                                Text(
                                    text = strings.continueStudying,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 1st Paper & 2nd Paper Mastery Section
            item {
                Text(
                    text = strings.paperProgressHeading,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    if (maxWidth >= 600.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PaperMasteryCard(
                                paper = 1,
                                title = strings.paper1Title,
                                subtitle = strings.paper1Subtitle,
                                correct = p1Correct,
                                attempted = p1Attempted,
                                totalQuestions = 250,
                                onPracticeClick = { onOpenQuizPaper(1) },
                                modifier = Modifier.weight(1f)
                            )
                            PaperMasteryCard(
                                paper = 2,
                                title = strings.paper2Title,
                                subtitle = strings.paper2Subtitle,
                                correct = p2Correct,
                                attempted = p2Attempted,
                                totalQuestions = 250,
                                onPracticeClick = { onOpenQuizPaper(2) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PaperMasteryCard(
                                paper = 1,
                                title = strings.paper1Title,
                                subtitle = strings.paper1Subtitle,
                                correct = p1Correct,
                                attempted = p1Attempted,
                                totalQuestions = 250,
                                onPracticeClick = { onOpenQuizPaper(1) }
                            )
                            PaperMasteryCard(
                                paper = 2,
                                title = strings.paper2Title,
                                subtitle = strings.paper2Subtitle,
                                correct = p2Correct,
                                attempted = p2Attempted,
                                totalQuestions = 250,
                                onPracticeClick = { onOpenQuizPaper(2) }
                            )
                        }
                    }
                }
            }

            // Study Toolkit Grid
            item {
                Text(
                    text = strings.studyStudiosHeading,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioShortcutCard(
                            icon = Icons.Filled.Style,
                            title = strings.studioCardsTitle,
                            subtitle = strings.studioCardsSub,
                            onClick = onOpenFlashcards,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_flashcards")
                        )
                        StudioShortcutCard(
                            icon = Icons.Filled.EditNote,
                            title = strings.studioEssaysTitle,
                            subtitle = strings.studioEssaysSub,
                            onClick = onOpenEssays,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_essays")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioShortcutCard(
                            icon = Icons.Filled.AutoAwesome,
                            title = strings.studioTutorTitle,
                            subtitle = strings.studioTutorSub,
                            onClick = onOpenTutor,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_tutor")
                        )
                        StudioShortcutCard(
                            icon = Icons.Filled.EmojiEvents,
                            title = strings.studioRanksTitle,
                            subtitle = strings.studioRanksSub,
                            onClick = onOpenLeaderboard,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_leaderboard")
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(onClick = { onOpenQuizPaper(0) })
                        .testTag("daily_sprint_card")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Quiz,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.challengeTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = strings.challengeSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun StudioShortcutCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
