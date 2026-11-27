package com.bhupendra.flashquiz.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bhupendra.flashquiz.R
import com.bhupendra.flashquiz.data.local.FlashcardEntity
import com.bhupendra.flashquiz.ui.FlashcardUiState
import com.bhupendra.flashquiz.ui.FlashcardViewModel
import com.bhupendra.flashquiz.ui.components.EmptyStateView
import com.bhupendra.flashquiz.ui.components.ErrorStateView
import com.bhupendra.flashquiz.ui.components.FlashcardItemCard
import com.bhupendra.flashquiz.ui.components.LoadingStateView

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageScreen(
    uiState: FlashcardUiState,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelect: (String) -> Unit,
    onClearFilters: () -> Unit,
    onAddNewFlashcard: () -> Unit,
    onStudyCard: (Long) -> Unit,
    onEditCard: (FlashcardEntity) -> Unit,
    onDeleteCard: (FlashcardEntity) -> Unit,
    onResetSamplesClick: () -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val gridColumns = when {
            maxWidth >= 900.dp -> GridCells.Adaptive(minSize = 320.dp)
            maxWidth >= 600.dp -> GridCells.Fixed(2)
            else -> GridCells.Fixed(1)
        }
        val maxContentWidth = if (maxWidth >= 840.dp) 1080.dp else 800.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxContentWidth)
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.manage_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )

                TextButton(
                    onClick = onResetSamplesClick,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("reset_samples_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.reset_samples))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text(stringResource(R.string.search_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.clear_search)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            val filterCategories = listOf(FlashcardViewModel.ALL_CATEGORIES) + uiState.categories
            androidx.compose.foundation.layout.Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filterCategories.forEach { category ->
                    val selected = uiState.manageCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { onCategorySelect(category) },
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
                        modifier = Modifier.testTag("manage_filter_$category")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val countText = "${uiState.filteredManageCards.size} flashcard" +
                if (uiState.filteredManageCards.size == 1) "" else "s"
            Text(
                text = countText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("manage_card_count")
            )

            Spacer(modifier = Modifier.height(8.dp))

            when {
                uiState.loadError != null -> {
                    ErrorStateView(
                        message = uiState.loadError,
                        onRetry = onRetryLoad,
                        modifier = Modifier.weight(1f)
                    )
                }

                !uiState.isLoaded -> {
                    LoadingStateView(modifier = Modifier.weight(1f))
                }

                uiState.allCards.isEmpty() -> {
                    EmptyStateView(
                        title = stringResource(R.string.empty_deck_title),
                        subtitle = stringResource(R.string.empty_deck_subtitle),
                        primaryActionLabel = stringResource(R.string.add_new_flashcard),
                        onPrimaryAction = onAddNewFlashcard,
                        secondaryActionLabel = stringResource(R.string.reset_samples),
                        onSecondaryAction = onResetSamplesClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                uiState.filteredManageCards.isEmpty() -> {
                    EmptyStateView(
                        title = stringResource(R.string.empty_search_title),
                        subtitle = stringResource(R.string.empty_search_subtitle),
                        primaryActionLabel = stringResource(R.string.clear_filters),
                        onPrimaryAction = onClearFilters,
                        secondaryActionLabel = stringResource(R.string.add_new_flashcard),
                        onSecondaryAction = onAddNewFlashcard,
                        modifier = Modifier.weight(1f)
                    )
                }

                else -> {
                    LazyVerticalGrid(
                        columns = gridColumns,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manage_cards_grid"),
                        contentPadding = PaddingValues(bottom = 88.dp, top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = uiState.filteredManageCards,
                            key = { it.id }
                        ) { card ->
                            FlashcardItemCard(
                                card = card,
                                onStudyClick = { onStudyCard(card.id) },
                                onEditClick = { onEditCard(card) },
                                onDeleteClick = { onDeleteCard(card) }
                            )
                        }

                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}
