package com.goflowstudio.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusRulesTest {

    private val onlineWithLemur = EnvironmentSnapshot(online = true, lemurInstalled = true, lemurVersion = "2.6")
    private val onlineNoLemur = EnvironmentSnapshot(online = true, lemurInstalled = false, otherBrowserAvailable = true)
    private val offline = EnvironmentSnapshot(online = false, lemurInstalled = true)

    @Test
    fun productionStatus_coversEveryComponentInOrder() {
        val status = StatusRules.productionStatus(onlineWithLemur)
        assertEquals(ProductionComponent.entries.toList(), status.map { it.component })
    }

    @Test
    fun productionStatus_neverClaimsConnectedForUncheckedProviders() {
        for (env in listOf(onlineWithLemur, onlineNoLemur, offline)) {
            val status = StatusRules.productionStatus(env).associateBy { it.component }
            for (component in ProductionComponent.entries - ProductionComponent.FlowBrowser) {
                val kind = status.getValue(component).kind
                assertFalse("$component must not be positive in Phase 1, was $kind", kind.isPositive || kind.isActive)
            }
        }
    }

    @Test
    fun flowBrowser_followsTheRealChecks() {
        fun kind(env: EnvironmentSnapshot) =
            StatusRules.productionStatus(env).single { it.component == ProductionComponent.FlowBrowser }.kind
        assertEquals(StatusKind.Ready, kind(onlineWithLemur))
        assertEquals(StatusKind.NotConfigured, kind(onlineNoLemur))
        assertEquals(StatusKind.Offline, kind(offline))
    }

    @Test
    fun flowBrowser_detailNamesTheVersionAndTheMissingTest() {
        val detail = StatusRules.productionStatus(onlineWithLemur)
            .single { it.component == ProductionComponent.FlowBrowser }.detail
        assertTrue(detail, detail.startsWith("Lemur Browser 2.6 is installed"))
        assertTrue(detail, detail.contains("not tested"))
    }

    @Test
    fun browserIndicators_listsAllSevenInOrder() {
        val indicators = StatusRules.browserIndicators(onlineWithLemur)
        assertEquals(BrowserIndicator.entries.toList(), indicators.map { it.indicator })
    }

    @Test
    fun browserIndicators_unverifiableChecksStayNotVerified() {
        val byIndicator = StatusRules.browserIndicators(onlineWithLemur).associateBy { it.indicator }
        listOf(
            BrowserIndicator.FlowWebsiteLoaded,
            BrowserIndicator.UserSignedIn,
            BrowserIndicator.ExtensionInstalled,
            BrowserIndicator.ExtensionEnabled,
            BrowserIndicator.ExtensionRunning,
        ).forEach { assertEquals(it.name, StatusKind.NotVerified, byIndicator.getValue(it).kind) }
    }

    @Test
    fun productionReady_isFalseUnlessEveryCheckIsVerified() {
        for (env in listOf(onlineWithLemur, onlineNoLemur, offline)) {
            val ready = StatusRules.browserIndicators(env).last()
            assertEquals(BrowserIndicator.ProductionReady, ready.indicator)
            assertEquals(StatusKind.NotReady, ready.kind)
        }
    }

    @Test
    fun productionReady_isTrueOnlyWhenAllSixArePositive() {
        val allGood = BrowserIndicator.entries.dropLast(1).map { BrowserIndicatorState(it, StatusKind.Ready, "") }
        assertEquals(StatusKind.Ready, StatusRules.productionReady(allGood).kind)

        val oneMissing = allGood.dropLast(1)
        assertEquals(StatusKind.NotReady, StatusRules.productionReady(oneMissing).kind)

        val oneUnverified = allGood.mapIndexed { i, s -> if (i == 3) s.copy(kind = StatusKind.NotVerified) else s }
        val result = StatusRules.productionReady(oneUnverified)
        assertEquals(StatusKind.NotReady, result.kind)
        assertEquals("1 of 6 checks are not verified yet", result.detail)
    }

    @Test
    fun browserIndicators_withoutLemur_pointsToInstallingIt() {
        val byIndicator = StatusRules.browserIndicators(onlineNoLemur).associateBy { it.indicator }
        assertEquals(StatusKind.NotConfigured, byIndicator.getValue(BrowserIndicator.BrowserOnline).kind)
        assertEquals(StatusKind.NotConfigured, byIndicator.getValue(BrowserIndicator.ExtensionInstalled).kind)
        assertEquals("Install Lemur Browser first", byIndicator.getValue(BrowserIndicator.ExtensionInstalled).detail)
    }

    @Test
    fun checking_coversEveryComponent() {
        val checking = StatusRules.checking()
        assertEquals(ProductionComponent.entries.size, checking.size)
        assertTrue(checking.all { it.kind == StatusKind.Checking })
    }

    @Test
    fun formatBytes_usesBinaryUnits() {
        assertEquals("0 B", formatBytes(0))
        assertEquals("1023 B", formatBytes(1023))
        assertEquals("1.0 KB", formatBytes(1024))
        assertEquals("1.5 MB", formatBytes(1024L * 1024 * 3 / 2))
        assertEquals("120 MB", formatBytes(120L * 1024 * 1024))
        assertEquals("2.0 GB", formatBytes(2L * 1024 * 1024 * 1024))
    }
}
