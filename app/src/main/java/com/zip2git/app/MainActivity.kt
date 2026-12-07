package com.zip2git.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zip2git.app.data.ZipProcessor
import com.zip2git.app.ui.components.NewRepoDialog
import com.zip2git.app.ui.components.TokenGuideDialog
import com.zip2git.app.ui.screens.FilesScreen
import com.zip2git.app.ui.screens.HomeScreen
import com.zip2git.app.ui.screens.ReadmeScreen
import com.zip2git.app.ui.screens.SettingsScreen
import com.zip2git.app.ui.theme.*
import com.zip2git.app.viewmodel.Zip2GitViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Zip2GitTheme {
                Zip2GitAppRoot()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Zip2GitAppRoot(vm: Zip2GitViewModel = viewModel()) {
    val context = LocalContext.current
    val state by vm.uiState.collectAsState()
    var currentTab by remember { mutableIntStateOf(0) }
    var showGuide by remember { mutableStateOf(false) }
    var showNewRepo by remember { mutableStateOf(false) }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            vm.consumeToast()
        }
    }

    val zipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) vm.loadZipUri(uri)
    }

    val singleFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) vm.loadSingleFileUri(uri)
    }

    val tabTitles = listOf("Zip2Git", "ZIP ফাইলসমূহ", "অটো README", "সেটিংস")

    Scaffold(
        containerColor = BgCanvas,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = tabTitles[currentTab],
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkDark
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = SurfaceWhite
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceWhite,
                tonalElevation = 0.dp
            ) {
                val navItems = listOf(
                    Triple("হোম", Icons.Outlined.Home, 0),
                    Triple("ফাইল", Icons.Outlined.FolderOpen, 1),
                    Triple("README", Icons.Outlined.Description, 2),
                    Triple("সেটিংস", Icons.Outlined.Settings, 3)
                )
                navItems.forEach { (label, icon, idx) ->
                    NavigationBarItem(
                        selected = currentTab == idx,
                        onClick = { currentTab = idx },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentBlue,
                            selectedTextColor = AccentBlue,
                            unselectedIconColor = InkMuted,
                            unselectedTextColor = InkMuted,
                            indicatorColor = AccentSoft
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            if (currentTab != 0) {
                BackHandler { currentTab = 0 }
            }
            when (currentTab) {
                0 -> HomeScreen(
                    state = state,
                    onPickZip = { zipLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) },
                    onPickSingleFile = { singleFileLauncher.launch(arrayOf("*/*")) },
                    onRepoSearchChanged = vm::onRepoSearchChanged,
                    onRepoFilterChanged = vm::onRepoVisibilityFilterChanged,
                    onClearRepoSearch = vm::clearRepoSearch,
                    onSelectRepo = vm::selectRepo,
                    onSelectDirectRepoUrl = { raw ->
                        if (!vm.selectDirectRepoUrl(raw)) {
                            vm.showToast("সঠিক GitHub রিপো লিংক দিন")
                        }
                    },
                    onRefreshRepos = vm::refreshRepos,
                    onBranchChanged = vm::onBranchChanged,
                    onCommitChanged = vm::onCommitMessageChanged,
                    onToggleAutoReadme = vm::toggleAutoReadme,
                    onToggleStripRoot = vm::toggleStripRoot,
                    onPush = vm::pushToGitHub,
                    onOpenNewRepo = { showNewRepo = true },
                    onOpenSettings = { currentTab = 3 },
                    onCopyCdn = {
                        val ref = ZipProcessor.parseRepoUrl(state.selectedRepoUrl)
                        if (ref == null) {
                            vm.showToast("আগে একটি রিপোজিটরি সিলেক্ট করুন")
                        } else {
                            val br = state.branch.ifEmpty { "main" }
                            val cdn = "https://cdn.jsdelivr.net/gh/${ref.owner}/${ref.repo}@$br/"
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("CDN", cdn))
                            vm.showToast("CDN লিংক কপি হয়েছে!")
                        }
                    },
                    onOpenGuide = { showGuide = true },
                    onReset = vm::resetWorkspace,
                    onOpenRepoExternal = { url ->
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                )
                1 -> FilesScreen(
                    state = state,
                    onToggleFile = vm::toggleFileIncluded,
                    onSetFilesIncluded = vm::setFilesIncluded
                )
                2 -> ReadmeScreen(
                    state = state,
                    onReadmeChanged = vm::onReadmeChanged,
                    onRegenerate = { vm.regenerateReadmeIfNeeded(force = true); vm.showToast("README পুনরায় সাজানো হয়েছে") },
                    onToggleOverwrite = vm::toggleOverwriteReadme
                )
                3 -> SettingsScreen(
                    state = state,
                    onTokenChanged = vm::onTokenChanged,
                    onSaveAndConnect = { vm.connectWithToken() },
                    onClearToken = vm::clearSavedToken,
                    onClearLogs = vm::clearLogs
                )
            }
        }
    }

    if (showGuide) TokenGuideDialog(onDismiss = { showGuide = false })
    if (showNewRepo) {
        NewRepoDialog(
            onDismiss = { showNewRepo = false },
            onCreate = { name, desc, priv ->
                vm.createNewRepo(name, desc, priv) { showNewRepo = false }
            }
        )
    }
}
