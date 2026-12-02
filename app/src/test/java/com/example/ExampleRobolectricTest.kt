package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ai.GeminiAiService
import com.example.data.IssueClusterEngine
import com.example.data.JanSetuRepository
import com.example.localization.AppLanguage
import com.example.localization.Localization
import com.example.model.CivicDepartment
import com.example.model.Complaint
import com.example.model.ComplaintCategory
import com.example.model.ComplaintStatus
import com.example.model.PriorityLevel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Before
    fun setUp() {
        JanSetuRepository.resetForUnitTest()
    }

    @After
    fun tearDown() {
        JanSetuRepository.resetForUnitTest()
    }

    @Test
    fun `read app_name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("JanSetu", appName)
    }

    @Test
    fun `all 6 JanSetu 2_0 city-wide categories expose subcategories and department mapping`() {
        assertEquals(6, ComplaintCategory.entries.size)
        ComplaintCategory.entries.forEach { cat ->
            assertTrue("Category ${cat.name} must have subcategories", cat.subcategories.isNotEmpty())
            assertTrue(cat.getLocalizedName("en").isNotBlank())
            assertTrue(cat.getLocalizedName("hi").isNotBlank())
            assertTrue(cat.getLocalizedName("mr").isNotBlank())
        }
        assertEquals(ComplaintCategory.WATER_DRAINAGE, ComplaintCategory.fromRaw("Water Leakage"))
        assertEquals(ComplaintCategory.ELECTRICITY, ComplaintCategory.fromRaw("Streetlights"))
        assertEquals(ComplaintCategory.PUBLIC_SPACES, ComplaintCategory.fromRaw("Public Spaces & Facilities"))
        assertEquals(CivicDepartment.ELECTRICAL_INFRA, ComplaintCategory.ELECTRICITY.defaultDepartment())
    }

    @Test
    fun `in-memory test submission creates unique tracking id and initial timeline`() {
        val created = JanSetuRepository.submitInMemoryForUnitTest(
            title = "Broken water valve near City Hospital",
            description = "Water gushing from main pipeline joint on Market Road",
            category = ComplaintCategory.WATER_DRAINAGE,
            locality = "Market Square Main Road",
            ward = "Ward 12 - East",
            latitude = 18.5314,
            longitude = 73.8446,
            photoUri = null,
            citizenContact = "9876543210",
            aiAnalysis = null
        )
        assertNotNull(created)
        assertTrue(created.id.startsWith("JS-"))
        assertEquals(1, created.timeline.size)
        assertEquals(ComplaintStatus.SUBMITTED, created.status)
        assertEquals(CivicDepartment.WATER_DRAINAGE.displayName, created.assignedDepartment)
    }

    @Test
    fun `rule based civic analysis flags critical electrical safety hazards`() {
        val result = GeminiAiService.runRuleBasedCivicAnalysis(
            title = "Open live wire near school gate",
            description = "Bare electrical cable dangling at knee height near children entrance",
            selectedCategory = ComplaintCategory.ELECTRICITY,
            locality = "Civil Hospital Chowk",
            languageCode = "en"
        )
        assertTrue(result.possibleSafetyConcern)
        assertEquals(PriorityLevel.CRITICAL.displayName, result.suggestedPriority)
        assertEquals(CivicDepartment.ELECTRICAL_INFRA.displayName, result.suggestedDepartment)
    }

    @Test
    fun `issue cluster engine detects geospatial and text duplicates`() {
        val existing = Complaint(
            id = "JS-2026-0001",
            docId = "doc1",
            title = "Deep pothole near Central Bus Stand",
            description = "Large road crater causing two-wheeler skids near Central Bus Stand",
            category = ComplaintCategory.ROADS,
            locality = "Central Bus Stand Road",
            latitude = 18.5204,
            longitude = 73.8567,
            status = ComplaintStatus.VERIFIED
        )
        JanSetuRepository.seedInMemoryForUnitTest(listOf(existing))

        val dups = JanSetuRepository.findPossibleDuplicates(
            title = "Road pothole near Bus Stand",
            description = "Damaged asphalt causing skids at Central Bus Stand",
            category = ComplaintCategory.ROADS,
            locality = "Central Bus Stand Road",
            latitude = 18.5208,
            longitude = 73.8570
        )
        assertTrue(dups.isNotEmpty())
        assertEquals("JS-2026-0001", dups.first().existingComplaintId)
    }

    @Test
    fun `public tracking sanitizer strips PII and internal notes`() {
        val raw = Complaint(
            id = "JS-2026-0042",
            reporterUid = "uid_secret_123",
            title = "Blocked storm drain",
            description = "Drain blocked after heavy rain",
            category = ComplaintCategory.WATER_DRAINAGE,
            locality = "Lake View Colony",
            citizenContact = "9999988888"
        )
        val publicCopy = IssueClusterEngine.sanitizeForPublicTracking(raw)
        assertNull(publicCopy.citizenContact)
        assertTrue(publicCopy.internalNotes.isEmpty())
        assertEquals("", publicCopy.reporterUid)
    }

    @Test
    fun `analytics computation handles empty and populated states accurately`() {
        val emptySnapshot = IssueClusterEngine.computeAnalytics(emptyList(), 0)
        assertEquals(0, emptySnapshot.totalComplaints)
        assertEquals(0, emptySnapshot.resolutionRatePct)
        assertNull(emptySnapshot.avgResolutionHours)

        val now = System.currentTimeMillis()
        val resolved = Complaint(
            id = "JS-2026-0002",
            title = "Broken park bench",
            category = ComplaintCategory.PUBLIC_SPACES,
            status = ComplaintStatus.RESOLVED,
            suggestedPriority = PriorityLevel.LOW,
            createdAt = now - 7_200_000L,
            updatedAt = now
        )
        val openHigh = Complaint(
            id = "JS-2026-0003",
            title = "Overflowing bin",
            category = ComplaintCategory.SANITATION,
            status = ComplaintStatus.SUBMITTED,
            suggestedPriority = PriorityLevel.HIGH,
            clusterId = "cluster_1"
        )
        val snap = IssueClusterEngine.computeAnalytics(listOf(resolved, openHigh), activeClusterCount = 1)
        assertEquals(2, snap.totalComplaints)
        assertEquals(50, snap.resolutionRatePct)
        assertEquals(50, snap.highCriticalPct)
        assertEquals(1, snap.clusterCount)
        assertEquals(1, snap.duplicateLinkedCount)
        assertNotNull(snap.avgResolutionHours)
        assertFalse(IssueClusterEngine.isValidAdminTransition(ComplaintStatus.SUBMITTED, ComplaintStatus.SUBMITTED).not())
    }

    @Test
    fun `multilingual localization provides translations across EN HI MR`() {
        val taglineEn = Localization.t("tagline", AppLanguage.ENGLISH)
        val taglineHi = Localization.t("tagline", AppLanguage.HINDI)
        val taglineMr = Localization.t("tagline", AppLanguage.MARATHI)
        assertEquals("One City. One Platform. Better Civic Services.", taglineEn)
        assertFalse(taglineHi == taglineEn)
        assertFalse(taglineMr == taglineEn)
    }
}
