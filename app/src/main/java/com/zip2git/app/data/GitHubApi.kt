package com.zip2git.app.data

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GitHubApi {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private fun Request.Builder.withGitHubHeaders(token: String) = this
        .header("Authorization", "Bearer ${token.trim()}")
        .header("Accept", "application/vnd.github+json")
        .header("X-GitHub-Api-Version", "2022-11-28")

    suspend fun getUser(token: String): GitHubUser = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("https://api.github.com/user")
            .withGitHubHeaders(token)
            .get()
            .build()
        client.newCall(req).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                throw IllegalStateException("টোকেন যাচাই ব্যর্থ (${res.code})")
            }
            val j = JSONObject(body)
            GitHubUser(
                login = j.optString("login"),
                name = j.optString("name").ifEmpty { j.optString("login") },
                avatarUrl = j.optString("avatar_url"),
                publicRepos = j.optInt("public_repos", 0)
            )
        }
    }

    suspend fun listRepos(token: String): List<GitHubRepo> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("https://api.github.com/user/repos?sort=updated&per_page=100")
            .withGitHubHeaders(token)
            .get()
            .build()
        client.newCall(req).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) return@withContext emptyList()
            val arr = JSONArray(body)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                GitHubRepo(
                    name = o.optString("name"),
                    fullName = o.optString("full_name"),
                    htmlUrl = o.optString("html_url"),
                    defaultBranch = o.optString("default_branch", "main"),
                    isPrivate = o.optBoolean("private", false)
                )
            }
        }
    }

    suspend fun createRepo(
        token: String,
        name: String,
        description: String,
        isPrivate: Boolean
    ): GitHubRepo = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("name", name)
            put("description", description)
            put("private", isPrivate)
            put("auto_init", true)
        }
        val req = Request.Builder()
            .url("https://api.github.com/user/repos")
            .withGitHubHeaders(token)
            .post(payload.toString().toRequestBody(jsonType))
            .build()
        client.newCall(req).execute().use { res ->
            val body = res.body?.string().orEmpty()
            val o = JSONObject(body.ifEmpty { "{}" })
            if (!res.isSuccessful) {
                throw IllegalStateException(o.optString("message", "রিপো তৈরি করা যায়নি (${res.code})"))
            }
            GitHubRepo(
                name = o.optString("name"),
                fullName = o.optString("full_name"),
                htmlUrl = o.optString("html_url"),
                defaultBranch = o.optString("default_branch", "main"),
                isPrivate = o.optBoolean("private", false)
            )
        }
    }

    suspend fun pushFilesSingleCommit(
        token: String,
        owner: String,
        repo: String,
        branch: String,
        commitMessage: String,
        files: List<Pair<String, String>>, // (path, base64Content)
        onProgress: (label: String, progress: Float) -> Unit
    ): PushResult = withContext(Dispatchers.IO) {
        val apiBase = "https://api.github.com/repos/$owner/$repo"

        onProgress("ব্রাঞ্চ যাচাই করা হচ্ছে...", 0.08f)
        var latestCommitSha = fetchBranchSha(token, apiBase, branch)

        // If empty repository, seed initial README via Contents API so Git Tree API works cleanly
        if (latestCommitSha == null) {
            onProgress("খালি রিপোজিটরি প্রস্তুত হচ্ছে...", 0.12f)
            val seedB64 = Base64.encodeToString("# $repo\n".toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val initBody = JSONObject().apply {
                put("message", "Initial commit via Zip2Git")
                put("content", seedB64)
                put("branch", branch)
            }
            val initReq = Request.Builder()
                .url("$apiBase/contents/README.md")
                .withGitHubHeaders(token)
                .put(initBody.toString().toRequestBody(jsonType))
                .build()
            client.newCall(initReq).execute().use { res ->
                if (!res.isSuccessful) {
                    val err = JSONObject(res.body?.string().orEmpty().ifEmpty { "{}" })
                    throw IllegalStateException(err.optString("message", "ব্রাঞ্চ তৈরি ব্যর্থ (${res.code})"))
                }
            }
            latestCommitSha = fetchBranchSha(token, apiBase, branch)
                ?: throw IllegalStateException("ব্রাঞ্চ রেফারেন্স পাওয়া যায়নি")
        }

        // Fetch base tree SHA
        val baseTreeSha = client.newCall(
            Request.Builder().url("$apiBase/git/commits/$latestCommitSha").withGitHubHeaders(token).get().build()
        ).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("কমিট তথ্য পাওয়া যায়নি (${res.code})")
            JSONObject(res.body?.string().orEmpty()).getJSONObject("tree").getString("sha")
        }

        // Upload blobs in parallel chunks of 4
        val total = files.size
        var completed = 0
        val treeArray = JSONArray()

        files.chunked(4).forEach { batch ->
            val batchResults = coroutineScope {
                batch.map { (path, b64) ->
                    async(Dispatchers.IO) {
                        val payload = JSONObject().apply {
                            put("content", b64)
                            put("encoding", "base64")
                        }
                        val req = Request.Builder()
                            .url("$apiBase/git/blobs")
                            .withGitHubHeaders(token)
                            .post(payload.toString().toRequestBody(jsonType))
                            .build()
                        val sha = client.newCall(req).execute().use { res ->
                            val body = res.body?.string().orEmpty()
                            if (!res.isSuccessful) {
                                val err = JSONObject(body.ifEmpty { "{}" })
                                throw IllegalStateException("$path: ${err.optString("message", res.code.toString())}")
                            }
                            JSONObject(body).getString("sha")
                        }
                        path to sha
                    }
                }.awaitAll()
            }
            batchResults.forEach { (path, sha) ->
                completed++
                onProgress("ফাইল আপলোড হচ্ছে ($completed/$total)", 0.14f + (completed.toFloat() / total) * 0.68f)
                treeArray.put(JSONObject().apply {
                    put("path", path)
                    put("mode", "100644")
                    put("type", "blob")
                    put("sha", sha)
                })
            }
        }

        // Create Git Tree
        onProgress("ফোল্ডার ট্রি তৈরি হচ্ছে...", 0.87f)
        val treeSha = client.newCall(
            Request.Builder()
                .url("$apiBase/git/trees")
                .withGitHubHeaders(token)
                .post(JSONObject().apply {
                    put("base_tree", baseTreeSha)
                    put("tree", treeArray)
                }.toString().toRequestBody(jsonType))
                .build()
        ).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IllegalStateException("Git Tree তৈরি ব্যর্থ (${res.code})")
            JSONObject(body).getString("sha")
        }

        // Create single clean Commit
        onProgress("কমিট সংরক্ষণ হচ্ছে...", 0.94f)
        val newCommitSha = client.newCall(
            Request.Builder()
                .url("$apiBase/git/commits")
                .withGitHubHeaders(token)
                .post(JSONObject().apply {
                    put("message", commitMessage)
                    put("tree", treeSha)
                    put("parents", JSONArray().put(latestCommitSha))
                }.toString().toRequestBody(jsonType))
                .build()
        ).execute().use { res ->
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) throw IllegalStateException("Commit তৈরি ব্যর্থ (${res.code})")
            JSONObject(body).getString("sha")
        }

        // Update Branch Reference
        client.newCall(
            Request.Builder()
                .url("$apiBase/git/refs/heads/$branch")
                .withGitHubHeaders(token)
                .patch(JSONObject().apply { put("sha", newCommitSha) }.toString().toRequestBody(jsonType))
                .build()
        ).execute().use { res ->
            if (!res.isSuccessful) throw IllegalStateException("ব্রাঞ্চ আপডেট ব্যর্থ (${res.code})")
        }

        onProgress("সম্পন্ন হয়েছে!", 1f)
        PushResult(
            commitSha = newCommitSha,
            fileCount = total,
            repoUrl = "https://github.com/$owner/$repo",
            cdnUrl = "https://cdn.jsdelivr.net/gh/$owner/$repo@$branch/"
        )
    }

    private fun fetchBranchSha(token: String, apiBase: String, branch: String): String? {
        val req = Request.Builder()
            .url("$apiBase/git/ref/heads/$branch")
            .withGitHubHeaders(token)
            .get()
            .build()
        client.newCall(req).execute().use { res ->
            if (res.code == 404 || res.code == 409) return null
            val body = res.body?.string().orEmpty()
            if (!res.isSuccessful) {
                val err = JSONObject(body.ifEmpty { "{}" })
                throw IllegalStateException(err.optString("message", "রিপো অ্যাক্সেস ব্যর্থ (${res.code})"))
            }
            return JSONObject(body).getJSONObject("object").getString("sha")
        }
    }
}
