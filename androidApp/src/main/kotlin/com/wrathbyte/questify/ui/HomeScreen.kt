package com.wrathbyte.questify.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wrathbyte.questify.Quest
import com.wrathbyte.questify.QuestRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    repository: QuestRepository? = null
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )
    val scope = rememberCoroutineScope()
    var showBottomSheet by remember { mutableStateOf(false) }
    var editingQuest by remember { mutableStateOf<Quest?>(null) }
    var questToDelete by remember { mutableStateOf<Quest?>(null) }

    // Read quests dynamically from database into state
    var quests by remember { mutableStateOf(repository?.getQuests() ?: emptyList()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Active Quests")
                }
            )
        },
        floatingActionButton = {
            SmallFloatingActionButton(
                onClick = {
                    editingQuest = null
                    showBottomSheet = true
                },
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.secondary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add quest"
                )
            }
        },
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = quests,
                key = { it.id }
            ) { quest ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { dismissValue ->
                        if (dismissValue == SwipeToDismissBoxValue.EndToStart) {
                            questToDelete = quest
                        }
                        false
                    }
                )

                SwipeToDismissBox(
                    state = dismissState,
                    enableDismissFromStartToEnd = false,
                    enableDismissFromEndToStart = true,
                    backgroundContent = {
                        val color = when (dismissState.dismissDirection) {
                            SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
                            else -> Color.Transparent
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(color, MaterialTheme.shapes.large)
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete quest",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                ) {
                    QuestCard(
                        quest = quest,
                        onClick = {
                            editingQuest = quest
                            showBottomSheet = true
                        },
                        onToggleComplete = { isCompleted ->
                            repository?.setQuestCompleted(quest.id, isCompleted)
                            quests = repository?.getQuests() ?: emptyList()
                        }
                    )
                }
            }
        }

        questToDelete?.let { target ->
            AlertDialog(
                onDismissRequest = { questToDelete = null },
                title = { Text("Delete Quest?") },
                text = { Text("Are you sure you want to delete \"${target.title}\"?") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            repository?.deleteQuest(target.id)
                            quests = repository?.getQuests() ?: emptyList()
                            questToDelete = null
                        }
                    ) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { questToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (showBottomSheet) {
            ModalBottomSheet(
                onDismissRequest = {
                    showBottomSheet = false
                    editingQuest = null
                },
                sheetState = sheetState,
                modifier = Modifier.fillMaxHeight()
            ) {
                AddQuestCard(
                    initialName = editingQuest?.title ?: "",
                    initialDescription = editingQuest?.description ?: "",
                    onDone = { name, description ->
                        val currentEditing = editingQuest
                        if (currentEditing != null) {
                            repository?.updateQuest(
                                id = currentEditing.id,
                                title = name,
                                description = description.ifBlank { null }
                            )
                        } else {
                            repository?.addQuest(
                                title = name,
                                questID = null,
                                description = description.ifBlank { null }
                            )
                        }

                        quests = repository?.getQuests() ?: emptyList()

                        scope.launch { sheetState.hide() }.invokeOnCompletion {
                            if (!sheetState.isVisible) {
                                showBottomSheet = false
                                editingQuest = null
                            }
                        }
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    HomeScreen()
}
