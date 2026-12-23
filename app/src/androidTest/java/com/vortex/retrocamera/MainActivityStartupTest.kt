package com.vortex.retrocamera

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented regressions for the real Compose camera screen.
 * The CameraX view is reused and UI panels must never obscure the shutter.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityStartupTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun startsWithLiveCameraAndControls() {
        rule.onNodeWithTag("camera_preview").assertExists()
        rule.onNodeWithTag("shutter_button").assertExists()
        rule.onNodeWithTag("mode_menu").assertIsDisplayed()
        rule.onNodeWithTag("wind_lever").assertIsDisplayed()
        rule.onNodeWithTag("roll_meter").assertIsDisplayed()
        rule.onNodeWithTag("light_meter").assertIsDisplayed()
        rule.onNodeWithTag("mode_navigation").assertDoesNotExist()
        rule.onNodeWithTag("rgb_histogram").assertDoesNotExist()
    }

    @Test fun portraitCameraKeepsControlsInTheirPhysicalSlots() {
        fun bounds(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        val shell = bounds("analog_body")
        if (shell.width >= shell.height) return
        val tiles = listOf("kit_body","kit_lens","kit_filters").map(::bounds)
        val shutter = bounds("shutter_button")
        val left = bounds("open_gallery")
        val right = bounds("flip_camera")
        val finder = bounds("camera_preview")
        val centers = listOf(.203f,.5f,.797f)
        for ((i, tile) in tiles.withIndex()) {
            check(kotlin.math.abs((tile.center.x-shell.left)/shell.width-centers[i]) < .018f)
            check(kotlin.math.abs(tile.width/shell.width-.27f) < .02f)
            check(tile.top >= finder.bottom - 1f && tile.bottom <= shutter.top + 1f)
        }
        check(kotlin.math.abs(shutter.center.x - shell.center.x) < 3f)
        check(kotlin.math.abs(shutter.center.y - right.center.y) < 3f)
        check(kotlin.math.abs(left.center.y - right.center.y) < 3f)
        check(left.right < shutter.left && shutter.right < right.left)
        println("Shell " + shell + " finder " + finder + " tiles " + tiles + " shutter " + shutter)
    }

    @Test fun optionalPanelsAreClosedUntilClicked() {
        rule.onNodeWithTag("expanded_panel").assertDoesNotExist()
        rule.onNodeWithTag("filter_panel").assertDoesNotExist()
        rule.onNodeWithTag("kit_filters").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("filter_panel").assertExists()
        rule.onNodeWithTag("shutter_button").assertExists()
        rule.onNodeWithTag("kit_filters").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("filter_panel").assertDoesNotExist()
    }

    @Test fun switchingPhotoAndVideoKeepsPreviewMounted() {
        rule.onNodeWithTag("mode_menu").performClick()
        rule.onNodeWithTag("mode_vídeo").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("camera_preview").assertExists()
        rule.onNodeWithTag("video_record_button").assertExists()
        rule.onNodeWithTag("video_status").assertExists()
        rule.onNodeWithTag("mode_menu").performClick()
        rule.onNodeWithTag("mode_foto").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("camera_preview").assertExists()
        rule.onNodeWithTag("video_record_button").assertDoesNotExist()
        rule.onNodeWithTag("shutter_button").assertExists()
    }

    @Test fun premiumControlsAndNewFilmCollectionStayAccessible() {
        rule.onNodeWithTag("camera_preview").assertExists()
        rule.onNodeWithTag("wind_lever").performClick()
        rule.onNodeWithTag("mode_navigation").assertIsDisplayed()
        rule.onNodeWithTag("mode_foto").assertIsDisplayed()
        rule.onNodeWithTag("mode_pro").assertIsDisplayed()
        rule.onNodeWithTag("mode_noite").assertIsDisplayed()
        rule.onNodeWithTag("mode_vídeo").assertExists()
        rule.onNodeWithTag("kit_filters").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("filter_panel").assertExists()
        rule.onNodeWithTag("shutter_button").assertExists()
    }

    @Test fun mainControlsRemainReachableWhenFiltersOpen() {
        rule.onNodeWithTag("kit_filters").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("shutter_button").assertExists()
        rule.onNodeWithTag("floating_controls").assertExists()
        rule.onNodeWithTag("mode_menu").assertIsDisplayed()
    }

    @Test fun chooseBodyLensAndFilmWithoutRemountingPreview() {
        rule.onNodeWithTag("kit_body").performClick()
        rule.onNodeWithTag("body_2").performClick().assertIsSelected()
        rule.onNodeWithTag("kit_lens").performClick()
        rule.onNodeWithTag("lens_2").performClick().assertIsSelected()
        rule.onNodeWithTag("kit_filters").performClick()
        rule.onNodeWithTag("filter_panel").performScrollToIndex(0)
        rule.onNodeWithTag("stock_1").performClick().assertIsSelected()
        rule.onNodeWithTag("shutter_button").assertIsDisplayed()
        rule.onNodeWithTag("kit_body").performClick()
        rule.onNodeWithTag("body_2").assertIsSelected()
        rule.onNodeWithTag("body_0").performClick()
        rule.onNodeWithTag("kit_lens").performClick()
        rule.onNodeWithTag("lens_2").assertIsSelected()
        rule.onNodeWithTag("lens_0").performClick()
        rule.onNodeWithTag("kit_filters").performClick()
        rule.onNodeWithTag("stock_1").assertIsDisplayed().assertIsSelected()
        rule.onNodeWithTag("stock_0").assertIsDisplayed()
        rule.onNodeWithTag("filter_panel").performScrollToIndex(0)
        rule.onNodeWithTag("stock_0").performClick()
        rule.onNodeWithContentDescription("Fechar painel").performClick()
        rule.onNodeWithTag("expanded_panel").assertDoesNotExist()
        rule.onNodeWithTag("camera_preview").assertIsDisplayed()
    }

    @Test fun favoritesCanBeSetByLongPressAndClearedWithStar() {
        rule.onNodeWithTag("kit_filters").performClick()
        rule.onNodeWithTag("filter_panel").performScrollToIndex(0)
        rule.onNodeWithTag("stock_0").performClick()
        rule.onNodeWithTag("stock_0").performTouchInput { longClick() }
        rule.onNodeWithTag("favorite_current").assertIsSelected().performClick()
        rule.onNodeWithTag("favorite_current").assertIsNotSelected()
        rule.onNodeWithTag("mode_menu").performClick()
        rule.onNodeWithTag("mode_vídeo").performClick()
        rule.onNodeWithTag("filter_panel").assertDoesNotExist()
        rule.onNodeWithTag("video_record_button").assertIsDisplayed()
    }

    @Test fun threeShelvesOpenTogetherAndSamplesDoNotHideShutter() {
        rule.onNodeWithTag("kit_body").performClick()
        rule.onNodeWithTag("body_panel").assertIsDisplayed()
        rule.onNodeWithTag("lens_panel").assertIsDisplayed()
        rule.onNodeWithTag("filter_panel").assertIsDisplayed()
        rule.onNodeWithTag("show_samples").performClick()
        rule.onNodeWithTag("shutter_button").assertIsDisplayed()
        rule.onNodeWithTag("show_samples").performClick()
        rule.onNodeWithContentDescription("Fechar painel").performClick()
        rule.onNodeWithTag("expanded_panel").assertDoesNotExist()
    }

    @Test fun dateIsSwitchableFromFinderAndPersistsAcrossRecreation() {
        rule.onNodeWithTag("date_control").performClick().assertIsSelected()
        rule.activityRule.scenario.recreate()
        rule.onNodeWithTag("date_control").assertIsSelected().performClick().assertIsNotSelected()
    }

    @Test fun proHasHistogramAndAccessibleExposureControls() {
        rule.onNodeWithTag("mode_menu").performClick()
        rule.onNodeWithTag("mode_pro").performClick()
        rule.onNodeWithTag("rgb_histogram").assertIsDisplayed()
        rule.onNodeWithTag("expanded_panel").assertIsDisplayed()
        rule.onNodeWithTag("shutter_button").assertIsDisplayed()
        rule.onNodeWithTag("mode_menu").performClick()
        rule.onNodeWithTag("mode_foto").performClick()
        rule.onNodeWithTag("rgb_histogram").assertDoesNotExist()
    }
}
