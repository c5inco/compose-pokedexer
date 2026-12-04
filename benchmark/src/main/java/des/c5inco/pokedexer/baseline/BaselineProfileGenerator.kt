package des.c5inco.pokedexer.baseline

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.internal.runner.junit4.AndroidJUnit4ClassRunner
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4ClassRunner::class)
class BaselineProfileGenerator {

    @get:Rule val rule = BaselineProfileRule()

    @Test
    fun generate() =
        rule.collect(packageName = "des.c5inco.pokedexer.meshbenchmark") {
            startActivityAndWait()
            check(device.wait(Until.hasObject(By.text("Pokédex")), APP_START_TIMEOUT_MILLIS)) {
                "Pokédex home card did not appear in time"
            }

            checkNotNull(device.findObject(By.text("Pokédex"))).click()
            check(device.wait(Until.hasObject(By.res("PokedexLazyGrid")), LIST_LOAD_TIMEOUT_MILLIS)) {
                "PokedexLazyGrid did not appear in time"
            }
            val grid = checkNotNull(device.findObject(By.res("PokedexLazyGrid")))
            grid.setGestureMargin(device.displayWidth / GESTURE_MARGIN_DIVISOR)
            grid.fling(Direction.DOWN)
            device.waitForIdle()
            grid.fling(Direction.UP)
            device.waitForIdle()

            device.pressBack()
            check(device.wait(Until.hasObject(By.text("Moves")), LIST_LOAD_TIMEOUT_MILLIS)) {
                "Moves home card did not appear after navigating back"
            }
            checkNotNull(device.findObject(By.text("Moves"))).click()
            check(device.wait(Until.hasObject(By.res("MovesLazyColumn")), LIST_LOAD_TIMEOUT_MILLIS)) {
                "MovesLazyColumn did not appear in time"
            }
            val movesList = checkNotNull(device.findObject(By.res("MovesLazyColumn")))
            movesList.setGestureMargin(device.displayWidth / GESTURE_MARGIN_DIVISOR)
            movesList.fling(Direction.DOWN)
            device.waitForIdle()
            movesList.fling(Direction.UP)
            device.waitForIdle()
        }

    private companion object {
        const val APP_START_TIMEOUT_MILLIS = 100_000L
        const val LIST_LOAD_TIMEOUT_MILLIS = 30_000L
        const val GESTURE_MARGIN_DIVISOR = 5
    }
}
