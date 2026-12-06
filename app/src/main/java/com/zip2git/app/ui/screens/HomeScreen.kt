package com.zip2git.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zip2git.app.data.ZipProcessor
import com.zip2git.app.ui.components.HeroBanner
import com.zip2git.app.ui.theme.*
import com.zip2git.app.viewmodel.Zip2GitUiState

@Composable
fun HomeScreen(
    state: Zip2GitUiState,
    onPickZip: () -> Unit,
    onPickSingleFile: () -> Unit,
    onRepoSearchChanged: (String) -> Unit,
    onSelectRepo: (com.zip2git.app.data.GitHubRepo) -> Unit,
    onBranchChanged: (String) -> Unit,
    onCommitChanged: (String) -> Unit,
    onToggleAutoReadme: () -> Unit,
    onToggleStripRoot: () -> Unit,
    onPush: () -> Unit,
    onOpenNewRepo: () -> Unit,
    onCopyCdn: () -> Unit,
    onOpenGuide: () -> Unit,
    onReset: () -> Unit,
    onOpenRepoExternal: (String) -> Unit
) {
    var repoDropdownExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCanvas)
            .verticalScroll(rememberScrollState())
    ) {
        HeroBanner(state)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // CARD 1: Searchable Repository Selector (Search + Select in ONE clean card!)
            MinimalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("রিপোজিটরি সিলেক্ট ও সার্চ", style = MaterialTheme.typography.titleMedium, color = InkDark)
                    Text(
                        text = if (state.isConnected) "${state.repos.size}টি রিপো" else "টোকেন প্রয়োজন",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.isConnected) SuccessGreen else InkMuted
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Searchable Dropdown + Direct URL Box
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = state.repoSearchQuery,
                        onValueChange = {
                            onRepoSearchChanged(it)
                            if (state.repos.isNotEmpty()) repoDropdownExpanded = true
                        },
                        placeholder = {
                            Text(
                                "রিপো খুঁজুন বা GitHub লিংক পেস্ট করুন...",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = InkMuted, modifier = Modifier.size(20.dp))
                        },
                        trailingIcon = {
                            if (state.repos.isNotEmpty()) {
                                IconButton(onClick = { repoDropdownExpanded = !repoDropdownExpanded }) {
                                    Icon(
                                        if (repoDropdownExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = InkDark
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentBlue,
                            unfocusedBorderColor = BorderHairline,
                            focusedContainerColor = SurfaceWhite,
                            unfocusedContainerColor = InputBg
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    DropdownMenu(
                        expanded = repoDropdownExpanded && state.filteredRepos.isNotEmpty(),
                        onDismissRequest = { repoDropdownExpanded = false },
                        modifier = Modifier
                            .background(SurfaceWhite)
                            .heightIn(max = 240.dp)
                    ) {
                        state.filteredRepos.take(25).forEach { repo ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(repo.name, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = InkDark)
                                        Text(
                                            "${repo.fullName} • ${if (repo.isPrivate) "Private" else "Public"}",
                                            fontSize = 11.5.sp,
                                            color = InkMuted
                                        )
                                    }
                                },
                                onClick = {
                                    onSelectRepo(repo)
                                    repoDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.branch,
                        onValueChange = onBranchChanged,
                        label = { Text("ব্রাঞ্চ", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentBlue,
                            unfocusedBorderColor = BorderHairline,
                            focusedContainerColor = SurfaceWhite,
                            unfocusedContainerColor = InputBg
                        ),
                        modifier = Modifier.weight(0.36f)
                    )
                    OutlinedTextField(
                        value = state.commitMessage,
                        onValueChange = onCommitChanged,
                        label = { Text("কমিট মেসেজ", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentBlue,
                            unfocusedBorderColor = BorderHairline,
                            focusedContainerColor = SurfaceWhite,
                            unfocusedContainerColor = InputBg
                        ),
                        modifier = Modifier.weight(0.64f)
                    )
                }
            }

            // CARD 2: Single Clean ZIP Picker & Push Card (No duplicate push/upload buttons!)
            MinimalCard {
                val includedCount = state.files.count { it.included }
                val totalBytes = state.files.filter { it.included }.sumOf { it.sizeBytes }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ZIP ফাইল ও পুশ", style = MaterialTheme.typography.titleMedium, color = InkDark)
                    Text(
                        text = if (includedCount > 0) "$includedCount ফাইল (${ZipProcessor.formatBytes(totalBytes)})" else "সিলেক্ট করা হয়নি",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (includedCount > 0) SuccessGreen else InkMuted
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Side-by-side ZIP Upload & Single-File Update
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AccentSoft.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, AccentBlue.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onPickZip() }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Outlined.FolderZip, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.height(4.dp))
                            Text("ZIP ফাইল বাছুন", style = MaterialTheme.typography.titleSmall, color = InkDark, maxLines = 1)
                            Text("সম্পূর্ণ প্রজেক্ট", fontSize = 11.sp, color = InkMuted)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = InputBg,
                        border = BorderStroke(1.dp, BorderHairline),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onPickSingleFile() }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Outlined.UploadFile, contentDescription = null, tint = InkDark, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.height(4.dp))
                            Text("১টি ফাইল আপডেট", style = MaterialTheme.typography.titleSmall, color = InkDark, maxLines = 1)
                            Text("শুধু ওই ফাইল বদলাবে", fontSize = 11.sp, color = InkMuted)
                        }
                    }
                }
                if (state.zipFileName.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "সিলেক্টেড: ${state.zipFileName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SuccessGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(10.dp))

                MinimalSwitchRow(
                    title = "অটোমেটিক README.md তৈরি",
                    subtitle = "ফাইল লিস্ট ও CDN লিংকসহ README পুশ হবে",
                    checked = state.autoReadme,
                    onCheckedChange = { onToggleAutoReadme() }
                )

                HorizontalDivider(color = BorderHairline, thickness = 0.8.dp)

                MinimalSwitchRow(
                    title = "বাড়তি উপরের ফোল্ডার বাদ দিন",
                    subtitle = "ZIP-এর ভেতরের ফাইল সরাসরি রিপোর মূল পেজে যাবে",
                    checked = state.stripRootFolder,
                    onCheckedChange = { onToggleStripRoot() }
                )

                Spacer(Modifier.height(10.dp))

                // The ONE primary Push button
                Button(
                    onClick = onPush,
                    enabled = !state.isPushing,
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (state.isPushing) state.progressLabel else "GitHub-এ পুশ করুন",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.5.sp
                    )
                }

                if (state.isPushing) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { state.progressFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = AccentBlue,
                        trackColor = AccentSoft
                    )
                }

                state.lastPushResult?.let { res ->
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SuccessBg,
                        border = BorderStroke(1.dp, SuccessBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "মোট ${res.fileCount}টি ফাইল এক কমিটে সফলভাবে আপলোড হয়েছে!",
                                color = SuccessGreen,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onOpenRepoExternal(res.repoUrl) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("রিপো খুলুন", fontSize = 12.sp, color = SuccessGreen)
                                }
                                OutlinedButton(
                                    onClick = onCopyCdn,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("CDN কপি", fontSize = 12.sp, color = SuccessGreen)
                                }
                            }
                        }
                    }
                }
            }

            // CARD 3: 4 Unique Non-Duplicate Tools (matching reference Services grid)
            MinimalCard {
                Text("টুলস ও সহায়তা", style = MaterialTheme.typography.titleMedium, color = InkDark)
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    UtilityGridIcon(
                        icon = Icons.Outlined.AddCircleOutline,
                        label = "নতুন রিপো",
                        badge = "New",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenNewRepo
                    )
                    UtilityGridIcon(
                        icon = Icons.Outlined.ContentCopy,
                        label = "CDN কপি",
                        modifier = Modifier.weight(1f),
                        onClick = onCopyCdn
                    )
                    UtilityGridIcon(
                        icon = Icons.Outlined.HelpOutline,
                        label = "টোকেন গাইড",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenGuide
                    )
                    UtilityGridIcon(
                        icon = Icons.Outlined.RestartAlt,
                        label = "রিসেট",
                        modifier = Modifier.weight(1f),
                        onClick = onReset
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun MinimalCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        shadowElevation = 1.5.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(15.dp), content = content)
    }
}

@Composable
fun MinimalSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = InkDark)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AccentBlue)
        )
    }
}

@Composable
private fun UtilityGridIcon(
    icon: ImageVector,
    label: String,
    badge: String? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                Icon(icon, contentDescription = label, tint = InkDark, modifier = Modifier.size(24.dp))
                if (badge != null) {
                    Text(
                        text = badge,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 12.dp, y = (-6).dp)
                            .background(AccentBlue, RoundedCornerShape(50))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(label, fontSize = 11.5.sp, color = InkMuted, textAlign = TextAlign.Center)
        }
    }
}
