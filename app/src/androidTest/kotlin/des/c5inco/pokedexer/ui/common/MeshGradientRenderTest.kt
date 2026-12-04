package des.c5inco.pokedexer.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val MESH_TAG = "mesh"
private const val CHANNEL_TOLERANCE = 0.1f

@RunWith(AndroidJUnit4::class)
class MeshGradientRenderTest {
    @get:Rule val composeTestRule = createComposeRule()

    @Test
    fun meshGradientDrawsVertexColorsUntinted() {
        val meshColor = Color(0xFF5AC178)
        val row = { y: Float -> listOf(Offset(0f, y) to meshColor, Offset(1f, y) to meshColor) }
        composeTestRule.setContent {
            Box(
                Modifier.size(64.dp)
                    .testTag(MESH_TAG)
                    .meshGradient(points = listOf(row(0f), row(1f)), legacyResolution = 1)
            )
        }

        val pixels = composeTestRule.onNodeWithTag(MESH_TAG).captureToImage().toPixelMap()
        val center = pixels[pixels.width / 2, pixels.height / 2]

        assertTrue(
            "Expected mesh color $meshColor at the center but was $center",
            abs(center.red - meshColor.red) < CHANNEL_TOLERANCE &&
                abs(center.green - meshColor.green) < CHANNEL_TOLERANCE &&
                abs(center.blue - meshColor.blue) < CHANNEL_TOLERANCE,
        )
    }
}
