package io.github.drahmedabdulrahman10_alt.nabda.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the code Nabda runs on the way users use it most: a cold start on Today, then the
 * calendar, the daily tasks and the goals. Only opens screens; it never ticks or changes anything.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startupAndMainScreens() = rule.collect(
        packageName = "io.github.drahmedabdulrahman10_alt.nabda",
        includeInStartupProfile = true
    ) {
        pressHome()
        startActivityAndWait()
        device.wait(Until.hasObject(By.text("مهام اليوم")), 5_000)
        device.waitForIdle()

        openTab("التقويم")
        device.findObject(By.scrollable(true))?.let { list ->
            list.setGestureMargin(device.displayWidth / 5)
            list.fling(androidx.test.uiautomator.Direction.DOWN)
            device.waitForIdle()
        }
        openTab("اليومية")
        openTab("المزيد")
        device.findObject(By.text("الأهداف"))?.click()
        device.waitForIdle()
        device.pressBack()
        device.waitForIdle()
        openTab("اليوم")
    }

    private fun androidx.benchmark.macro.MacrobenchmarkScope.openTab(label: String) {
        // The bottom bar label; the Today header has the same word, so take the lowest match.
        val matches = device.findObjects(By.text(label))
        matches.maxByOrNull { it.visibleBounds.top }?.click()
        device.waitForIdle()
        Thread.sleep(600)
    }
}
