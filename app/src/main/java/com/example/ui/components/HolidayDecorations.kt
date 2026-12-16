package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HolidayCrimson
import com.example.ui.theme.HolidayEmeraldLight
import com.example.ui.theme.HolidayGold
import com.example.ui.theme.HolidayGoldBright
import com.example.ui.theme.HolidayGoldText
import com.example.ui.theme.HolidayRose
import com.example.ui.theme.HolidaySky
import com.example.ui.theme.SnowWhite
import com.example.ui.theme.WinterNightBg
import com.example.ui.theme.WinterPineTop
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class StarSpec(
    val xFraction: Float,
    val yFraction: Float,
    val radius: Float,
    val phase: Float
)

private data class SnowflakeSpec(
    var xFraction: Float,
    var yFraction: Float,
    val radius: Float,
    val speedY: Float,
    val drift: Float,
    var phase: Float,
    val alpha: Float
)

/**
 * Full-screen Holiday Winter Night background featuring:
 * - Midnight sky radial gradient, glowing moon, and twinkling stars
 * - Animated Santa Claus riding his sleigh pulled by Rudolph & reindeer from side to side across the sky
 *   with a shimmering golden stardust trail
 * - Snowy rolling hills and evergreen pine silhouettes along the horizon
 */
@Composable
fun HolidayNightSkyBackground(
    festiveEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val stars = remember {
        List(44) {
            StarSpec(
                xFraction = Random.nextFloat(),
                yFraction = Random.nextFloat() * 0.56f,
                radius = Random.nextFloat() * 2.1f + 0.9f,
                phase = Random.nextFloat() * (2f * PI.toFloat())
            )
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "holiday_sky")
    val twinkleTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_twinkle"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Deep Winter Night Sky Gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF071526),
                    WinterPineTop,
                    WinterNightBg
                )
            )
        )

        // Subtle northern lights emerald-teal shimmer
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x2810B981), Color.Transparent),
                center = Offset(w * 0.25f, h * 0.14f),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * 0.25f, h * 0.14f)
        )

        // 2. Glowing Winter Moon
        val moonCenter = Offset(w * 0.82f, h * 0.13f)
        val moonRadius = (w * 0.065f).coerceIn(24f, 44f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x55FEF3C7), Color(0x18FBBF24), Color.Transparent),
                center = moonCenter,
                radius = moonRadius * 3.1f
            ),
            radius = moonRadius * 3.1f,
            center = moonCenter
        )
        drawCircle(color = Color(0xFFFEF9C3), radius = moonRadius, center = moonCenter)
        drawCircle(color = Color(0x22D97706), radius = moonRadius * 0.24f, center = moonCenter + Offset(-moonRadius * 0.28f, -moonRadius * 0.15f))
        drawCircle(color = Color(0x1AD97706), radius = moonRadius * 0.18f, center = moonCenter + Offset(moonRadius * 0.25f, moonRadius * 0.2f))

        // 3. Twinkling Stars
        stars.forEach { star ->
            val alpha = 0.25f + 0.65f * ((sin(twinkleTime + star.phase) + 1f) * 0.5f)
            drawCircle(
                color = SnowWhite.copy(alpha = alpha),
                radius = star.radius,
                center = Offset(w * star.xFraction, h * star.yFraction)
            )
        }

        // 4. Distant Snowy Hills & Pine Trees Silhouette along Bottom Horizon
        val hillPathBack = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.87f)
            quadraticTo(w * 0.28f, h * 0.80f, w * 0.55f, h * 0.86f)
            quadraticTo(w * 0.82f, h * 0.91f, w, h * 0.83f)
            lineTo(w, h)
            close()
        }
        drawPath(hillPathBack, color = Color(0xFF0A1F28))

        // Evergreen Pine Silhouettes on the ridge
        val treePositions = listOf(0.08f, 0.16f, 0.23f, 0.74f, 0.83f, 0.92f)
        treePositions.forEachIndexed { idx, xFrac ->
            val treeX = w * xFrac
            val treeBaseY = h * (if (idx < 3) 0.86f else 0.88f)
            val treeH = (32f + (idx % 3) * 14f) * (w / 420f).coerceIn(0.8f, 1.3f)
            drawPineTreeSilhouette(Offset(treeX, treeBaseY), treeH)
        }

        val hillPathFront = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.93f)
            quadraticTo(w * 0.35f, h * 0.88f, w * 0.68f, h * 0.94f)
            quadraticTo(w * 0.88f, h * 0.97f, w, h * 0.91f)
            lineTo(w, h)
            close()
        }
        drawPath(hillPathFront, color = Color(0xFF06131D))
    }
}

/**
 * Big, prominent non-blocking foreground flyover of Santa Claus riding his sleigh
 * pulled by Rudolph & Dasher across the screen from one side to the other.
 * Touch-passthrough so it never interferes with cards or buttons.
 */
@Composable
fun SantaSleighFlyoverOverlay(
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    val infiniteTransition = rememberInfiniteTransition(label = "big_santa_flyover")
    val sleighCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 19000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "santa_sleigh_cycle"
    )
    val gallopPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "reindeer_gallop"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val goingRight = sleighCycle < 0.5f
        val legProgress = if (goingRight) sleighCycle * 2f else (sleighCycle - 0.5f) * 2f
        val sleighX = if (goingRight) {
            -w * 0.62f + legProgress * (w * 2.24f)
        } else {
            w * 1.62f - legProgress * (w * 2.24f)
        }
        val baseAltitude = if (goingRight) h * 0.165f else h * 0.215f
        val bobY = sin(legProgress * 4f * PI.toFloat()) * (h * 0.022f)
        val sleighY = baseAltitude + bobY
        val dir = if (goingRight) 1f else -1f
        // Extra-big, unmistakable Santa & sleigh scale
        val unit = (w / 155f).coerceIn(2.6f, 6.2f)

        drawSantaAndReindeer(
            origin = Offset(sleighX, sleighY),
            dir = dir,
            unit = unit,
            gallopPhase = gallopPhase
        )
    }
}

private fun DrawScope.drawSantaAndReindeer(
    origin: Offset,
    dir: Float,
    unit: Float,
    gallopPhase: Float
) {
    // Soft warm magical aura behind the big sleigh
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x36FBBF24), Color(0x14DC2626), Color.Transparent),
            center = Offset(origin.x + dir * 8f * unit, origin.y - 6f * unit),
            radius = 52f * unit
        ),
        radius = 52f * unit,
        center = Offset(origin.x + dir * 8f * unit, origin.y - 6f * unit)
    )

    // Lush shimmering golden stardust trail behind the sleigh
    for (i in 1..18) {
        val trailDist = i * 10.5f * unit
        val trailX = origin.x - dir * (30f * unit + trailDist)
        val trailY = origin.y + sin(gallopPhase - i * 0.5f) * 6.5f * unit + (i * 0.55f * unit)
        val alpha = (1f - i / 19f) * 0.86f
        drawCircle(
            color = if (i % 2 == 0) HolidayGoldBright.copy(alpha = alpha) else SnowWhite.copy(alpha = alpha * 0.9f),
            radius = (4.2f - i * 0.17f).coerceAtLeast(1.2f) * unit,
            center = Offset(trailX, trailY)
        )
        if (i % 3 == 0) {
            drawCircle(
                color = HolidayGold.copy(alpha = alpha * 0.55f),
                radius = 2.1f * unit,
                center = Offset(trailX, trailY - 6f * unit)
            )
        }
    }

    // Golden sleigh runners & struts
    val runnerStart = Offset(origin.x - dir * 32f * unit, origin.y + 15f * unit)
    val runnerEnd = Offset(origin.x + dir * 28f * unit, origin.y + 15f * unit)
    drawLine(
        color = HolidayGold,
        start = runnerStart,
        end = runnerEnd,
        strokeWidth = 3.2f * unit,
        cap = StrokeCap.Round
    )
    // Curled front tip of sleigh runner
    drawLine(
        color = HolidayGoldBright,
        start = runnerEnd,
        end = Offset(runnerEnd.x + dir * 9f * unit, runnerEnd.y - 8f * unit),
        strokeWidth = 2.8f * unit,
        cap = StrokeCap.Round
    )
    // Support struts linking runners to sleigh body
    drawLine(
        color = HolidayGold,
        start = Offset(origin.x - dir * 16f * unit, origin.y + 15f * unit),
        end = Offset(origin.x - dir * 16f * unit, origin.y + 9f * unit),
        strokeWidth = 2.2f * unit
    )
    drawLine(
        color = HolidayGold,
        start = Offset(origin.x + dir * 15f * unit, origin.y + 15f * unit),
        end = Offset(origin.x + dir * 15f * unit, origin.y + 9f * unit),
        strokeWidth = 2.2f * unit
    )

    // Overflowing Gift Sack & Wrapped Holiday Presents behind Santa
    drawCircle(
        color = Color(0xFF92400E),
        radius = 12f * unit,
        center = Offset(origin.x - dir * 15f * unit, origin.y - 9f * unit)
    )
    // Emerald wrapped gift
    drawRoundRect(
        color = HolidayEmeraldLight,
        topLeft = Offset(origin.x - dir * 22f * unit - 4.5f * unit, origin.y - 23f * unit),
        size = Size(9.5f * unit, 9.5f * unit),
        cornerRadius = CornerRadius(1.8f * unit)
    )
    drawLine(
        color = HolidayGoldBright,
        start = Offset(origin.x - dir * 22f * unit + 0.25f * unit, origin.y - 23f * unit),
        end = Offset(origin.x - dir * 22f * unit + 0.25f * unit, origin.y - 13.5f * unit),
        strokeWidth = 1.6f * unit
    )
    // Sky-blue wrapped gift
    drawRoundRect(
        color = HolidaySky,
        topLeft = Offset(origin.x - dir * 12f * unit - 3.5f * unit, origin.y - 21f * unit),
        size = Size(8f * unit, 8f * unit),
        cornerRadius = CornerRadius(1.6f * unit)
    )
    drawLine(
        color = HolidayRose,
        start = Offset(origin.x - dir * 12f * unit + 0.5f * unit, origin.y - 21f * unit),
        end = Offset(origin.x - dir * 12f * unit + 0.5f * unit, origin.y - 13f * unit),
        strokeWidth = 1.4f * unit
    )

    // Big Santa Claus sitting proudly in the sleigh
    val santaBody = Offset(origin.x + dir * 3f * unit, origin.y - 11f * unit)
    // Red coat torso
    drawCircle(color = HolidayCrimson, radius = 11f * unit, center = santaBody)
    // Black leather belt & golden buckle
    drawLine(
        color = Color(0xFF111827),
        start = Offset(santaBody.x - 10f * unit, santaBody.y + 2f * unit),
        end = Offset(santaBody.x + 10f * unit, santaBody.y + 2f * unit),
        strokeWidth = 2.8f * unit
    )
    drawRoundRect(
        color = HolidayGoldBright,
        topLeft = Offset(santaBody.x + dir * 2f * unit - 2.4f * unit, santaBody.y - 0.4f * unit),
        size = Size(4.8f * unit, 4.8f * unit),
        cornerRadius = CornerRadius(0.8f * unit)
    )
    // White fur coat collar
    drawLine(
        color = SnowWhite,
        start = Offset(santaBody.x - 6.5f * unit, santaBody.y - 8.5f * unit),
        end = Offset(santaBody.x + 6.5f * unit, santaBody.y - 8.5f * unit),
        strokeWidth = 3.2f * unit,
        cap = StrokeCap.Round
    )
    // Santa's raised arm holding the golden reins
    val santaHand = Offset(origin.x + dir * 17f * unit, origin.y - 14f * unit)
    drawLine(
        color = HolidayCrimson,
        start = Offset(santaBody.x + dir * 5f * unit, santaBody.y - 4f * unit),
        end = santaHand,
        strokeWidth = 4.6f * unit,
        cap = StrokeCap.Round
    )
    drawCircle(color = SnowWhite, radius = 2.6f * unit, center = santaHand)

    // Santa Head, Rosy Cheek, Eye, Fluffy Beard & Hat
    val santaHead = Offset(origin.x + dir * 4f * unit, origin.y - 25f * unit)
    drawCircle(color = Color(0xFFFDE2C6), radius = 6.8f * unit, center = santaHead)
    // Eye & rosy cheek
    drawCircle(
        color = Color(0xFF1F2937),
        radius = 1.15f * unit,
        center = santaHead + Offset(dir * 2.8f * unit, -1.2f * unit)
    )
    drawCircle(
        color = Color(0x99F43F5E),
        radius = 1.8f * unit,
        center = santaHead + Offset(dir * 3.8f * unit, 1.0f * unit)
    )
    // Big fluffy white beard
    drawCircle(
        color = SnowWhite,
        radius = 5.4f * unit,
        center = santaHead + Offset(dir * 3.2f * unit, 4.4f * unit)
    )
    drawCircle(
        color = SnowWhite,
        radius = 4.0f * unit,
        center = santaHead + Offset(dir * 0.8f * unit, 5.2f * unit)
    )
    // Classic red Santa Hat with white fur trim & pom-pom
    val hatPath = Path().apply {
        moveTo(santaHead.x - dir * 7.5f * unit, santaHead.y - 3.5f * unit)
        lineTo(santaHead.x + dir * 6.5f * unit, santaHead.y - 3.5f * unit)
        lineTo(santaHead.x - dir * 11f * unit, santaHead.y - 15f * unit)
        close()
    }
    drawPath(hatPath, color = HolidayCrimson)
    drawLine(
        color = SnowWhite,
        start = Offset(santaHead.x - dir * 7.5f * unit, santaHead.y - 3.5f * unit),
        end = Offset(santaHead.x + dir * 6.5f * unit, santaHead.y - 3.5f * unit),
        strokeWidth = 3.0f * unit,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = SnowWhite,
        radius = 3.0f * unit,
        center = Offset(santaHead.x - dir * 11.5f * unit, santaHead.y - 15f * unit)
    )

    // Ornate Crimson & Gold Sleigh Body (drawn cleanly around lower torso & sack)
    val sleighPath = Path().apply {
        moveTo(origin.x - dir * 31f * unit, origin.y - 8f * unit)
        lineTo(origin.x - dir * 24f * unit, origin.y + 10.5f * unit)
        lineTo(origin.x + dir * 23f * unit, origin.y + 10.5f * unit)
        lineTo(origin.x + dir * 29f * unit, origin.y - 5f * unit)
        lineTo(origin.x + dir * 10f * unit, origin.y - 2f * unit)
        lineTo(origin.x - dir * 9f * unit, origin.y - 12f * unit)
        close()
    }
    drawPath(sleighPath, color = HolidayCrimson)
    drawPath(sleighPath, color = HolidayGoldBright, style = Stroke(width = 2.0f * unit))
    // Golden trim stripe along sleigh side
    drawLine(
        color = HolidayGold,
        start = Offset(origin.x - dir * 23f * unit, origin.y + 3f * unit),
        end = Offset(origin.x + dir * 21f * unit, origin.y + 3f * unit),
        strokeWidth = 1.8f * unit,
        cap = StrokeCap.Round
    )

    // Golden Reins connecting Santa's hand & sleigh to two big flying reindeer
    val deer1Center = Offset(origin.x + dir * 56f * unit, origin.y - 2f * unit + sin(gallopPhase) * 3.8f * unit)
    val deer2Center = Offset(origin.x + dir * 92f * unit, origin.y - 6f * unit + cos(gallopPhase) * 4.2f * unit)

    drawLine(
        color = HolidayGoldBright.copy(alpha = 0.9f),
        start = santaHand,
        end = deer1Center + Offset(dir * 6f * unit, -6f * unit),
        strokeWidth = 1.6f * unit
    )
    drawLine(
        color = HolidayGold.copy(alpha = 0.85f),
        start = Offset(origin.x + dir * 24f * unit, origin.y - 1f * unit),
        end = deer1Center,
        strokeWidth = 1.5f * unit
    )
    drawLine(
        color = HolidayGoldBright.copy(alpha = 0.88f),
        start = deer1Center,
        end = deer2Center,
        strokeWidth = 1.6f * unit
    )

    // Draw Reindeer 1 (Dasher) & Lead Reindeer 2 (Rudolph with big glowing red nose!)
    drawReindeer(deer1Center, dir, unit, gallopPhase, isRudolph = false)
    drawReindeer(deer2Center, dir, unit, gallopPhase + 1.2f, isRudolph = true)
}

private fun DrawScope.drawReindeer(
    center: Offset,
    dir: Float,
    unit: Float,
    phase: Float,
    isRudolph: Boolean
) {
    val deerBrown = Color(0xFFB45309)
    val deerLight = Color(0xFFD97706)
    val legSwing = sin(phase) * 5.2f * unit

    // Tail
    drawCircle(
        color = SnowWhite.copy(alpha = 0.9f),
        radius = 2.4f * unit,
        center = Offset(center.x - dir * 11.5f * unit, center.y - 2.5f * unit)
    )
    // Body
    drawRoundRect(
        color = deerBrown,
        topLeft = Offset(center.x - 11.5f * unit, center.y - 5f * unit),
        size = Size(23f * unit, 10f * unit),
        cornerRadius = CornerRadius(5f * unit)
    )
    // Warm saddle/belly highlight
    drawRoundRect(
        color = deerLight.copy(alpha = 0.55f),
        topLeft = Offset(center.x - 6f * unit, center.y - 2.5f * unit),
        size = Size(12f * unit, 5f * unit),
        cornerRadius = CornerRadius(3f * unit)
    )
    // Neck & Head
    val headCenter = Offset(center.x + dir * 12.5f * unit, center.y - 9.5f * unit)
    drawLine(
        color = deerBrown,
        start = Offset(center.x + dir * 8f * unit, center.y - 1.5f * unit),
        end = headCenter,
        strokeWidth = 5f * unit,
        cap = StrokeCap.Round
    )
    // Festive crimson & gold jingle-bell collar
    drawLine(
        color = HolidayCrimson,
        start = Offset(center.x + dir * 6.5f * unit, center.y - 4.5f * unit),
        end = Offset(center.x + dir * 11.5f * unit, center.y - 2.5f * unit),
        strokeWidth = 2.6f * unit,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = HolidayGoldBright,
        radius = 1.6f * unit,
        center = Offset(center.x + dir * 10.5f * unit, center.y - 1.8f * unit)
    )
    drawCircle(color = deerBrown, radius = 5.0f * unit, center = headCenter)
    // Eye
    drawCircle(
        color = Color(0xFF111827),
        radius = 1.0f * unit,
        center = headCenter + Offset(dir * 2.0f * unit, -1.0f * unit)
    )

    // Branching Antlers
    drawLine(
        color = HolidayGoldText,
        start = headCenter + Offset(-dir * 1f * unit, -3.5f * unit),
        end = headCenter + Offset(-dir * 5f * unit, -12.5f * unit),
        strokeWidth = 1.7f * unit,
        cap = StrokeCap.Round
    )
    drawLine(
        color = HolidayGoldText,
        start = headCenter + Offset(-dir * 3f * unit, -7.8f * unit),
        end = headCenter + Offset(dir * 1.5f * unit, -12.5f * unit),
        strokeWidth = 1.5f * unit,
        cap = StrokeCap.Round
    )

    // Prancing Legs
    drawLine(
        color = deerBrown,
        start = Offset(center.x + dir * 7f * unit, center.y + 3.5f * unit),
        end = Offset(center.x + dir * (9.5f * unit) + legSwing, center.y + 13f * unit),
        strokeWidth = 2.4f * unit,
        cap = StrokeCap.Round
    )
    drawLine(
        color = deerBrown,
        start = Offset(center.x - dir * 7f * unit, center.y + 3.5f * unit),
        end = Offset(center.x - dir * (9.5f * unit) - legSwing, center.y + 13f * unit),
        strokeWidth = 2.4f * unit,
        cap = StrokeCap.Round
    )

    // Rudolph's bright glowing red nose!
    if (isRudolph) {
        val nose = headCenter + Offset(dir * 5.2f * unit, 0.5f * unit)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xBBFF2222), Color(0x44FF3B30), Color.Transparent),
                center = nose,
                radius = 13f * unit
            ),
            radius = 13f * unit,
            center = nose
        )
        drawCircle(color = Color(0xFFFF3B30), radius = 2.8f * unit, center = nose)
    }
}

private fun DrawScope.drawPineTreeSilhouette(base: Offset, height: Float) {
    val halfW = height * 0.42f
    val path = Path().apply {
        moveTo(base.x, base.y - height)
        lineTo(base.x - halfW * 0.65f, base.y - height * 0.52f)
        lineTo(base.x - halfW * 0.35f, base.y - height * 0.52f)
        lineTo(base.x - halfW, base.y)
        lineTo(base.x + halfW, base.y)
        lineTo(base.x + halfW * 0.35f, base.y - height * 0.52f)
        lineTo(base.x + halfW * 0.65f, base.y - height * 0.52f)
        close()
    }
    drawPath(path, color = Color(0xFF0E2A23))
}

/**
 * Lightweight, non-blocking falling snowflakes foreground overlay.
 */
@Composable
fun HolidaySnowfallOverlay(
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    val flakes = remember {
        List(38) {
            SnowflakeSpec(
                xFraction = Random.nextFloat(),
                yFraction = Random.nextFloat(),
                radius = Random.nextFloat() * 3.2f + 1.5f,
                speedY = Random.nextFloat() * 0.055f + 0.025f,
                drift = (Random.nextFloat() - 0.5f) * 0.015f,
                phase = Random.nextFloat() * (2f * PI.toFloat()),
                alpha = Random.nextFloat() * 0.48f + 0.22f
            )
        }
    }
    var frameTick by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(enabled) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                    flakes.forEach { f ->
                        f.yFraction += f.speedY * dt
                        f.phase += 1.4f * dt
                        f.xFraction += (sin(f.phase) * 0.014f + f.drift) * dt
                        if (f.yFraction > 1.03f) {
                            f.yFraction = -0.03f
                            f.xFraction = Random.nextFloat()
                        }
                        if (f.xFraction > 1.02f) f.xFraction = -0.02f
                        if (f.xFraction < -0.02f) f.xFraction = 1.02f
                    }
                    frameTick += dt
                }
                lastNanos = now
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Reference frameTick so Compose invalidates draw on each frame
        if (frameTick >= 0f) {
            flakes.forEach { f ->
                drawCircle(
                    color = SnowWhite.copy(alpha = f.alpha),
                    radius = f.radius,
                    center = Offset(size.width * f.xFraction, size.height * f.yFraction)
                )
            }
        }
    }
}

/**
 * Twinkling festive string light garland displayed beneath the top navigation bar.
 */
@Composable
fun TwinklingStringLightsGarland(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val bulbColors = remember {
        listOf(
            HolidayRose,
            HolidayGold,
            HolidayEmeraldLight,
            HolidaySky,
            HolidayRose,
            HolidayGold,
            HolidayEmeraldLight,
            HolidayRose,
            HolidayGold,
            HolidayEmeraldLight,
            HolidaySky,
            HolidayRose
        )
    }
    val infiniteTransition = rememberInfiniteTransition(label = "garland")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "garland_phase"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        bulbColors.forEachIndexed { idx, color ->
            Canvas(modifier = Modifier.weight(1f).height(14.dp)) {
                val glow = 0.45f + 0.55f * ((sin(phase + idx * 0.65f) + 1f) * 0.5f)
                val cx = size.width / 2f
                val cy = size.height * 0.6f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = glow * 0.55f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = 12f
                    ),
                    radius = 12f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = color.copy(alpha = glow),
                    radius = 4.5f,
                    center = Offset(cx, cy)
                )
            }
        }
    }
}
