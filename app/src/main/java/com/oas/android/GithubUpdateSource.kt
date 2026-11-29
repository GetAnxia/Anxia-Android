package com.oas.android

import java.net.HttpURLConnection
import java.net.URL

/** Credentials are restricted to this repository's release API, including on redirects. */
internal object GithubUpdateSource {
    const val RELEASE_URL = "https://api.github.com/repos/GetAnxia/OAS/releases/tags/android-runtime"
    private val releasePath = Regex("/repos/GetAnxia/OAS/releases/(tags/android-runtime|assets/[0-9]+)", RegexOption.IGNORE_CASE)

    fun acceptsToken(url: URL): Boolean = url.protocol == "https" &&
        url.host.equals("api.github.com", ignoreCase = true) &&
        (url.port == -1 || url.port == 443) && url.userInfo == null &&
        releasePath.matches(url.path) && url.query == null && url.ref == null

    fun errorMessage(code: Int): String = when(code) {
        401 -> "GitHub Token 无效或已过期，请重新保存"
        403 -> "GitHub 拒绝访问，请检查 Token 的 Contents 只读权限及 API 限额"
        404 -> "私库更新包不存在或无权访问，请确认已发布 android-runtime，且 Token 可读取 GetAnxia/OAS"
        else -> "获取私库更新失败（HTTP $code）"
    }

    fun open(
        address: String,
        token: String,
        accept: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int,
        connect: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection }
    ): HttpURLConnection {
        var url = URL(address)
        require(acceptsToken(url)) { "私库更新地址无效" }
        require(token.isNotBlank()) { "请先在更新源设置中保存 GitHub 只读 Token" }
        require(token.none { it == '\r' || it == '\n' }) { "GitHub Token 格式无效" }
        repeat(6) {
            require(url.protocol == "https" && url.userInfo == null) { "更新下载必须使用 HTTPS" }
            val connection = connect(url)
            try {
                connection.connectTimeout = connectTimeoutMs
                connection.readTimeout = readTimeoutMs
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("User-Agent", "Anxia/${BuildConfig.VERSION_NAME}")
                connection.setRequestProperty("Accept", accept)
                if(acceptsToken(url)) connection.setRequestProperty("Authorization", "Bearer $token")
                val code = connection.responseCode
                if(code in listOf(301, 302, 303, 307, 308)) {
                    val location = connection.getHeaderField("Location")
                        ?: throw IllegalStateException("GitHub 下载重定向缺少地址")
                    url = URL(url, location)
                    connection.disconnect()
                } else {
                    if(code !in 200..299) throw IllegalStateException(errorMessage(code))
                    return connection
                }
            } catch(problem: Exception) {
                connection.disconnect()
                throw problem
            }
        }
        throw IllegalStateException("GitHub 下载重定向次数过多")
    }
}
