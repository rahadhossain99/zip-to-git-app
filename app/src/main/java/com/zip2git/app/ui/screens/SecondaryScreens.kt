package com.zip2git.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zip2git.app.data.ZipProcessor
import com.zip2git.app.ui.theme.*
import com.zip2git.app.viewmodel.Zip2GitUiState
import java.util.Locale

@Composable
fun FilesScreen(
    state: Zip2GitUiState,
    onToggleFile: (String) -> Unit,
    onSetFilesIncluded: (Set<String>, Boolean) -> Unit
) {
    var fileQuery by remember { mutableStateOf("") }
    val filteredFiles = remember(state.files, fileQuery) {
        val q = fileQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) state.files
        else state.files.filter { it.path.lowercase(Locale.ROOT).contains(q) }
    }
    val filteredPaths = remember(filteredFiles) { filteredFiles.map { it.origPath }.toSet() }
    val includedTotal = state.files.count { it.included }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCanvas)
            .padding(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = SurfaceWhite,
            shadowElevation = 1.5.dp,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(15.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ZIP ফাইলের তালিকা", style = MaterialTheme.typography.titleMedium, color = InkDark)
                    Text(
                        text = "$includedTotal / ${state.files.size} ফাইল",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (includedTotal > 0) SuccessGreen else InkMuted
                    )
                }

                Spacer(Modifier.height(10.dp))

                if (state.files.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Outlined.FolderZip,
                                contentDescription = null,
                                tint = InkMuted.copy(alpha = 0.6f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "কোনো ZIP ফাইল সিলেক্ট করা হয়নি। হোম ট্যাব থেকে একটি .zip ফাইল বাছুন।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = fileQuery,
                        onValueChange = { fileQuery = it },
                        placeholder = {
                            Text(
                                text = "ফাইল খুঁজুন (যেমন: index.html, assets)...",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "ফাইল সার্চ",
                                tint = AccentBlue,
                                modifier = Modifier.size(19.dp)
                            )
                        },
                        trailingIcon = {
                            if (fileQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { fileQuery = "" },
                                    modifier = Modifier.testTag("file_search_clear_button")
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
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AccentBlue,
                            unfocusedBorderColor = BorderHairline,
                            focusedContainerColor = SurfaceWhite,
                            unfocusedContainerColor = InputBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("file_search_input")
                    )

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (fileQuery.isBlank()) {
                                "মোট ${filteredFiles.size}টি ফাইল"
                            } else {
                                "মিলেছে ${filteredFiles.size}টি ফাইল"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AccentSoft,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = filteredPaths.isNotEmpty()) {
                                        onSetFilesIncluded(filteredPaths, true)
                                    }
                                    .testTag("files_select_all_button")
                            ) {
                                Text(
                                    text = "সব সিলেক্ট",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AccentBlue,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = InputBg,
                                border = BorderStroke(1.dp, BorderHairline),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = filteredPaths.isNotEmpty()) {
                                        onSetFilesIncluded(filteredPaths, false)
                                    }
                                    .testTag("files_deselect_all_button")
                            ) {
                                Text(
                                    text = "সব বাদ",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = InkMuted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (filteredFiles.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "\"${fileQuery.trim()}\" নামের কোনো ফাইল পাওয়া যায়নি।",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("zip_files_list")
                        ) {
                            items(
                                items = filteredFiles,
                                key = { it.origPath }
                            ) { item ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (item.included) AccentSoft.copy(alpha = 0.45f) else InputBg,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (item.included) AccentBlue.copy(alpha = 0.28f) else BorderHairline
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onToggleFile(item.origPath) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = item.included,
                                            onCheckedChange = { onToggleFile(item.origPath) },
                                            colors = CheckboxDefaults.colors(checkedColor = AccentBlue)
                                        )
                                        Text(
                                            text = item.path,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontSize = 13.sp,
                                            color = if (item.included) InkDark else InkMuted
                                        )
                                        Text(
                                            text = ZipProcessor.formatBytes(item.sizeBytes),
                                            fontSize = 11.5.sp,
                                            color = InkMuted,
                                            modifier = Modifier.padding(start = 6.dp, end = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReadmeScreen(
    state: Zip2GitUiState,
    onReadmeChanged: (String) -> Unit,
    onRegenerate: () -> Unit,
    onToggleOverwrite: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCanvas)
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
    ) {
        MinimalCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("অটো README.md এডিটর", style = MaterialTheme.typography.titleMedium, color = InkDark)
                TextButton(onClick = onRegenerate) {
                    Text("পুনরায় সাজান", color = AccentBlue, fontSize = 12.5.sp)
                }
            }

            OutlinedTextField(
                value = state.readmeContent,
                onValueChange = onReadmeChanged,
                placeholder = { Text("ZIP সিলেক্ট করলে এখানে অটো README তৈরি হবে...", fontSize = 12.5.sp) },
                textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 12.5.sp),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentBlue,
                    unfocusedBorderColor = BorderHairline,
                    focusedContainerColor = SurfaceWhite,
                    unfocusedContainerColor = InputBg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            )

            Spacer(Modifier.height(8.dp))

            MinimalSwitchRow(
                title = "ZIP-এর পুরোনো README.md বদলে দিন",
                subtitle = "চালু থাকলে ওপরের README.md ফাইলটিই আপলোড হবে",
                checked = state.overwriteReadme,
                onCheckedChange = { onToggleOverwrite() }
            )
        }
    }
}

@Composable
fun SettingsScreen(
    state: Zip2GitUiState,
    onTokenChanged: (String) -> Unit,
    onSaveAndConnect: () -> Unit,
    onClearToken: () -> Unit,
    onClearLogs: () -> Unit
) {
    var showToken by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCanvas)
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MinimalCard {
            Text("GitHub টোকেন (একবার সেভ করলেই চলবে)", style = MaterialTheme.typography.titleMedium, color = InkDark)
            Spacer(Modifier.height(4.dp))
            Text(
                "আপনার Personal Access Token (PAT) এনক্রিপ্টেড অবস্থায় ফোনেই সেভ থাকবে, প্রতিবার নতুন করে দিতে হবে না।",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = state.tokenInput,
                onValueChange = onTokenChanged,
                label = { Text("GitHub PAT (ghp_...)", fontSize = 12.sp) },
                singleLine = true,
                visualTransformation = if (showToken) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showToken = !showToken }) {
                        Icon(
                            if (showToken) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = null,
                            tint = InkMuted
                        )
                    }
                },
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentBlue,
                    unfocusedBorderColor = BorderHairline,
                    focusedContainerColor = SurfaceWhite,
                    unfocusedContainerColor = InputBg
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onSaveAndConnect,
                enabled = !state.isVerifying,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) {
                Text(if (state.isVerifying) "যাচাই হচ্ছে..." else "টোকেন সেভ ও কানেক্ট করুন", fontWeight = FontWeight.SemiBold)
            }

            if (state.isConnected) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onClearToken,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("সেভ করা টোকেন মুছে ফেলুন", color = DangerRed, fontSize = 13.sp)
                }
            }
        }

        MinimalCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("অ্যাক্টিভিটি লগ", style = MaterialTheme.typography.titleMedium, color = InkDark)
                TextButton(onClick = onClearLogs) {
                    Text("ক্লিয়ার", color = AccentBlue, fontSize = 12.sp)
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF1B2028),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.logs.joinToString("\n"),
                    color = Color(0xFFD9E2EC),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}
