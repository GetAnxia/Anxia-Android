package com.oas.android

import com.oas.android.engine.TaskEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TaskEngineTest {
    @get:Rule val directory = TemporaryFolder()
    private val digest = "a".repeat(64)

    private fun installedRoot(): File = directory.newFolder().apply {
        File(this, ".source-sha256").writeText(digest)
        File(this, "runtime-manifest.json").writeText("""{"archiveSha256":"$digest","tasks":["Example"]}""")
        File(this, "script.py").writeText("")
        File(this, "module/config").mkdirs()
        File(this, "module/config/config.py").writeText("")
        File(this, "tasks").mkdirs()
    }

    @Test fun freshInstallRequiresDownload() {
        assertFalse(TaskEngine.isRuntimeInstalled(directory.newFolder()))
    }

    @Test fun apkUpgradeKeepsExistingRuntimeAndConfiguration() {
        val root = installedRoot()
        File(root, ".hot-update.json").writeText("""{"baseApkVersionCode":15,"archiveSha256":"$digest"}""")
        val config = File(root, "config/account.json").apply { parentFile!!.mkdirs(); writeText("saved config") }
        assertTrue(TaskEngine.isRuntimeInstalled(root))
        assertTrue(config.readText() == "saved config")
    }

    @Test fun legacyBundledInstallationDoesNotNeedHotUpdateMarker() {
        assertTrue(TaskEngine.isRuntimeInstalled(installedRoot()))
    }

    @Test fun incompleteOrMismatchedInstallationNeedsDownload() {
        val root = installedRoot()
        File(root, ".source-sha256").writeText("b".repeat(64))
        assertFalse(TaskEngine.isRuntimeInstalled(root))
        File(root, ".source-sha256").writeText(digest)
        File(root, "module/config/config.py").delete()
        assertFalse(TaskEngine.isRuntimeInstalled(root))
    }
}
