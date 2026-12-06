package com.zip2git.app.data

data class GitHubUser(
    val login: String,
    val name: String,
    val avatarUrl: String,
    val publicRepos: Int
)

data class GitHubRepo(
    val name: String,
    val fullName: String,
    val htmlUrl: String,
    val defaultBranch: String,
    val isPrivate: Boolean
)

data class ZipEntryItem(
    val origPath: String,
    val path: String,
    val sizeBytes: Long,
    val base64Content: String,
    val included: Boolean = true
)

data class RepoRef(val owner: String, val repo: String)

data class PushResult(
    val commitSha: String,
    val fileCount: Int,
    val repoUrl: String,
    val cdnUrl: String
)
