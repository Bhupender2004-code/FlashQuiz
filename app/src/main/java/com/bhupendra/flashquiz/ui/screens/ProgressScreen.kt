package com.bhupendra.flashquiz.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bhupendra.flashquiz.R
import com.bhupendra.flashquiz.data.local.FlashcardEntity
import com.bhupendra.flashquiz.ui.CategoryProgress
import com.bhupendra.flashquiz.ui.FlashcardUiState
import com.bhupendra.flashquiz.ui.components.CategoryPill
import com.bhupendra.flashquiz.ui.components.EmptyStateView
import com.bhupendra.flashquiz.ui.components.ErrorStateView
import com.bhupendra.flashquiz.ui.components.LoadingStateView
import com.bhupendra.flashquiz.ui.components.StatMetricCard
import com.bhupendra.flashquiz.ui.theme.FlashcardTheme

@Composable
fun ProgressScreen(
    uiState: FlashcardUiState,
    onPracticeCategory: (String) -> Unit,
    onStudyCard: (Long) -> Unit,
    onToggleCardCompleted: (FlashcardEntity) -> Unit,
    onStartLearning: () -> Unit,
    onAddNewFlashcard: () -> Unit,
    onRestoreSamples: () -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val availableWidth = maxWidth
        val isTwoColumnCategories = availableWidth >= 720.dp
        val maxContentWidth = if (availableWidth >= 840.dp) 980.dp else 760.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.progress_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.progress_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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

                uiState.totalCount == 0 -> {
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

                else -> {
                    item {
                        OverallMasteryCard(
                            totalCount = uiState.totalCount,
                            completedCount = uiState.completedCount,
                            progressFraction = uiState.progressFraction,
                            stackVertically = availableWidth < 360.dp
                        )
                    }

                    item {
                        AdaptiveProgressMetrics(
                            completedCount = uiState.completedCount,
                            remainingCount = uiState.remainingCount,
                            categoryCount = uiState.categories.size,
                            availableWidth = availableWidth
                        )
                    }

                    item {
                        Text(
                            text = stringResource(R.string.progress_by_category),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (isTwoColumnCategories) {
                        val rows = uiState.categoryProgress.chunked(2)
                        items(
                            items = rows,
                            key = { pair -> pair.joinToString("_") { "cat_${it.category}" } }
                        ) { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                rowItems.forEach { categoryStats ->
                                    CategoryProgressCard(
                                        stats = categoryStats,
                                        onPracticeClick = { onPracticeCategory(categoryStats.category) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(
                            items = uiState.categoryProgress,
                            key = { "cat_${it.category}" }
                        ) { categoryStats ->
                            CategoryProgressCard(
                                stats = categoryStats,
                                onPracticeClick = { onPracticeCategory(categoryStats.category) }
                            )
                        }
                    }

                    if (uiState.pendingReviewCards.isEmpty()) {
                        item {
                            AllMasteredCard(
                                onReviewAgain = onStartLearning,
                                onAddNewFlashcard = onAddNewFlashcard
                            )
                        }
                    } else {
                        item {
                            Text(
                                text = stringResource(R.string.progress_needs_review),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        items(
                            items = uiState.pendingReviewCards,
                            key = { "review_${it.id}" }
                        ) { card ->
                            NeedsReviewCard(
                                card = card,
                                onStudyClick = { onStudyCard(card.id) },
                                onMarkDoneClick = { onToggleCardCompleted(card) }
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AdaptiveProgressMetrics(
    completedCount: Int,
    remainingCount: Int,
    categoryCount: Int,
    availableWidth: androidx.compose.ui.unit.Dp
) {
    when {
        availableWidth < 400.dp -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CompletedMetricCard(completedCount, Modifier.fillMaxWidth())
                RemainingMetricCard(remainingCount, Modifier.fillMaxWidth())
                CategoriesMetricCard(categoryCount, Modifier.fillMaxWidth())
            }
        }

        availableWidth < 680.dp -> {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompletedMetricCard(completedCount, Modifier.weight(1f))
                    RemainingMetricCard(remainingCount, Modifier.weight(1f))
                }
                CategoriesMetricCard(categoryCount, Modifier.fillMaxWidth())
            }
        }

        else -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompletedMetricCard(completedCount, Modifier.weight(1f))
                RemainingMetricCard(remainingCount, Modifier.weight(1f))
                CategoriesMetricCard(categoryCount, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun CompletedMetricCard(count: Int, modifier: Modifier) {
    StatMetricCard(
        label = stringResource(R.string.completed_flashcards_label),
        value = count.toString(),
        icon = Icons.Filled.CheckCircle,
        containerColor = FlashcardTheme.colors.successContainer,
        accentColor = FlashcardTheme.colors.success,
        modifier = modifier.testTag("progress_completed_stat")
    )
}

@Composable
private fun RemainingMetricCard(count: Int, modifier: Modifier) {
    StatMetricCard(
        label = stringResource(R.string.progress_remaining_label),
        value = count.toString(),
        icon = Icons.Outlined.PendingActions,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        accentColor = MaterialTheme.colorScheme.secondary,
        modifier = modifier.testTag("progress_remaining_stat")
    )
}

@Composable
private fun CategoriesMetricCard(count: Int, modifier: Modifier) {
    StatMetricCard(
        label = stringResource(R.string.progress_categories_label),
        value = count.toString(),
        icon = Icons.Rounded.Category,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        accentColor = MaterialTheme.colorScheme.primary,
        modifier = modifier.testTag("progress_categories_stat")
    )
}

@Composable
private fun OverallMasteryCard(
    totalCount: Int,
    completedCount: Int,
    progressFraction: Float,
    stackVertically: Boolean
) {
    val animatedFraction by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "mastery_ring"
    )
    val percent = (progressFraction * 100).toInt()
    val statusResId = when {
        percent >= 100 -> R.string.progress_status_complete
        percent >= 65 -> R.string.progress_status_nearly
        percent >= 25 -> R.string.progress_status_momentum
        else -> R.string.progress_status_start
    }
    val ringDescription = stringResource(R.string.progress_ring_description, percent)

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("progress_overall_card")
    ) {
        val ringContent: @Composable () -> Unit = {
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            val sweepColors = listOf(
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.secondary,
                FlashcardTheme.colors.success
            )

            Box(
                modifier = Modifier
                    .size(104.dp)
                    .semantics { contentDescription = ringDescription },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 11.dp.toPx()
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    if (animatedFraction > 0f) {
                        drawArc(
                            brush = Brush.sweepGradient(sweepColors),
                            startAngle = -90f,
                            sweepAngle = animatedFraction * 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                }

                Text(
                    text = "$percent%",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        val summaryContent: @Composable (Modifier) -> Unit = { mod ->
            Column(
                modifier = mod,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = if (stackVertically) Alignment.CenterHorizontally else Alignment.Start
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (percent >= 100) {
                        FlashcardTheme.colors.successContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Text(
                        text = stringResource(statusResId),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (percent >= 100) {
                            FlashcardTheme.colors.onSuccessContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.progress_overall_mastery),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = if (stackVertically) TextAlign.Center else TextAlign.Start
                )

                Text(
                    text = stringResource(R.string.progress_cards_mastered, completedCount, totalCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = if (stackVertically) TextAlign.Center else TextAlign.Start
                )
            }
        }

        if (stackVertically) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ringContent()
                summaryContent(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                ringContent()
                summaryContent(Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryProgressCard(
    stats: CategoryProgress,
    onPracticeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = stats.fraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cat_progress_${stats.category}"
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("category_progress_card_${stats.category}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    CategoryPill(
                        category = stats.category,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "${stats.completedCount}/${stats.totalCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalButton(
                    onClick = onPracticeClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("practice_category_button_${stats.category}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.progress_practice_category),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (stats.percent == 100) {
                        FlashcardTheme.colors.success
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = "${stats.percent}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (stats.percent == 100) {
                        FlashcardTheme.colors.success
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }
        }
    }
}

@Composable
private fun NeedsReviewCard(
    card: FlashcardEntity,
    onStudyClick: () -> Unit,
    onMarkDoneClick: () -> Unit
) {
    Card(
        onClick = onStudyClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("needs_review_card_${card.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CategoryPill(
                    category = card.category,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = card.question,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onMarkDoneClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("mark_done_progress_${card.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = stringResource(R.string.mark_completed),
                    tint = FlashcardTheme.colors.success
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AllMasteredCard(
    onReviewAgain: () -> Unit,
    onAddNewFlashcard: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = FlashcardTheme.colors.successContainer.copy(alpha = 0.65f)
        ),
        border = BorderStroke(1.dp, FlashcardTheme.colors.success.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("all_mastered_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(FlashcardTheme.colors.success),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = FlashcardTheme.colors.onSuccess,
                    modifier = Modifier.size(28.dp)
                )
            }
            Text(
                text = stringResource(R.string.progress_all_mastered_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.progress_all_mastered_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onReviewAgain,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("progress_review_again_button")
                ) {
                    Text(stringResource(R.string.review_again))
                }
                Button(
                    onClick = onAddNewFlashcard,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("progress_add_flashcard_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.add_new_flashcard))
                }
            }
        }
    }
}
