package com.zip2git.app.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zip2git.app.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class RepoVisibilityFilter {
    ALL,
    PUBLIC,
    PRIVATE
}

data class Zip2GitUiState(
    val tokenInput: String = "",
    val isConnected: Boolean = false,
    val isVerifying: Boolean = false,
    val isRefreshingRepos: Boolean = false,
    val user: GitHubUser? = null,
    val repos: List<GitHubRepo> = emptyList(),
    val repoSearchQuery: String = "",
    val repoVisibilityFilter: RepoVisibilityFilter = RepoVisibilityFilter.ALL,
    val selectedRepoUrl: String = "",
    val branch: String = "main",
    val commitMessage: String = "Sync project files via Zip2Git",
    val zipFileName: String = "",
    val files: List<ZipEntryItem> = emptyList(),
    val autoReadme: Boolean = true,
    val stripRootFolder: Boolean = true,
    val overwriteReadme: Boolean = true,
    val readmeContent: String = "",
    val isPushing: Boolean = false,
    val progressLabel: String = "",
    val progressFraction: Float = 0f,
    val lastPushResult: PushResult? = null,
    val logs: List<String> = listOf("Zip2Git প্রস্তুত।"),
    val toastMessage: String? = null
) {
    val selectedRepoRef: RepoRef?
        get() = ZipProcessor.parseRepoUrl(selectedRepoUrl)

    val selectedRepo: GitHubRepo?
        get() {
            val ref = selectedRepoRef ?: return null
            val targetFull = "${ref.owner}/${ref.repo}"
            return repos.firstOrNull {
                it.fullName.equals(targetFull, ignoreCase = true) ||
                    it.htmlUrl.equals(selectedRepoUrl.trim().trimEnd('/'), ignoreCase = true)
            }
        }

    val directQueryRepoRef: RepoRef?
        get() {
            val raw = repoSearchQuery.trim()
            if (raw.isEmpty()) return null
            return ZipProcessor.parseRepoUrl(raw)
        }

    val filteredRepos: List<GitHubRepo>
        get() {
            val visibilityMatched = when (repoVisibilityFilter) {
                RepoVisibilityFilter.ALL -> repos
                RepoVisibilityFilter.PUBLIC -> repos.filter { !it.isPrivate }
                RepoVisibilityFilter.PRIVATE -> repos.filter { it.isPrivate }
            }
            val q = repoSearchQuery.trim().lowercase(Locale.ROOT)
            if (q.isEmpty()) return visibilityMatched
            return visibilityMatched
                .filter { repo ->
                    repo.name.lowercase(Locale.ROOT).contains(q) ||
                        repo.fullName.lowercase(Locale.ROOT).contains(q) ||
                        repo.defaultBranch.lowercase(Locale.ROOT).contains(q)
                }
                .sortedWith(
                    compareBy<GitHubRepo>(
                        { !it.name.equals(q, ignoreCase = true) },
                        { !it.name.lowercase(Locale.ROOT).startsWith(q) },
                        { !it.fullName.lowercase(Locale.ROOT).startsWith(q) }
                    )
                )
        }

    val activeStep: Int
        get() = when {
            lastPushResult != null -> 5
            isConnected && selectedRepoRef != null && files.isNotEmpty() -> 4
            isConnected && selectedRepoRef != null -> 3
            isConnected -> 2
            else -> 1
        }
}

class Zip2GitViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = SecurePrefs(application)
    private val api = GitHubApi()

    private val _uiState = MutableStateFlow(
        Zip2GitUiState(
            tokenInput = prefs.token,
            selectedRepoUrl = prefs.lastRepoUrl,
            branch = prefs.defaultBranch,
            autoReadme = prefs.autoReadme,
            stripRootFolder = prefs.stripRootFolder,
            overwriteReadme = prefs.overwriteReadme
        )
    )
    val uiState: StateFlow<Zip2GitUiState> = _uiState.asStateFlow()

    init {
        // Automatically reconnect silently if PAT was saved previously — never ask twice!
        if (prefs.token.isNotEmpty()) {
            connectWithToken(prefs.token, silent = true)
        }
    }

    private fun log(msg: String) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        _uiState.update { it.copy(logs = (it.logs + "[$time] $msg").takeLast(60)) }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun onTokenChanged(value: String) {
        _uiState.update { it.copy(tokenInput = value) }
    }

    fun onRepoSearchChanged(query: String) {
        _uiState.update { it.copy(repoSearchQuery = query) }
    }

    fun onRepoVisibilityFilterChanged(filter: RepoVisibilityFilter) {
        _uiState.update { it.copy(repoVisibilityFilter = filter) }
    }

    fun clearRepoSearch() {
        _uiState.update {
            it.copy(
                repoSearchQuery = "",
                repoVisibilityFilter = RepoVisibilityFilter.ALL
            )
        }
    }

    fun selectRepo(repo: GitHubRepo) {
        prefs.lastRepoUrl = repo.htmlUrl
        prefs.defaultBranch = repo.defaultBranch
        _uiState.update {
            it.copy(
                selectedRepoUrl = repo.htmlUrl,
                branch = repo.defaultBranch,
                repoSearchQuery = "",
                repoVisibilityFilter = RepoVisibilityFilter.ALL,
                lastPushResult = null
            )
        }
        regenerateReadmeIfNeeded()
    }

    fun selectDirectRepoUrl(rawInput: String): Boolean {
        val ref = ZipProcessor.parseRepoUrl(rawInput) ?: return false
        val matched = _uiState.value.repos.firstOrNull {
            it.fullName.equals("${ref.owner}/${ref.repo}", ignoreCase = true)
        }
        if (matched != null) {
            selectRepo(matched)
            return true
        }
        val normalizedUrl = "https://github.com/${ref.owner}/${ref.repo}"
        prefs.lastRepoUrl = normalizedUrl
        _uiState.update {
            it.copy(
                selectedRepoUrl = normalizedUrl,
                repoSearchQuery = "",
                repoVisibilityFilter = RepoVisibilityFilter.ALL,
                lastPushResult = null
            )
        }
        regenerateReadmeIfNeeded()
        return true
    }

    fun refreshRepos() {
        val tok = prefs.token.ifEmpty { _uiState.value.tokenInput.trim() }
        if (tok.isEmpty()) {
            showToast("আগে সেটিংস থেকে GitHub টোকেন সংযুক্ত করুন")
            return
        }
        if (_uiState.value.isRefreshingRepos) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingRepos = true) }
            try {
                val repos = api.listRepos(tok)
                _uiState.update {
                    it.copy(
                        repos = repos,
                        isConnected = true,
                        isRefreshingRepos = false
                    )
                }
                log("রিপো লিস্ট রিফ্রেশ হয়েছে (${repos.size}টি)")
                showToast("${repos.size}টি রিপোজিটরি লোড হয়েছে")
            } catch (e: Exception) {
                _uiState.update { it.copy(isRefreshingRepos = false) }
                log("রিপো রিফ্রেশ ত্রুটি: ${e.message}")
                showToast(e.message ?: "রিপো লিস্ট লোড করা যায়নি")
            }
        }
    }

    fun onBranchChanged(value: String) {
        prefs.defaultBranch = value
        _uiState.update { it.copy(branch = value) }
    }

    fun onCommitMessageChanged(value: String) {
        _uiState.update { it.copy(commitMessage = value) }
    }

    fun onReadmeChanged(value: String) {
        _uiState.update { it.copy(readmeContent = value) }
    }

    fun toggleAutoReadme() {
        val next = !_uiState.value.autoReadme
        prefs.autoReadme = next
        _uiState.update { it.copy(autoReadme = next) }
        if (next) regenerateReadmeIfNeeded()
    }

    fun toggleStripRoot() {
        val next = !_uiState.value.stripRootFolder
        prefs.stripRootFolder = next
        _uiState.update {
            it.copy(
                stripRootFolder = next,
                files = ZipProcessor.applyRootStripping(it.files, next)
            )
        }
        regenerateReadmeIfNeeded()
    }

    fun toggleOverwriteReadme() {
        val next = !_uiState.value.overwriteReadme
        prefs.overwriteReadme = next
        _uiState.update { it.copy(overwriteReadme = next) }
    }

    fun toggleFileIncluded(origPath: String) {
        _uiState.update { st ->
            val updated = st.files.map { item ->
                if (item.origPath == origPath) item.copy(included = !item.included) else item
            }
            st.copy(files = updated)
        }
        regenerateReadmeIfNeeded()
    }

    fun setFilesIncluded(origPaths: Set<String>, included: Boolean) {
        if (origPaths.isEmpty()) return
        _uiState.update { st ->
            val updated = st.files.map { item ->
                if (item.origPath in origPaths) item.copy(included = included) else item
            }
            st.copy(files = updated)
        }
        regenerateReadmeIfNeeded()
    }

    fun connectWithToken(rawToken: String = _uiState.value.tokenInput, silent: Boolean = false) {
        val tok = rawToken.trim()
        if (tok.isEmpty()) {
            if (!silent) showToast("আগে আপনার GitHub PAT দিন")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifying = true) }
            try {
                val user = api.getUser(tok)
                val repos = api.listRepos(tok)
                prefs.token = tok // Encrypted save — never needs re-entry!
                _uiState.update {
                    it.copy(
                        tokenInput = tok,
                        isConnected = true,
                        isVerifying = false,
                        user = user,
                        repos = repos
                    )
                }
                log("কানেক্টেড: @${user.login} (${repos.size}টি রিপো)")
                if (!silent) showToast("সংযুক্ত হয়েছে: @${user.login}")
            } catch (e: Exception) {
                _uiState.update { it.copy(isVerifying = false, isConnected = false) }
                log("টোকেন ত্রুটি: ${e.message}")
                if (!silent) showToast(e.message ?: "টোকেন যাচাই ব্যর্থ")
            }
        }
    }

    fun clearSavedToken() {
        prefs.clearToken()
        _uiState.update {
            it.copy(
                tokenInput = "",
                isConnected = false,
                user = null,
                repos = emptyList(),
                lastPushResult = null
            )
        }
        log("সেভ করা টোকেন মুছে ফেলা হয়েছে।")
        showToast("টোকেন মুছে ফেলা হয়েছে")
    }

    fun createNewRepo(name: String, description: String, isPrivate: Boolean, onSuccess: () -> Unit) {
        val tok = prefs.token.ifEmpty { _uiState.value.tokenInput.trim() }
        if (tok.isEmpty()) {
            showToast("আগে সেটিংস থেকে GitHub টোকেন সংযুক্ত করুন")
            return
        }
        val cleanName = name.trim().replace(Regex("\\s+"), "-")
        if (cleanName.isEmpty()) {
            showToast("রিপোজিটরির নাম লিখুন")
            return
        }
        viewModelScope.launch {
            try {
                val created = api.createRepo(tok, cleanName, description.ifEmpty { "Uploaded via Zip2Git" }, isPrivate)
                val updatedRepos = listOf(created) + _uiState.value.repos
                prefs.lastRepoUrl = created.htmlUrl
                prefs.defaultBranch = created.defaultBranch
                _uiState.update {
                    it.copy(
                        repos = updatedRepos,
                        selectedRepoUrl = created.htmlUrl,
                        repoSearchQuery = "",
                        repoVisibilityFilter = RepoVisibilityFilter.ALL,
                        branch = created.defaultBranch
                    )
                }
                log("নতুন রিপো তৈরি: ${created.fullName}")
                showToast("নতুন রিপো তৈরি হয়েছে: ${created.name}")
                onSuccess()
            } catch (e: Exception) {
                log("রিপো তৈরি ত্রুটি: ${e.message}")
                showToast(e.message ?: "রিপো তৈরি ব্যর্থ")
            }
        }
    }


    fun loadSingleFileUri(uri: Uri) {
        val resolver = getApplication<Application>().contentResolver
        val fileName = resolveFileName(uri)
        viewModelScope.launch {
            try {
                log("ফাইল পড়া হচ্ছে: $fileName")
                val item = ZipProcessor.readSingleFile(resolver, uri, fileName)
                _uiState.update {
                    it.copy(
                        zipFileName = fileName,
                        files = listOf(item),
                        lastPushResult = null
                    )
                }
                log("আপডেটের জন্য প্রস্তুত: $fileName")
                showToast("$fileName প্রস্তুত — পুশ করলেই রিপোতে আপডেট হয়ে যাবে!")
            } catch (e: Exception) {
                log("ফাইল ত্রুটি: ${e.message}")
                showToast("ফাইল পড়া যায়নি")
            }
        }
    }

    fun loadZipUri(uri: Uri) {
        val resolver = getApplication<Application>().contentResolver
        val fileName = resolveFileName(uri)
        viewModelScope.launch {
            try {
                log("ZIP পড়া হচ্ছে: $fileName")
                val extracted = ZipProcessor.extractZip(resolver, uri, _uiState.value.stripRootFolder)
                _uiState.update {
                    it.copy(
                        zipFileName = fileName,
                        files = extracted,
                        lastPushResult = null
                    )
                }
                regenerateReadmeIfNeeded()
                log("আনজিপ সম্পন্ন: ${extracted.size}টি ফাইল")
                showToast("${extracted.size}টি ফাইল আনজিপ হয়েছে!")
            } catch (e: Exception) {
                log("ZIP ত্রুটি: ${e.message}")
                showToast("ZIP ফাইল পড়া যায়নি")
            }
        }
    }

    fun regenerateReadmeIfNeeded(force: Boolean = false) {
        val st = _uiState.value
        if (!force && !st.autoReadme) return
        if (st.files.isEmpty()) return
        val ref = ZipProcessor.parseRepoUrl(st.selectedRepoUrl)
        val repoName = ref?.repo ?: st.zipFileName.removeSuffix(".zip").ifEmpty { "Project" }
        val owner = ref?.owner ?: st.user?.login ?: "username"
        val md = ZipProcessor.generateAutoReadme(
            repoName = repoName,
            owner = owner,
            branch = st.branch.ifEmpty { "main" },
            zipName = st.zipFileName,
            files = st.files
        )
        _uiState.update { it.copy(readmeContent = md) }
    }

    fun pushToGitHub() {
        val st = _uiState.value
        if (st.isPushing) return
        val tok = prefs.token.ifEmpty { st.tokenInput.trim() }
        if (tok.isEmpty()) {
            showToast("সেটিংসে গিয়ে একবার GitHub টোকেন দিন")
            return
        }
        val ref = ZipProcessor.parseRepoUrl(st.selectedRepoUrl)
        if (ref == null) {
            showToast("একটি সঠিক রিপোজিটরি সিলেক্ট করুন")
            return
        }
        val selected = st.files.filter { it.included }.map { it.path to it.base64Content }.toMutableList()
        if (selected.isEmpty()) {
            showToast("আগে একটি ZIP ফাইল বেছে নিন")
            return
        }

        if (st.autoReadme) {
            val hasReadme = selected.any { it.first.equals("README.md", ignoreCase = true) }
            if (!hasReadme || st.overwriteReadme) {
                val md = st.readmeContent.ifBlank {
                    ZipProcessor.generateAutoReadme(ref.repo, ref.owner, st.branch, st.zipFileName, st.files)
                }
                selected.removeAll { it.first.equals("README.md", ignoreCase = true) }
                val b64 = Base64.encodeToString(md.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                selected.add("README.md" to b64)
            }
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isPushing = true, lastPushResult = null, progressFraction = 0.05f, progressLabel = "শুরু হচ্ছে...") }
            try {
                val result = api.pushFilesSingleCommit(
                    token = tok,
                    owner = ref.owner,
                    repo = ref.repo,
                    branch = st.branch.ifEmpty { "main" },
                    commitMessage = st.commitMessage.ifEmpty { "Sync project files via Zip2Git" },
                    files = selected
                ) { lbl, frac ->
                    _uiState.update { it.copy(progressLabel = lbl, progressFraction = frac) }
                }
                _uiState.update { it.copy(isPushing = false, lastPushResult = result) }
                log("সফল পুশ! Commit ${result.commitSha.take(7)} (${result.fileCount} ফাইল)")
                showToast("মোট ${result.fileCount}টি ফাইল GitHub-এ পুশ হয়েছে!")
            } catch (e: Exception) {
                _uiState.update { it.copy(isPushing = false, progressFraction = 0f, progressLabel = "") }
                log("আপলোড ত্রুটি: ${e.message}")
                showToast(e.message ?: "আপলোড ব্যর্থ হয়েছে")
            }
        }
    }

    fun resetWorkspace() {
        _uiState.update {
            it.copy(
                zipFileName = "",
                files = emptyList(),
                readmeContent = "",
                lastPushResult = null,
                progressFraction = 0f,
                progressLabel = ""
            )
        }
        showToast("রিসেট করা হয়েছে")
    }

    fun clearLogs() {
        _uiState.update { it.copy(logs = listOf("লগ ক্লিয়ার করা হয়েছে।")) }
    }

    private fun resolveFileName(uri: Uri): String {
        val resolver = getApplication<Application>().contentResolver
        resolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (c.moveToFirst() && idx >= 0) return c.getString(idx)
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "archive.zip"
    }
}
