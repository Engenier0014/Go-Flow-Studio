package com.goflowstudio.feature.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FilterCategoriesTest {

    private fun keys(group: LibraryGroup, query: String) = filterCategories(LibraryCategories, group, query).map { it.key }

    @Test
    fun allWithoutQueryShowsEverythingInOrder() {
        assertEquals(LibraryCategories.map { it.key }, keys(LibraryGroup.All, ""))
    }

    @Test
    fun groupsFilterByKind() {
        assertEquals(listOf("voice", "music"), keys(LibraryGroup.Audio, ""))
        assertEquals(listOf("renders", "delivery"), keys(LibraryGroup.Exports, ""))
    }

    @Test
    fun queryMatchesTitleOrDescriptionIgnoringCaseAndSpaces() {
        assertEquals(listOf("voice"), keys(LibraryGroup.All, "  ELEVENLABS "))
        assertEquals(listOf("images", "videos"), keys(LibraryGroup.All, "google flow"))
    }

    @Test
    fun queryAndGroupCombine() {
        assertEquals(listOf("videos"), keys(LibraryGroup.Visuals, "clips"))
        assertTrue(keys(LibraryGroup.Audio, "clips").isEmpty())
    }

    @Test
    fun everyCategoryNamesTheLaterPhaseThatFillsIt() {
        assertTrue(LibraryCategories.all { it.phase in 2..9 })
        assertEquals(LibraryCategories.size, LibraryCategories.map { it.key }.toSet().size)
    }
}
