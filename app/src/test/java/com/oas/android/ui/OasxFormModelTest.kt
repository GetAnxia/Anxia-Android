package com.oas.android.ui

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class OasxFormModelTest {
    private fun form() = OasxFormModel(JSONObject(), JSONObject("{\"count\":3}"), JSONObject())

    @Test
    fun editingAndValidationDoNotResetInputDrafts() {
        val form = form()
        val resetVersion = form.resetVersion
        form.markInvalid("count", "需为整数")
        assertEquals(resetVersion, form.resetVersion)
        try {
            form.validatedCopy()
            fail("An empty numeric draft must block saving")
        } catch(_: IllegalArgumentException) { }

        form.working.put("count", 8)
        form.markDirty("count")
        assertEquals(resetVersion, form.resetVersion)
        assertTrue(form.invalidPaths.isEmpty())
        assertEquals(8, form.validatedCopy().getInt("count"))
        form.commitSaved()
        assertEquals(resetVersion, form.resetVersion)
    }

    @Test
    fun discardResetsDraftsAndRestoresLastSavedValue() {
        val form = form()
        form.working.put("count", 8)
        form.markDirty("count")
        form.commitSaved()
        form.markInvalid("count", "需为整数")
        val resetVersion = form.resetVersion
        form.discard()
        assertEquals(resetVersion + 1, form.resetVersion)
        assertTrue(form.invalidPaths.isEmpty())
        assertTrue(form.dirtyPaths.isEmpty())
        assertEquals(8, form.validatedCopy().getInt("count"))
    }
}
