package com.lukeneedham.apphub

import com.lukeneedham.apphub.domain.AppType
import com.lukeneedham.apphub.ui.RepoSection
import org.junit.Assert.assertEquals
import org.junit.Test

class RepoSectionTypeTest {
    @Test
    fun aProjectWithNoProductionUrlIsAnApp() {
        assertEquals(AppType.App, RepoSection("o/a", emptyList()).type)
    }

    @Test
    fun aProjectWithAProductionUrlIsAWebsite() {
        assertEquals(AppType.Website, RepoSection("o/w", emptyList(), productionUrl = "https://w.example").type)
    }
}
