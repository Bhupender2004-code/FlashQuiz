package com.bhupendra.flashquiz.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bhupendra.flashquiz.R
import com.bhupendra.flashquiz.data.local.FlashcardEntity
import com.bhupendra.flashquiz.ui.FlashcardUiState
import com.bhupendra.flashquiz.ui.FlashcardViewModel
import com.bhupendra.flashquiz.ui.components.CategoryPill
import com.bhupendra.flashquiz.ui.components.EmptyStateView
import com.bhupendra.flashquiz.ui.components.ErrorStateView
import com.bhupendra.flashquiz.ui.components.LoadingStateView
import com.bhupendra.flashquiz.ui.theme.FlashcardTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LearnScreen(
    uiState: FlashcardUiState,
    onSelectStudyCategory: (String) -> Unit,
    onToggleFlip: () -> Unit,
    onToggleCompleted: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRestartSession: () -> Unit,
    onBackToDashboard: () -> Unit,
    onAddNewFlashcard: () -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isShortViewport = maxHeight < 560.dp
        val cardMinHeight = if (isShortViewport) 210.dp else 280.dp
        val stackNavButtons = maxWidth < 340.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.study_mode_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (uiState.categories.isNotEmpty()) {
                val filterOptions = listOf(FlashcardViewModel.ALL_CATEGORIES) + uiState.categories
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filterOptions.forEach { category ->
                        val selected = uiState.studyCategory == category
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectStudyCategory(category) },
                            label = {
                                Text(
                                    if (category == FlashcardViewModel.ALL_CATEGORIES) {
                                        stringResource(R.string.filter_all)
                                    } else {
                                        category
                                    }
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("study_filter_$category")
                        )
                    }
                }
            }

            when {
                uiState.loadError != null -> {
                    ErrorStateView(
                        message = uiState.loadError,
                        onRetry = onRetryLoad
                    )
                }

                !uiState.isLoaded -> {
                    LoadingStateView()
                }

                uiState.studyDeck.isEmpty() -> {
                    EmptyStateView(
                        title = stringResource(R.string.empty_deck_title),
                        subtitle = stringResource(R.string.empty_deck_subtitle),
                        primaryActionLabel = stringResource(R.string.add_new_flashcard),
                        onPrimaryAction = onAddNewFlashcard,
                        secondaryActionLabel = stringResource(R.string.back_to_dashboard),
                        onSecondaryAction = onBackToDashboard
                    )
                }

                uiState.isSessionCompleted -> {
                    SessionCompleteCard(
                        totalReviewed = uiState.studyDeck.size,
                        onReviewAgain = onRestartSession,
                        onBackToDashboard = onBackToDashboard
                    )
                }

                else -> {
                    val currentCard = uiState.currentStudyCard ?: return@Column
                    val cardPosition = uiState.currentStudyIndex + 1
                    val totalCards = uiState.studyDeck.size
                    val progress = cardPosition.toFloat() / totalCards.toFloat()

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Card $cardPosition of $totalCards",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .align(Alignment.CenterVertically)
                                    .testTag("study_card_counter")
                            )

                            Surface(
                                onClick = onToggleCompleted,
                                shape = RoundedCornerShape(50),
                                color = if (currentCard.completed) {
                                    FlashcardTheme.colors.successContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (currentCard.completed) {
                                        FlashcardTheme.colors.success.copy(alpha = 0.5f)
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    }
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("toggle_completed_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (currentCard.completed) {
                                            Icons.Filled.CheckCircle
                                        } else {
                                            Icons.Outlined.CheckCircle
                                        },
                                        contentDescription = null,
                                        tint = if (currentCard.completed) {
                                            FlashcardTheme.colors.success
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (currentCard.completed) {
                                            stringResource(R.string.completed_status)
                                        } else {
                                            stringResource(R.string.mark_completed)
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (currentCard.completed) {
                                            FlashcardTheme.colors.onSuccessContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round
                        )
                    }

                    AnimatedContent(
                        targetState = currentCard,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        contentKey = { it.id },
                        label = "card_switch"
                    ) { slotCard ->
                        var slotFlipped by remember(slotCard.id) { mutableStateOf(uiState.isCardFlipped) }
                        if (slotCard.id == currentCard.id) {
                            slotFlipped = uiState.isCardFlipped
                        }
                        FlippableFlashcard(
                            card = slotCard,
                            isFlipped = slotFlipped,
                            minHeight = cardMinHeight,
                            onClick = onToggleFlip
                        )
                    }

                    Button(
                        onClick = onToggleFlip,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (uiState.isCardFlipped) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("show_answer_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isCardFlipped) {
                                Icons.Outlined.VisibilityOff
                            } else {
                                Icons.Outlined.Visibility
                            },
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                if (uiState.isCardFlipped) R.string.show_question else R.string.show_answer
                            ),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    val isLastCard = uiState.currentStudyIndex == uiState.studyDeck.lastIndex
                    if (stackNavButtons) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PreviousStudyButton(
                                enabled = uiState.currentStudyIndex > 0,
                                onClick = onPrevious,
                                modifier = Modifier.fillMaxWidth()
                            )
                            NextStudyButton(
                                isLastCard = isLastCard,
                                onClick = onNext,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PreviousStudyButton(
                                enabled = uiState.currentStudyIndex > 0,
                                onClick = onPrevious,
                                modifier = Modifier.weight(1f)
                            )
                            NextStudyButton(
                                isLastCard = isLastCard,
                                onClick = onNext,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviousStudyButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .heightIn(min = 52.dp)
            .testTag("previous_card_button")
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = stringResource(R.string.previous_card))
    }
}

@Composable
private fun NextStudyButton(
    isLastCard: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = modifier
            .heightIn(min = 52.dp)
            .testTag("next_card_button")
    ) {
        Text(
            text = stringResource(
                if (isLastCard) R.string.finish_deck else R.string.next_card
            ),
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlippableFlashcard(
    card: FlashcardEntity,
    isFlipped: Boolean,
    minHeight: Dp,
    onClick: () -> Unit
) {
    val density = LocalDensity.current.density
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "flashcard_flip"
    )
    val showingBack = rotation > 90f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(28.dp))
            .semantics { role = Role.Button }
            .clickable(
                onClickLabel = stringResource(
                    if (showingBack) R.string.show_question else R.string.show_answer
                ),
                onClick = onClick
            )
            .testTag("study_flashcard"),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (showingBack) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        border = BorderStroke(
            width = 1.5.dp,
            color = if (showingBack) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            }
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .graphicsLayer {
                    if (showingBack) {
                        rotationY = 180f
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = if (showingBack) {
                                listOf(
                                    FlashcardTheme.colors.heroEnd,
                                    FlashcardTheme.colors.heroStart
                                )
                            } else {
                                listOf(
                                    FlashcardTheme.colors.heroStart,
                                    FlashcardTheme.colors.heroEnd
                                )
                            }
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight)
                    .padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (showingBack) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    ) {
                        Text(
                            text = stringResource(
                                if (showingBack) R.string.answer_badge else R.string.question_badge
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (showingBack) {
                                MaterialTheme.colorScheme.onSecondary
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    CategoryPill(
                        category = card.category,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                val displayText = if (showingBack) card.answer else card.question
                val textStyle = when {
                    showingBack && displayText.length > 180 -> MaterialTheme.typography.bodyLarge
                    showingBack -> MaterialTheme.typography.titleLarge
                    displayText.length > 140 -> MaterialTheme.typography.titleLarge
                    else -> MaterialTheme.typography.headlineSmall
                }
                Text(
                    text = displayText,
                    style = textStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.TouchApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.tap_card_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionCompleteCard(
    totalReviewed: Int,
    onReviewAgain: () -> Unit,
    onBackToDashboard: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("session_complete_card"),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.linearGradient(
                            listOf(
                                FlashcardTheme.colors.heroStart,
                                FlashcardTheme.colors.heroEnd
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Celebration,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }

            Text(
                text = stringResource(R.string.deck_complete_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.deck_complete_message, totalReviewed),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBackToDashboard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("complete_back_home_button")
                ) {
                    Text(stringResource(R.string.back_to_dashboard))
                }

                Button(
                    onClick = onReviewAgain,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("review_again_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.review_again))
                }
            }
        }
    }
}
