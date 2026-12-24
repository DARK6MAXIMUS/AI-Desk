package com.adesk.app.shared.domain.usecase

import com.adesk.app.core.datastore.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Test

class AppThemeTest {

    @Test
    fun knownIdResolves() {
        assertEquals(AppTheme.WARM, AppTheme.fromId("warm"))
        assertEquals(AppTheme.MIDNIGHT, AppTheme.fromId("midnight"))
    }

    @Test
    fun unknownIdFallsBackToSystem() {
        assertEquals(AppTheme.SYSTEM, AppTheme.fromId("unknown"))
        assertEquals(AppTheme.SYSTEM, AppTheme.fromId(null))
    }

    @Test
    fun allThemeIdsAreUnique() {
        val ids = AppTheme.values().map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }
}
