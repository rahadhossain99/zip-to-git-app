package com.zip2git.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zip2git.app.data.GitHubRepo
import com.zip2git.app.ui.theme.*
import com.zip2git.app.viewmodel.RepoVisibilityFilter
import com.zip2git.app.viewmodel.Zip2GitUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoPickerSheet(
    state: Zip2GitUiState,
    onDismiss: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onFilterChanged: (RepoVisibilityFilter) -> Unit,
    onClearSearch: () -> Unit,
    onSelectRepo: (GitHubRepo) -> Unit,
    onSelectDirectUrl: (String) -> Unit,
    onRefreshRepos: () -> Unit,
    onOpenNewRepo: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val keyboardController = LocalSoftwareKeyboardController.current
    val filteredRepos = state.filteredRepos
    val publicCount = state.repos.count { !it.isPrivate }
    val privateCount = state.repos.count { it.isPrivate }
    val selectedRef = state.selectedRepoRef
    val directRef = state.directQueryRepoRef

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceWhite,
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = BorderHairline,
                width = 40.dp,
                height = 4.dp
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "রিপোজিটরি নির্বাচন",
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 17.sp,
                        color = InkDark
                    )
                    Text(
                        text = if (state.isConnected) {
                            "${filteredRepos.size}টি দেখানো হচ্ছে (মোট ${state.repos.size}টি)"
                        } else {
                            "লিংক দিন অথবা সেটিংস থেকে টোকেন যুক্ত করুন"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.isConnected) {
                        IconButton(
                            onClick = onRefreshRepos,
                            enabled = !state.isRefreshingRepos,
                            modifier = Modifier.testTag("repo_picker_refresh_button")
                        ) {
                            if (state.isRefreshingRepos) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = AccentBlue
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "রিফ্রেশ করুন",
                                    tint = AccentBlue
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("repo_picker_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "বন্ধ করুন",
                            tint = InkMuted
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Clean Search Input (Never loses focus!)
            OutlinedTextField(
                value = state.repoSearchQuery,
                onValueChange = onSearchChanged,
                placeholder = {
                    Text(
                        text = "রিপোর নাম খুঁজুন বা GitHub লিংক পেস্ট করুন...",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "সার্চ",
                        tint = AccentBlue,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (state.repoSearchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChanged("") },
                            modifier = Modifier.testTag("repo_search_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "সার্চ মুছুন",
                                tint = InkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        keyboardController?.hide()
                        if (directRef != null && filteredRepos.isEmpty()) {
                            onSelectDirectUrl(state.repoSearchQuery)
                            onDismiss()
                        } else if (filteredRepos.size == 1) {
                            onSelectRepo(filteredRepos.first())
                            onDismiss()
                        }
                    }
                ),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentBlue,
                    unfocusedBorderColor = BorderHairline,
                    focusedContainerColor = SurfaceWhite,
                    unfocusedContainerColor = InputBg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("repo_picker_search_input")
            )

            // Visibility Filter Chips
            if (state.repos.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RepoFilterPill(
                        label = "সবগুলো (${state.repos.size})",
                        selected = state.repoVisibilityFilter == RepoVisibilityFilter.ALL,
                        onClick = { onFilterChanged(RepoVisibilityFilter.ALL) },
                        modifier = Modifier.testTag("repo_filter_all")
                    )
                    RepoFilterPill(
                        label = "Public ($publicCount)",
                        selected = state.repoVisibilityFilter == RepoVisibilityFilter.PUBLIC,
                        onClick = { onFilterChanged(RepoVisibilityFilter.PUBLIC) },
                        modifier = Modifier.testTag("repo_filter_public")
                    )
                    RepoFilterPill(
                        label = "Private ($privateCount)",
                        selected = state.repoVisibilityFilter == RepoVisibilityFilter.PRIVATE,
                        onClick = { onFilterChanged(RepoVisibilityFilter.PRIVATE) },
                        modifier = Modifier.testTag("repo_filter_private")
                    )
                }
            }

            // Direct GitHub URL or owner/repo quick-pick action
            AnimatedVisibility(visible = directRef != null) {
                directRef?.let { ref ->
                    Column {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AccentSoft,
                            border = BorderStroke(1.dp, AccentBlue.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    keyboardController?.hide()
                                    onSelectDirectUrl(state.repoSearchQuery)
                                    onDismiss()
                                }
                                .testTag("repo_direct_url_option")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(AccentBlue.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Link,
                                        contentDescription = null,
                                        tint = AccentBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "সরাসরি এই রিপো সিলেক্ট করুন",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AccentBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${ref.owner}/${ref.repo}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = "সিলেক্ট",
                                    tint = AccentBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Repository List or Clean Empty State
            when {
                !state.isConnected && state.repos.isEmpty() -> {
                    EmptyRepoState(
                        icon = Icons.Outlined.Key,
                        title = "GitHub অ্যাকাউন্ট সংযুক্ত নয়",
                        subtitle = "আপনার সব রিপোজিটরি এখানে দেখতে সেটিংসে গিয়ে টোকেন সেভ করুন, অথবা ওপরে সরাসরি GitHub লিংক পেস্ট করুন।",
                        primaryLabel = "সেটিংসে যান",
                        onPrimaryClick = {
                            onDismiss()
                            onOpenSettings()
                        },
                        secondaryLabel = null,
                        onSecondaryClick = null
                    )
                }

                filteredRepos.isEmpty() -> {
                    EmptyRepoState(
                        icon = Icons.Outlined.SearchOff,
                        title = "কোনো রিপোজিটরি পাওয়া যায়নি",
                        subtitle = if (state.repoSearchQuery.isNotBlank()) {
                            "\"${state.repoSearchQuery.trim()}\" দিয়ে কোনো রিপো মেলেনি। অন্য নামে খুঁজুন বা নতুন রিপো তৈরি করুন।"
                        } else {
                            "এই ফিল্টারে কোনো রিপোজিটরি নেই।"
                        },
                        primaryLabel = "সার্চ ও ফিল্টার মুছুন",
                        onPrimaryClick = onClearSearch,
                        secondaryLabel = "নতুন রিপো তৈরি",
                        onSecondaryClick = {
                            onDismiss()
                            onOpenNewRepo()
                        }
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("repo_picker_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(
                            items = filteredRepos,
                            key = { it.fullName }
                        ) { repo ->
                            val isSelected = selectedRef != null &&
                                repo.fullName.equals("${selectedRef.owner}/${selectedRef.repo}", ignoreCase = true)

                            RepoPickerRow(
                                repo = repo,
                                query = state.repoSearchQuery,
                                isSelected = isSelected,
                                onClick = {
                                    keyboardController?.hide()
                                    onSelectRepo(repo)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RepoFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) AccentBlue else InputBg,
        border = BorderStroke(1.dp, if (selected) AccentBlue else BorderHairline),
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) Color.White else InkMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RepoPickerRow(
    repo: GitHubRepo,
    query: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) AccentSoft else InputBg,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) AccentBlue else BorderHairline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 58.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("repo_item_${repo.name}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isSelected) AccentBlue.copy(alpha = 0.14f)
                        else SurfaceWhite
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (repo.isPrivate) Icons.Outlined.Lock else Icons.Outlined.FolderSpecial,
                    contentDescription = if (repo.isPrivate) "Private" else "Public",
                    tint = if (isSelected) AccentBlue else InkMuted,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = highlightQuery(repo.name, query),
                    style = MaterialTheme.typography.titleSmall,
                    color = InkDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = highlightQuery(repo.fullName, query),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "•",
                        fontSize = 11.sp,
                        color = InkMuted
                    )
                    Text(
                        text = repo.defaultBranch,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = AccentBlue
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (repo.isPrivate) Color(0xFFFFF3E0) else SuccessBg,
                border = BorderStroke(
                    0.8.dp,
                    if (repo.isPrivate) Color(0xFFFFCC80) else SuccessBorder
                )
            ) {
                Text(
                    text = if (repo.isPrivate) "Private" else "Public",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (repo.isPrivate) Color(0xFFB26A00) else SuccessGreen,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }

            if (isSelected) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "সিলেক্টেড",
                    tint = AccentBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyRepoState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryLabel: String?,
    onSecondaryClick: (() -> Unit)?
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(AccentSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AccentBlue,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = InkDark,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onPrimaryClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) {
                Text(primaryLabel, fontSize = 12.5.sp, color = Color.White)
            }
            if (secondaryLabel != null && onSecondaryClick != null) {
                OutlinedButton(
                    onClick = onSecondaryClick,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(secondaryLabel, fontSize = 12.5.sp, color = AccentBlue)
                }
            }
        }
    }
}

private fun highlightQuery(text: String, query: String): AnnotatedString {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return AnnotatedString(text)
    val lowerText = text.lowercase(Locale.ROOT)
    val lowerQuery = trimmed.lowercase(Locale.ROOT)
    val startIndex = lowerText.indexOf(lowerQuery)
    if (startIndex < 0) return AnnotatedString(text)
    val endIndex = (startIndex + trimmed.length).coerceAtMost(text.length)
    return buildAnnotatedString {
        append(text.substring(0, startIndex))
        withStyle(
            SpanStyle(
                color = AccentBlue,
                fontWeight = FontWeight.Bold,
                background = AccentSoft
            )
        ) {
            append(text.substring(startIndex, endIndex))
        }
        append(text.substring(endIndex))
    }
}
