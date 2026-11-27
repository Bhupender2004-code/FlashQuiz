package com.bhupendra.flashquiz.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bhupendra.flashquiz.R
import com.bhupendra.flashquiz.data.local.FlashcardEntity
import com.bhupendra.flashquiz.ui.FlashcardUiState
import com.bhupendra.flashquiz.ui.components.EmptyStateView
import com.bhupendra.flashquiz.ui.components.ErrorStateView
import com.bhupendra.flashquiz.ui.components.FlashcardItemCard
import com.bhupendra.flashquiz.ui.components.LoadingStateView
import com.bhupendra.flashquiz.ui.components.StatMetricCard
import com.bhupendra.flashquiz.ui.theme.FlashcardTheme

@Composable
fun DashboardScreen(
    uiState: FlashcardUiState,
    onStartLearning: () -> Unit,
    onAddNewFlashcard: () -> Unit,
    onViewAllClick: () -> Unit,
    onStudyCard: (Long) -> Unit,
    onEditCard: (FlashcardEntity) -> Unit,
    onDeleteCard: (FlashcardEntity) -> Unit,
    onRestoreSamples: () -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isExpandedTablet = maxWidth >= 840.dp
        val stackPrimaryActions = maxWidth < 380.dp
        val stackStatsVertically = maxWidth < 340.dp
        val maxContentWidth = if (isExpandedTablet) 1040.dp else 760.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isExpandedTablet) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        DashboardHeroCard(
                            totalCount = uiState.totalCount,
                            completedCount = uiState.completedCount,
                            progressFraction = uiState.progressFraction,
                            modifier = Modifier.weight(1.15f)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DashboardMetricsRow(
                                totalCount = uiState.totalCount,
                                completedCount = uiState.completedCount,
                                stackVertically = false
                            )
                            DashboardActionButtons(
                                onStartLearning = onStartLearning,
                                onAddNewFlashcard = onAddNewFlashcard,
                                stackVertically = false
                            )
                        }
                    }
                }
            } else {
                item {
                    DashboardHeroCard(
                        totalCount = uiState.totalCount,
                        completedCount = uiState.completedCount,
                        progressFraction = uiState.progressFraction
                    )
                }

                item {
                    DashboardMetricsRow(
                        totalCount = uiState.totalCount,
                        completedCount = uiState.completedCount,
                        stackVertically = stackStatsVertically
                    )
                }

                item {
                    DashboardActionButtons(
                        onStartLearning = onStartLearning,
                        onAddNewFlashcard = onAddNewFlashcard,
                        stackVertically = stackPrimaryActions
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.recent_flashcards),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    if (uiState.allCards.isNotEmpty()) {
                        TextButton(
                            onClick = onViewAllClick,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("view_all_button")
                        ) {
                            Text(text = stringResource(R.string.view_all))
                        }
                    }
                }
            }

            when {
                uiState.loadError != null -> {
                    item {
                        ErrorStateView(
                            message = uiState.loadError,
                            onRetry = onRetryLoad
                        )
                    }
                }

                !uiState.isLoaded -> {
                    item {
                        LoadingStateView()
                    }
                }

                uiState.recentCards.isEmpty() -> {
                    item {
                        EmptyStateView(
                            title = stringResource(R.string.empty_deck_title),
                            subtitle = stringResource(R.string.empty_deck_subtitle),
                            primaryActionLabel = stringResource(R.string.add_new_flashcard),
                            onPrimaryAction = onAddNewFlashcard,
                            secondaryActionLabel = stringResource(R.string.reset_samples),
                            onSecondaryAction = onRestoreSamples
                        )
                    }
                }

                isExpandedTablet -> {
                    val rows = uiState.recentCards.chunked(2)
                    items(
                        items = rows,
                        key = { pair -> pair.joinToString("_") { it.id.toString() } }
                    ) { rowCards ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            rowCards.forEach { card ->
                                FlashcardItemCard(
                                    card = card,
                                    onStudyClick = { onStudyCard(card.id) },
                                    onEditClick = { onEditCard(card) },
                                    onDeleteClick = { onDeleteCard(card) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowCards.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                else -> {
                    items(
                        items = uiState.recentCards,
                        key = { it.id }
                    ) { card ->
                        FlashcardItemCard(
                            card = card,
                            onStudyClick = { onStudyCard(card.id) },
                            onEditClick = { onEditCard(card) },
                            onDeleteClick = { onDeleteCard(card) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardMetricsRow(
    totalCount: Int,
    completedCount: Int,
    stackVertically: Boolean
) {
    if (stackVertically) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatMetricCard(
                label = stringResource(R.string.total_flashcards_label),
                value = totalCount.toString(),
                icon = Icons.Rounded.Layers,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("total_count_card")
            )
            StatMetricCard(
                label = stringResource(R.string.completed_flashcards_label),
                value = completedCount.toString(),
                icon = Icons.Filled.CheckCircle,
                containerColor = FlashcardTheme.colors.successContainer,
                accentColor = FlashcardTheme.colors.success,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("completed_count_card")
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatMetricCard(
                label = stringResource(R.string.total_flashcards_label),
                value = totalCount.toString(),
                icon = Icons.Rounded.Layers,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .weight(1f)
                    .testTag("total_count_card")
            )
            StatMetricCard(
                label = stringResource(R.string.completed_flashcards_label),
                value = completedCount.toString(),
                icon = Icons.Filled.CheckCircle,
                containerColor = FlashcardTheme.colors.successContainer,
                accentColor = FlashcardTheme.colors.success,
                modifier = Modifier
                    .weight(1f)
                    .testTag("completed_count_card")
            )
        }
    }
}

@Composable
private fun DashboardActionButtons(
    onStartLearning: () -> Unit,
    onAddNewFlashcard: () -> Unit,
    stackVertically: Boolean
) {
    if (stackVertically) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StartLearningButton(
                onClick = onStartLearning,
                modifier = Modifier.fillMaxWidth()
            )
            AddFlashcardButton(
                onClick = onAddNewFlashcard,
                modifier = Modifier.fillMaxWidth()
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StartLearningButton(
                onClick = onStartLearning,
                modifier = Modifier.weight(1f)
            )
            AddFlashcardButton(
                onClick = onAddNewFlashcard,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StartLearningButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary
        ),
        modifier = modifier
            .heightIn(min = 52.dp)
            .testTag("start_learning_button")
    ) {
        Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.start_learning),
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun AddFlashcardButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        modifier = modifier
            .heightIn(min = 52.dp)
            .testTag("dashboard_add_button")
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.add_new_flashcard),
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun DashboardHeroCard(
    totalCount: Int,
    completedCount: Int,
    progressFraction: Float,
    modifier: Modifier = Modifier
) {
    val percent = (progressFraction * 100).toInt()
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            FlashcardTheme.colors.heroStart,
                            FlashcardTheme.colors.heroEnd
                        )
                    )
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_study),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.16f,
                modifier = Modifier.matchParentSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.2f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(22.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_full_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = stringResource(R.string.welcome_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f)
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                        androidx.compose.foundation.layout.FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.mastery_progress_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                            Text(
                                text = "$completedCount / $totalCount ($percent%)",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.28f),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}
