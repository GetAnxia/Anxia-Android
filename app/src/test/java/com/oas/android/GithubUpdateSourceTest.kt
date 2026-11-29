package com.oas.android

import org.junit.Assert.*
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

class GithubUpdateSourceTest {
    private val asset = "https://api.github.com/repos/GetAnxia/OAS/releases/assets/42"

    private class Connection(url: URL, private val status: Int, private val location: String? = null) : HttpURLConnection(url) {
        override fun getResponseCode() = status
        override fun getHeaderField(name: String?) = if(name == "Location") location else null
        override fun connect() {}
        override fun disconnect() {}
        override fun usingProxy() = false
    }

    @Test fun tokenOnlyGoesToExactRepositoryReleaseApi() {
        assertTrue(GithubUpdateSource.acceptsToken(URL(asset)))
        assertTrue(GithubUpdateSource.acceptsToken(URL(GithubUpdateSource.RELEASE_URL)))
        listOf(
            "http://api.github.com/repos/GetAnxia/OAS/releases/assets/42",
            "$asset?forward=1",
            "$asset/../other",
            "https://api.github.com.evil.test/repos/GetAnxia/OAS/releases/assets/42",
            "https://api.github.com:8443/repos/GetAnxia/OAS/releases/assets/42",
            "https://user@api.github.com/repos/GetAnxia/OAS/releases/assets/42",
            "https://api.github.com/repos/other/OAS/releases/assets/42",
            "https://mirror.test/$asset"
        ).forEach { assertFalse(it, GithubUpdateSource.acceptsToken(URL(it))) }
    }

    @Test fun assetRedirectKeepsDownloadButDropsAuthorization() {
        val first = Connection(URL(asset), 302, "https://release-assets.githubusercontent.com/signed")
        val second = Connection(URL("https://release-assets.githubusercontent.com/signed"), 200)
        val connections = ArrayDeque(listOf(first, second))
        val result = GithubUpdateSource.open(asset, "test-only-token", "application/octet-stream", 1000, 2000) { connections.removeFirst() }
        assertSame(second, result)
        assertEquals("Bearer test-only-token", first.getRequestProperty("Authorization"))
        assertNull(second.getRequestProperty("Authorization"))
        assertFalse(first.instanceFollowRedirects)
        assertFalse(second.instanceFollowRedirects)
        assertEquals(1000, second.connectTimeout)
        assertEquals("application/octet-stream", second.getRequestProperty("Accept"))
    }

    @Test fun unrelatedGithubRepositoryDoesNotReceiveTokenOnRedirect() {
        val first = Connection(URL(asset), 302, "https://api.github.com/repos/other/project/releases/assets/1")
        val second = Connection(URL("https://api.github.com/repos/other/project/releases/assets/1"), 200)
        val connections = ArrayDeque(listOf(first, second))
        GithubUpdateSource.open(asset, "test-only-token", "application/octet-stream", 1000, 2000) { connections.removeFirst() }
        assertNull(second.getRequestProperty("Authorization"))
    }

    @Test fun missingTokenAndInsecureRedirectStopBeforeRequest() {
        assertThrows(IllegalArgumentException::class.java) {
            GithubUpdateSource.open(asset, "", "application/json", 1, 1) { fail("Must not open connection"); error("unreachable") }
        }
        var opened = 0
        assertThrows(IllegalArgumentException::class.java) {
            GithubUpdateSource.open(asset, "test-only-token", "application/json", 1, 1) {
                opened++
                Connection(it, 302, "http://example.test/download")
            }
        }
        assertEquals(1, opened)
    }

    @Test fun authenticationErrorsAreActionable() {
        for(code in listOf(401, 403, 404)) {
            val error = assertThrows(IllegalStateException::class.java) {
                GithubUpdateSource.open(asset, "test-only-token", "application/json", 1, 1) { Connection(it, code) }
            }
            assertEquals(GithubUpdateSource.errorMessage(code), error.message)
            assertFalse(error.message.orEmpty().contains("test-only-token"))
        }
    }
}
