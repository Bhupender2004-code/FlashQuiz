package com.bhupendra.flashquiz.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bhupendra.flashquiz.R
import com.bhupendra.flashquiz.data.FlashcardRepository
import com.bhupendra.flashquiz.ui.FlashcardEditorState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardEditorSheet(
    editorState: FlashcardEditorState,
    existingCategories: List<String>,
    useDialogLayout: Boolean,
    onQuestionChange: (String) -> Unit,
    onAnswerChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    if (useDialogLayout) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
                    .widthIn(max = 560.dp)
                    .imePadding()
                    .testTag("flashcard_editor_dialog")
            ) {
                FlashcardEditorContent(
                    editorState = editorState,
                    existingCategories = existingCategories,
                    onQuestionChange = onQuestionChange,
                    onAnswerChange = onAnswerChange,
                    onCategoryChange = onCategoryChange,
                    onSave = onSave,
                    onDismiss = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp)
                )
            }
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.testTag("flashcard_editor_sheet")
        ) {
            FlashcardEditorContent(
                editorState = editorState,
                existingCategories = existingCategories,
                onQuestionChange = onQuestionChange,
                onAnswerChange = onAnswerChange,
                onCategoryChange = onCategoryChange,
                onSave = onSave,
                onDismiss = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp)
                    .navigationBarsPadding()
            )
        }
    }
}

@Composable
private fun FlashcardEditorContent(
    editorState: FlashcardEditorState,
    existingCategories: List<String>,
    onQuestionChange: (String) -> Unit,
    onAnswerChange: (String) -> Unit,
    onCategoryChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEditing = editorState.editingCardId != null
    val suggestedCategories = (existingCategories + listOf("HTML & CSS", "JavaScript", "Android", "General"))
        .distinct()

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = stringResource(
                if (isEditing) R.string.edit_flashcard_title else R.string.create_flashcard_title
            ),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface
        )

        val questionLen = editorState.question.trim().length
        OutlinedTextField(
            value = editorState.question,
            onValueChange = onQuestionChange,
            label = { Text(stringResource(R.string.question_label)) },
            placeholder = { Text(stringResource(R.string.question_placeholder)) },
            isError = editorState.questionErrorResId != null ||
                questionLen > FlashcardRepository.MAX_QUESTION_LENGTH,
            supportingText = {
                val errId = editorState.questionErrorResId
                Text(
                    text = if (errId != null) {
                        stringResource(errId)
                    } else {
                        "$questionLen/${FlashcardRepository.MAX_QUESTION_LENGTH}"
                    },
                    color = if (questionLen > FlashcardRepository.MAX_QUESTION_LENGTH && errId == null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next
            ),
            minLines = 2,
            maxLines = 4,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_question_input")
        )

        val answerLen = editorState.answer.trim().length
        OutlinedTextField(
            value = editorState.answer,
            onValueChange = onAnswerChange,
            label = { Text(stringResource(R.string.answer_label)) },
            placeholder = { Text(stringResource(R.string.answer_placeholder)) },
            isError = editorState.answerErrorResId != null ||
                answerLen > FlashcardRepository.MAX_ANSWER_LENGTH,
            supportingText = {
                val errId = editorState.answerErrorResId
                Text(
                    text = if (errId != null) {
                        stringResource(errId)
                    } else {
                        "$answerLen/${FlashcardRepository.MAX_ANSWER_LENGTH}"
                    },
                    color = if (answerLen > FlashcardRepository.MAX_ANSWER_LENGTH && errId == null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences
            ),
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_answer_input")
        )

        val categoryLen = editorState.category.trim().length
        OutlinedTextField(
            value = editorState.category,
            onValueChange = onCategoryChange,
            label = { Text(stringResource(R.string.category_label)) },
            placeholder = { Text(stringResource(R.string.category_placeholder)) },
            isError = editorState.categoryErrorResId != null ||
                categoryLen > FlashcardRepository.MAX_CATEGORY_LENGTH,
            supportingText = {
                val errId = editorState.categoryErrorResId
                if (errId != null) {
                    Text(stringResource(errId))
                } else if (categoryLen > 0) {
                    Text(
                        text = "$categoryLen/${FlashcardRepository.MAX_CATEGORY_LENGTH}",
                        color = if (categoryLen > FlashcardRepository.MAX_CATEGORY_LENGTH) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words
            ),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("editor_category_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestedCategories.forEach { cat ->
                SuggestionChip(
                    onClick = { onCategoryChange(cat) },
                    label = { Text(cat) },
                    modifier = Modifier.testTag("category_chip_$cat")
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !editorState.isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("editor_cancel_button")
            ) {
                Text(stringResource(R.string.cancel))
            }

            Button(
                onClick = onSave,
                enabled = !editorState.isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("editor_save_button")
            ) {
                if (editorState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = stringResource(
                            if (isEditing) R.string.update_flashcard else R.string.save_flashcard
                        )
                    )
                }
            }
        }
    }
}
