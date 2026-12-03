package des.c5inco.pokedexer.lighting

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import des.c5inco.pokedexer.ui.theme.AppTheme
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope

private const val NANOS_PER_SECOND = 1_000_000_000f
private const val STEP_SECONDS = 0.25f

/**
 * Debug-only host for the lighting explorations: a pager of demos, each with a header naming the
 * lighting APIs it uses.
 *
 * `am start -n des.c5inco.pokedexer.debug/des.c5inco.pokedexer.lighting.LightingLabActivity --ei
 * demo 1..3 [--ef t <seconds>]` opens that page. Without `t` every demo runs on a real-time clock;
 * with it the clock is frozen at that many seconds, which gives repeatable screenshots.
 */
class LightingLabActivity : ComponentActivity() {
    private var demo by mutableIntStateOf(1)
    private var frozenTime by mutableFloatStateOf(Float.NaN)
    private var launch by mutableIntStateOf(0)
    private val clock = mutableFloatStateOf(0f)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readExtras(intent)
        setContent {
            AppTheme { LightingLab(demo = demo, launch = launch, frozenTime = frozenTime, clock) }
        }
    }

    // A frozen clock is only for captures; never leave it frozen for the next person who opens
    // the app from the launcher, which resumes this instance without a new intent.
    override fun onStop() {
        super.onStop()
        frozenTime = Float.NaN
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readExtras(intent)
    }

    private fun readExtras(intent: Intent) {
        demo = intent.getIntExtra("demo", demo)
        frozenTime = if (intent.hasExtra("t")) intent.getFloatExtra("t", 0f) else Float.NaN
        restart()
    }

    /** Keys: 1..3 pick a page, SPACE freezes or resumes the clock, DPAD left/right step it. */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            in KeyEvent.KEYCODE_1..KeyEvent.KEYCODE_3 -> {
                demo = keyCode - KeyEvent.KEYCODE_0
                restart()
            }
            KeyEvent.KEYCODE_SPACE ->
                frozenTime = if (frozenTime.isNaN()) clock.floatValue else Float.NaN
            KeyEvent.KEYCODE_DPAD_RIGHT -> frozenTime = currentTime() + STEP_SECONDS
            KeyEvent.KEYCODE_DPAD_LEFT -> frozenTime = currentTime() - STEP_SECONDS
            else -> return super.onKeyDown(keyCode, event)
        }
        Log.i("LightingLab", "demo=$demo t=$frozenTime")
        return true
    }

    private fun restart() {
        clock.floatValue = 0f
        launch++
    }

    private fun currentTime() = if (frozenTime.isNaN()) clock.floatValue else frozenTime
}

@Composable
private fun LightingLab(demo: Int, launch: Int, frozenTime: Float, clock: MutableFloatState) {
    LaunchedEffect(launch, frozenTime) {
        if (!frozenTime.isNaN()) {
            clock.floatValue = frozenTime
            return@LaunchedEffect
        }
        val resumeFrom = clock.floatValue
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { clock.floatValue = resumeFrom + (it - start) / NANOS_PER_SECOND }
        }
    }
    // Demos read the clock inside draw/layout lambdas, so a moving light only redraws.
    val time = remember(clock) { { clock.floatValue } }
    val startPage = (demo - 1).coerceIn(0, Pages.lastIndex)
    val pager = rememberPagerState(initialPage = startPage) { Pages.size }
    LaunchedEffect(demo, launch) { pager.scrollToPage((demo - 1).coerceIn(0, Pages.lastIndex)) }
    val scope = rememberCoroutineScope()
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        // The pager never reads touches itself, so it can't fight the demos' own drags. Page swipes
        // come only from fixed zones above it: the header strip and the indicator, or the whole
        // screen on pages with no drag of their own. (Screen edges belong to the system back
        // gesture.)
        HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = false) { index ->
            val page = Pages[index]
            // Restart each demo's own state (touch, autopilot) on every launch.
            key(launch) {
                Box(Modifier.fillMaxSize()) {
                    page.content(time)
                    LabHeader(page.title, page.lines, "${index + 1}/${Pages.size}")
                }
            }
        }
        if (Pages[pager.settledPage].ownsDrag) {
            Box(
                Modifier.fillMaxWidth()
                    .statusBarsPadding()
                    .height(LabHeaderHeight)
                    .swipesPager(pager, scope)
            )
        } else {
            Box(Modifier.fillMaxSize().swipesPager(pager, scope))
        }
        PageIndicator(
            current = { pager.currentPage },
            onSelect = { scope.launch { pager.animateScrollToPage(it) } },
            modifier = Modifier.align(Alignment.BottomCenter).swipesPager(pager, scope),
        )
    }
}

private val PageSwipeThreshold = 48.dp

/**
 * Drags the pager horizontally from this zone, then settles one page over in the drag's direction
 * once it travels past [PageSwipeThreshold], or back to where it started otherwise. Distances are
 * measured from the down position, so a slow first frame (the next page composing and compiling
 * its shaders) can't swallow the swipe. Taps pass through untouched.
 */
private fun Modifier.swipesPager(pager: PagerState, scope: CoroutineScope): Modifier =
    pointerInput(pager) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val startPage = pager.currentPage
            var last = down.position.x
            var dragging = false
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                val x = change.position.x
                if (!dragging && abs(x - down.position.x) > viewConfiguration.touchSlop) {
                    dragging = true
                }
                if (dragging) {
                    change.consume()
                    pager.dispatchRawDelta(last - x)
                }
                last = x
                if (!change.pressed) break
            }
            if (dragging) {
                val dragged = last - down.position.x
                val step =
                    when {
                        dragged < -PageSwipeThreshold.toPx() -> 1
                        dragged > PageSwipeThreshold.toPx() -> -1
                        else -> 0
                    }
                val target = (startPage + step).coerceIn(0, Pages.lastIndex)
                scope.launch { pager.animateScrollToPage(target) }
            }
        }
    }

private class LabPage(
    val label: String,
    /** Whether the demo handles drags itself, so the pager may only swipe from its edges. */
    val ownsDrag: Boolean,
    val title: String,
    val lines: List<String>,
    val content: @Composable (time: () -> Float) -> Unit,
)

private val Pages =
    listOf(
        LabPage(
            "Holo",
            true,
            "Holo foil card",
            listOf(
                "Glare: `PointLight` · `specular` + `fresnel` · `convex`",
                "Foil: 2nd `PointLight` · `diffuse` × rainbow (`Modulate`)",
                "Both `LightPosition.Local` · swipe ← → to flip the deck, drag to tilt",
            ),
        ) {
            HoloCardDemo(it)
        },
        LabPage(
            "Flash",
            true,
            "Flash · HM05",
            listOf(
                "Torch: one `PointLight` at `LightPosition.Global` · long-press to grab",
                "Gen I from Room · scroll: cards light as they pass the torch",
                "Cards: `convex` · `diffuse` `Modulate` + `specular` `Plus`",
            ),
        ) {
            FlashPokedexDemo(it)
        },
        LabPage(
            "Who's that",
            false,
            "Who's that Pokémon?",
            listOf(
                "Hunt: 2 hard-edged `SpotLight`s, `LightPosition.Local`",
                "Reveal: `PointLight` flood + head-on `DirectionalLight`",
                "Stage: `flat` backdrop, `diffuse` × content (`Modulate`)",
            ),
        ) {
            WhosThatPokemonDemo(it)
        },
    )

/** Tappable page labels. */
@Composable
private fun PageIndicator(
    current: () -> Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .navigationBarsPadding()
            .padding(bottom = 12.dp)
            .background(Color.Black.copy(alpha = 0.65f), CircleShape)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Pages.forEachIndexed { i, page ->
            val selected = current() == i
            Text(
                page.label,
                style = MaterialTheme.typography.labelLarge,
                fontSize = 12.sp,
                color = if (selected) Color.Black else Color.White.copy(alpha = 0.75f),
                modifier =
                    Modifier.clip(CircleShape)
                        .background(if (selected) Color.White else Color.Transparent)
                        .clickable { onSelect(i) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}
