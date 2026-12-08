package com.example.fridgewise.ui

import android.content.Context
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.fridgewise.MainActivity
import com.example.fridgewise.R
import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.di.AppContainer
import com.example.fridgewise.di.FridgeWiseApplication
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import org.junit.Assume.assumeFalse
import java.util.Locale
import java.time.format.TextStyle
import java.time.Month

/** Phase 7 AC: add food -> appears in dashboard, counters update. Uses the real app container, DB cleared around each test. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class AddFoodFlowTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var container: AppContainer
    private var previousPermissionAsked = false
    private var scenario: ActivityScenario<MainActivity>? = null

    private fun str(id: Int, vararg args: Any) = context.getString(id, *args)

    private fun clearItems() = runBlocking {
        container.foodRepository.getAll().forEach { container.foodRepository.delete(it.id) }
    }

    @Before
    fun setUp() {
        container = (context as FridgeWiseApplication).container
        // Skip the first-run POST_NOTIFICATIONS dialog (GrantPermissionRule is not in the declared deps).
        previousPermissionAsked = container.settingsRepository.notificationPermissionAsked
        container.settingsRepository.notificationPermissionAsked = true
        clearItems()
    }

    @After
    fun tearDown() {
        try {
            scenario?.close()
        } finally {
            try {
                clearItems()
            } finally {
                container.settingsRepository.notificationPermissionAsked = previousPermissionAsked
            }
        }
    }

    private val dayCellMatcher = SemanticsMatcher("M3 date picker day cell") { node ->
        node.config.getOrNull(SemanticsProperties.Role) == Role.Button &&
            node.config.contains(SemanticsActions.OnClick) &&
            // Day cells carry the full date (incl. the year) as text; other buttons (Save, OK, ...) do not.
            node.config.getOrNull(SemanticsProperties.Text)?.any { it.text.contains(LocalDate.now().year.toString()) } == true &&
            !node.config.contains(SemanticsProperties.ContentDescription)
    }

    private fun launch() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        compose.waitUntilAtLeastOneExists(hasText(str(R.string.dashboard_title)), 10_000)
    }

    private fun assertCounters(inStock: Int, today: Int, soon: Int, expired: Int) {
        compose.onNodeWithContentDescription("$inStock ${str(R.string.summary_in_stock)}").assertExists()
        compose.onNodeWithContentDescription("$today ${str(R.string.summary_today)}").assertExists()
        compose.onNodeWithContentDescription("$soon ${str(R.string.summary_soon)}").assertExists()
        compose.onNodeWithContentDescription("$expired ${str(R.string.summary_expired)}").assertExists()
    }

    @Test
    fun addFood_appearsOnDashboard_andCountersUpdate() {
        launch()
        compose.onNodeWithText(str(R.string.empty_fridge_title)).assertExists()
        assertCounters(inStock = 0, today = 0, soon = 0, expired = 0)

        // FAB (the empty state also has an identically labelled button; either opens the form).
        compose.onAllNodesWithText(str(R.string.action_add_food))[0].performClick()
        compose.waitUntilAtLeastOneExists(hasText(str(R.string.field_name)) and hasSetTextAction(), 5_000)

        compose.onNode(hasText(str(R.string.field_name)) and hasSetTextAction()).performTextInput("Sữa tươi")
        compose.onNode(hasText(str(R.string.field_quantity)) and hasSetTextAction()).performTextReplacement("2")

        // US-2 blocker fix: tapping the read-only expiry field itself opens the date picker.
        compose.onNode(hasText(str(R.string.field_expiry_date))).performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText(str(R.string.action_ok)), 5_000)
        // Today is always visible in the picker's initial month; expiry = purchase date (today) is valid -> status TODAY.
        // Day cells are the Button nodes whose text holds the year and that have no contentDescription, in
        // calendar order and without adjacent-month filler, so cell (dayOfMonth - 1) is today in any locale.
        compose.onAllNodes(dayCellMatcher)[LocalDate.now().dayOfMonth - 1].performClick()
        compose.onNodeWithText(str(R.string.action_ok)).performClick()

        compose.onNodeWithText(str(R.string.action_save)).performScrollTo().performClick()

        compose.waitUntilAtLeastOneExists(hasText("Sữa tươi"), 10_000)
        compose.onNodeWithText(str(R.string.empty_fridge_title)).assertDoesNotExist()
        assertCounters(inStock = 1, today = 1, soon = 0, expired = 0)
    }

    @Test
    fun datePicker_isVietnamese_whateverTheDeviceLanguage() {
        // Regression test for #13: the Material 3 picker followed the device language (English on en-US).
        // On a Vietnamese device it would pass without the fix, so it only means something elsewhere.
        assumeFalse(Locale.getDefault().language == "vi")
        launch()
        compose.onAllNodesWithText(str(R.string.action_add_food))[0].performClick()
        compose.waitUntilAtLeastOneExists(hasText(str(R.string.field_expiry_date)), 5_000)
        compose.onNode(hasText(str(R.string.field_expiry_date))).performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasText(str(R.string.action_ok)), 5_000)

        // Labels come from resources.
        compose.onNodeWithText("Ngày đã chọn").assertExists()
        compose.onAllNodesWithText("Select date").assertCountEquals(0)
        // Weekday and month names come from the state's calendar locale (independent of today's date).
        compose.onAllNodes(hasContentDescription("Chủ Nhật", ignoreCase = true)).assertCountEquals(1)
        compose.onAllNodes(hasContentDescription("Sunday", ignoreCase = true)).assertCountEquals(0)
        Month.entries.forEach { month ->
            val english = month.getDisplayName(TextStyle.FULL, Locale.US)
            compose.onAllNodesWithText(english, substring = true).assertCountEquals(0)
        }
    }

    @Test
    fun dashboardCounters_reflectSeededItemsPerStatus() {
        val today = LocalDate.now()
        fun item(name: String, days: Long) = FoodItem(
            name = name,
            quantity = 1.0,
            unit = FoodUnit.PIECE,
            purchaseDate = today.minusDays(10),
            expiryDate = today.plusDays(days),
            storage = StorageLocation.FRIDGE,
            priceVnd = null,
            createdAt = System.currentTimeMillis(),
        )
        runBlocking {
            listOf(item("Hôm nay", 0), item("Sắp hết", 2), item("Tươi", 20), item("Cũ", -1))
                .forEach { container.foodRepository.add(it) }
        }

        launch()

        compose.waitUntilAtLeastOneExists(hasText("Tươi"), 10_000)
        assertCounters(inStock = 3, today = 1, soon = 1, expired = 1)
    }
}
