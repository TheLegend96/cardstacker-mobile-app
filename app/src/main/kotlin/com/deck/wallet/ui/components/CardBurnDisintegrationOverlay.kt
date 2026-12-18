package com.deck.wallet.ui.components

import android.graphics.Rect
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.deck.wallet.model.CardItem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * AGSL shader (API 33+) that organically burns the real rendered card pixels from bottom-center
 * upward with fractal noise, subtle heat-wave distortion, charred paper scorch, and an incandescent
 * white-gold-to-crimson glowing ember edge.
 */
private const val CARD_BURN_AGSL = """
uniform shader contents;
uniform float2 resolution;
uniform float progress;
uniform float time;
uniform float seed;

float hash21(float2 p) {
  p = fract(p * float2(123.34, 456.21));
  p += dot(p, p + 45.32);
  return fract(p.x * p.y);
}

float valueNoise(float2 p) {
  float2 i = floor(p);
  float2 f = fract(p);
  f = f * f * (3.0 - 2.0 * f);
  float a = hash21(i);
  float b = hash21(i + float2(1.0, 0.0));
  float c = hash21(i + float2(0.0, 1.0));
  float d = hash21(i + float2(1.0, 1.0));
  return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(float2 p) {
  float v = 0.0;
  float amp = 0.5;
  for (int i = 0; i < 4; i++) {
    v += amp * valueNoise(p);
    p = p * 2.03 + float2(17.1, 31.7);
    amp *= 0.5;
  }
  return v;
}

half4 main(float2 fragCoord) {
  float2 safeRes = max(resolution, float2(1.0));
  float2 uv = fragCoord / safeRes;

  float n = fbm(float2(uv.x * 4.8 + seed, uv.y * 4.0 + seed * 0.7));
  float micro = valueNoise(float2(uv.x * 16.0 - time * 1.1 + seed, uv.y * 12.0 + time * 1.6));
  float centeredX = abs(uv.x - 0.5) * 2.0;
  float ignitionLag = centeredX * centeredX * 0.25;

  float burnLine = (1.0 - uv.y) + ignitionLag + (n - 0.5) * 0.42 + (micro - 0.5) * 0.06;
  float burnFront = mix(-0.26, 1.54, progress);
  float d = burnLine - burnFront;

  // Fully consumed area disappears cleanly
  if (d < 0.0) {
    return half4(0.0);
  }

  // Subtle horizontal heat-shimmer right along the scorching zone
  float heatFactor = (1.0 - smoothstep(0.0, 0.14, d)) * smoothstep(0.02, 0.18, progress);
  float wobbleX = sin(uv.y * 48.0 - time * 15.0 + uv.x * 10.0) * 0.0045 * heatFactor * safeRes.x;
  float2 sampleCoord = clamp(fragCoord + float2(wobbleX, 0.0), float2(0.0), safeRes);
  half4 src = contents.eval(sampleCoord);

  if (src.a <= 0.002) {
    return half4(0.0);
  }

  // Unpremultiply so scorch/ember color blends accurately over card finishes
  float3 baseRgb = float3(src.rgb) / max(float(src.a), 0.001);

  // Flicker modulates the glowing rim temperature slightly
  float flicker = 0.88 + 0.22 * sin(time * 22.0 + uv.x * 18.0 + micro * 6.0);

  // Scorch darkening band ahead of the flame edge
  float scorchT = smoothstep(0.048, 0.145, d);
  float3 charRgb = float3(0.075, 0.032, 0.022);
  float3 col = mix(charRgb, baseRgb, scorchT);

  // Incandescent ember bands: deep crimson -> blazing orange -> gold -> white-hot lip
  float crimsonBand = (1.0 - smoothstep(0.022, 0.072, d)) * smoothstep(0.0, 0.012, d);
  float orangeBand = (1.0 - smoothstep(0.008, 0.042, d));
  float coreBand = (1.0 - smoothstep(0.0, 0.019, d));

  float3 crimson = float3(0.76, 0.12, 0.03);
  float3 orange = float3(1.0, 0.36, 0.06);
  float3 gold = float3(1.0, 0.80, 0.30);
  float3 whiteHot = float3(1.0, 0.98, 0.86);

  col = mix(col, crimson, clamp(crimsonBand * 0.95, 0.0, 1.0));
  col = mix(col, orange, clamp(orangeBand * flicker, 0.0, 1.0));
  col = mix(col, mix(gold, whiteHot, 1.0 - smoothstep(0.0, 0.009, d)), clamp(coreBand * flicker, 0.0, 1.0));

  // Keep alpha crisp along rounded corners, soft feather right on the vanishing edge
  float edgeAlpha = smoothstep(0.0, 0.006, d);
  float outA = float(src.a) * edgeAlpha;
  return half4(half3(clamp(col, 0.0, 1.0) * outA), half(outA));
}
"""

private data class BurnParticle(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  var sizePx: Float,
  var life: Float,
  var maxLife: Float,
  var flickerSeed: Float,
  val isAsh: Boolean,
)

private fun hash21Kt(px: Float, py: Float): Float {
  var fx = (px * 123.34f).let { it - floor(it) }
  var fy = (py * 456.21f).let { it - floor(it) }
  val d = fx * (fx + 45.32f) + fy * (fy + 45.32f)
  fx += d
  fy += d
  val prod = fx * fy
  return prod - floor(prod)
}

private fun valueNoiseKt(px: Float, py: Float): Float {
  val ix = floor(px)
  val iy = floor(py)
  var fx = px - ix
  var fy = py - iy
  fx = fx * fx * (3f - 2f * fx)
  fy = fy * fy * (3f - 2f * fy)
  val a = hash21Kt(ix, iy)
  val b = hash21Kt(ix + 1f, iy)
  val c = hash21Kt(ix, iy + 1f)
  val d = hash21Kt(ix + 1f, iy + 1f)
  return lerp(lerp(a, b, fx), lerp(c, d, fx), fy)
}

private fun fbmKt(px: Float, py: Float): Float {
  var x = px
  var y = py
  var v = 0f
  var amp = 0.5f
  repeat(4) {
    v += amp * valueNoiseKt(x, y)
    x = x * 2.03f + 17.1f
    y = y * 2.03f + 31.7f
    amp *= 0.5f
  }
  return v
}

/**
 * Computes the normalized y-coordinate (0 = top, 1 = bottom) where the burn front crosses column `u`
 * (0..1) at the given `progress` (0..1), matching the AGSL shader contour so flames and embers burst
 * straight off the glowing card rim.
 */
private fun burnContourNormalizedY(u: Float, progress: Float, seed: Float): Float {
  val burnFront = lerp(-0.26f, 1.54f, progress)
  val centeredX = abs(u - 0.5f) * 2f
  val ignitionLag = centeredX * centeredX * 0.25f
  // Estimate y near the front using 2 quick refinement steps
  var y = (1f - (burnFront - ignitionLag)).coerceIn(0f, 1f)
  repeat(2) {
    val n = fbmKt(u * 4.8f + seed, y * 4.0f + seed * 0.7f)
    y = (1f - (burnFront - ignitionLag - (n - 0.5f) * 0.42f))
  }
  return y
}

/**
 * Full-screen burning disintegration overlay for card deletion:
 * - Softly darkens the stage so white-gold fire and glowing embers read dramatically.
 * - Ignites at bottom-center like a match strike, climbs upward along a jagged fractal edge
 *   (GPU AGSL shader on API 33+, organic noise-path dissolve fallback on API 28–32).
 * - Renders swaying layered flame tongues and 160+ rising embers/ash drifting off the burn edge.
 * - Fades cleanly back to Deck's light canvas once the final sparks disappear.
 */
@Composable
fun CardBurnDisintegrationOverlay(
  card: CardItem,
  startRect: Rect?,
  totalCardsCount: Int,
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val seed = remember(card.id) { (card.id.hashCode() and 0x7FFF) / 100f + 1.37f }

  val scrimAlpha = remember(card.id) { Animatable(0f) }
  val liftProgress = remember(card.id) { Animatable(0f) }
  val burnProgress = remember(card.id) { Animatable(0f) }
  var elapsedSec by remember(card.id) { mutableFloatStateOf(0f) }

  val particles = remember(card.id) { ArrayList<BurnParticle>(190) }
  val rng = remember(card.id) { Random(card.id.hashCode()) }

  val burnShader =
    remember(card.id) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching { RuntimeShader(CARD_BURN_AGSL) }.getOrNull()
      } else {
        null
      }
    }

  LaunchedEffect(card.id) {
    // Beat 1: Dim stage softly and lift the card slightly forward for a clean view
    launch { scrimAlpha.animateTo(0.84f, tween(260, easing = CubicBezierEasing(0.3f, 0f, 0.2f, 1f))) }
    launch { liftProgress.animateTo(1f, tween(260, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))) }

    // Continuous frame clock driving flame flicker & ember physics
    val startNanos = withFrameNanos { it }
    val clockJob =
      launch {
        var lastNanos = startNanos
        while (true) {
          withFrameNanos { now ->
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.034f)
            lastNanos = now
            elapsedSec = (now - startNanos) / 1_000_000_000f

            // Step particle physics with gentle turbulent updraft
            val it = particles.iterator()
            while (it.hasNext()) {
              val p = it.next()
              p.life += dt
              if (p.life >= p.maxLife) {
                it.remove()
              } else {
                val swirl = sin(elapsedSec * 5.2f + p.flickerSeed) * (if (p.isAsh) 38f else 24f)
                p.vx += swirl * dt
                p.vy -= (if (p.isAsh) 22f else 56f) * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
              }
            }
          }
        }
      }

    // Beat 2: Strike match & burn organically from bottom-center upward
    delay(110L)
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    launch {
      delay(460L)
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      delay(480L)
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    burnProgress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 1520, easing = CubicBezierEasing(0.26f, 0.04f, 0.56f, 1f)),
    )

    // Beat 3: Let final embers twinkle upward while fading back to the clean light deck
    delay(180L)
    scrimAlpha.animateTo(0f, tween(380, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)))
    delay(80L)
    clockJob.cancel()
    onFinished()
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val viewportW = maxWidth.value
    val viewportH = maxHeight.value
    val viewportWPx = with(density) { maxWidth.toPx() }
    val viewportHPx = with(density) { maxHeight.toPx() }

    val logoHeightDp = if (viewportH <= 560f) 56f else 72f
    val logoTopBaseDp = if (viewportH <= 560f) 10f else 22f
    val logoSafeBottomDp = logoTopBaseDp + logoHeightDp + 16f
    val bottomDockReserve = if (viewportH <= 480f) 108f else 132f
    val available = max(160f, viewportH - logoSafeBottomDp - bottomDockReserve)
    val deckCardWidthDp = min(440f, min(viewportW * 0.87f, available / 1.24f))
    val deckCardHeightDp = deckCardWidthDp * 3f / 5f
    val maxSpreadDp = max(76f, available - deckCardHeightDp - 8f)
    val stackHeightForLayout =
      when (totalCardsCount) {
        1 -> deckCardHeightDp
        2 -> deckCardHeightDp + min(54f, maxSpreadDp * 0.38f)
        3 -> deckCardHeightDp + min(96f, maxSpreadDp * 0.58f)
        else -> deckCardHeightDp + min(maxSpreadDp, max(120f, deckCardHeightDp * 1.14f))
      }
    val fallbackFrontTopDp =
      if (totalCardsCount <= 3) {
        logoSafeBottomDp + (available - deckCardHeightDp) * 0.80f
      } else {
        val origin =
          (logoSafeBottomDp + (available - stackHeightForLayout) * 0.56f)
            .coerceAtLeast(logoSafeBottomDp)
        origin + (stackHeightForLayout - deckCardHeightDp)
      }

    val cardWidthPx = with(density) { deckCardWidthDp.dp.toPx() }
    val cardHeightPx = with(density) { deckCardHeightDp.dp.toPx() }

    val startCenterX = startRect?.exactCenterX()?.takeIf { it > 1f } ?: viewportWPx / 2f
    val startCenterY =
      startRect?.exactCenterY()?.takeIf { it > 1f }
        ?: with(density) { (fallbackFrontTopDp + deckCardHeightDp / 2f).dp.toPx() }

    val focusCenterX = viewportWPx / 2f
    val focusCenterY = viewportHPx * 0.48f

    val lift = liftProgress.value
    val centerX = lerp(startCenterX, focusCenterX, lift)
    val centerY = lerp(startCenterY, focusCenterY, lift)
    val scale = lerp(1f, 1.045f, lift)
    val topLeftX = centerX - (cardWidthPx * scale) / 2f
    val topLeftY = centerY - (cardHeightPx * scale) / 2f
    val scaledW = cardWidthPx * scale
    val scaledH = cardHeightPx * scale

    val progress = burnProgress.value
    val t = elapsedSec

    // Spawn sparks & ash directly along the live burn frontier
    LaunchedEffect((t * 60f).toInt(), progress) {
      if (progress in 0.04f..0.97f && particles.size < 185) {
        val burstCount = if (progress in 0.14f..0.82f) 5 else 3
        repeat(burstCount) {
          val u = rng.nextFloat() * 0.96f + 0.02f
          val ny = burnContourNormalizedY(u, progress, seed)
          if (ny in -0.02f..1.04f) {
            val sx = topLeftX + u * scaledW
            val sy = topLeftY + ny.coerceIn(0f, 1f) * scaledH
            val isAsh = rng.nextFloat() < 0.24f
            particles.add(
              BurnParticle(
                x = sx + (rng.nextFloat() - 0.5f) * 8f,
                y = sy + (rng.nextFloat() - 0.5f) * 6f,
                vx = (rng.nextFloat() - 0.5f) * (if (isAsh) 46f else 62f),
                vy = -(52f + rng.nextFloat() * (if (isAsh) 70f else 135f)),
                sizePx = with(density) { (if (isAsh) 1.4f + rng.nextFloat() * 2.0f else 1.1f + rng.nextFloat() * 2.3f).dp.toPx() },
                life = 0f,
                maxLife = if (isAsh) 0.9f + rng.nextFloat() * 0.8f else 0.45f + rng.nextFloat() * 0.7f,
                flickerSeed = rng.nextFloat() * 100f,
                isAsh = isAsh,
              ),
            )
          }
        }
      }
    }

    // Soft dark charcoal focus veil so bright white-gold fire & sparks look cinematic
    Box(
      modifier =
        Modifier
          .fillMaxSize()
          .background(Color(0xFF0A0909).copy(alpha = scrimAlpha.value)),
    )

    // Localized warm ambient glow right around the active burn front (never whole-screen)
    if (progress in 0.03f..0.95f) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val glowCenterY = topLeftY + burnContourNormalizedY(0.5f, progress, seed).coerceIn(0f, 1f) * scaledH
        val intensity = (sin(progress * PI.toFloat()).coerceIn(0f, 1f)) * (0.85f + 0.15f * sin(t * 17f))
        drawCircle(
          brush =
            Brush.radialGradient(
              colors =
                listOf(
                  Color(0xFFFF7A1F).copy(alpha = 0.24f * intensity),
                  Color(0xFFB91C0C).copy(alpha = 0.10f * intensity),
                  Color.Transparent,
                ),
              center = Offset(centerX, glowCenterY),
              radius = max(scaledW, scaledH) * 0.72f,
            ),
          radius = max(scaledW, scaledH) * 0.72f,
          center = Offset(centerX, glowCenterY),
        )
      }
    }

    // Real rendered card surface being eaten away by the fire
    val cardModifier =
      Modifier
        .offset { IntOffset((centerX - cardWidthPx / 2f).roundToInt(), (centerY - cardHeightPx / 2f).roundToInt()) }
        .width(deckCardWidthDp.dp)
        .aspectRatio(5f / 3f)
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && burnShader != null) {
            burnShader.setFloatUniform("resolution", cardWidthPx, cardHeightPx)
            burnShader.setFloatUniform("progress", progress)
            burnShader.setFloatUniform("time", t)
            burnShader.setFloatUniform("seed", seed)
            renderEffect =
              RenderEffect.createRuntimeShaderEffect(burnShader, "contents").asComposeRenderEffect()
          }
        }
        .clip(RoundedCornerShape(16.dp))

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && burnShader != null) {
      if (progress < 0.995f) {
        Box(modifier = cardModifier) {
          CardFrontFace(
            card = card,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    } else if (progress < 0.995f) {
      // API 28–32 fallback: clip real CardFrontFace with the same organic noise contour + glowing rim
      val contourPath = remember { Path() }
      val edgePath = remember { Path() }
      val samples = 44
      Box(
        modifier =
          Modifier
            .offset { IntOffset(topLeftX.roundToInt(), topLeftY.roundToInt()) }
            .width((deckCardWidthDp * scale).dp)
            .aspectRatio(5f / 3f)
            .clip(RoundedCornerShape(16.dp))
            .drawWithContent {
              contourPath.reset()
              edgePath.reset()
              contourPath.moveTo(0f, 0f)
              contourPath.lineTo(size.width, 0f)
              for (i in samples downTo 0) {
                val u = i / samples.toFloat()
                val ny = burnContourNormalizedY(u, progress, seed).coerceIn(-0.06f, 1.06f)
                contourPath.lineTo(u * size.width, ny * size.height)
              }
              contourPath.close()

              for (i in 0..samples) {
                val u = i / samples.toFloat()
                val ny = burnContourNormalizedY(u, progress, seed).coerceIn(-0.04f, 1.04f)
                val px = u * size.width
                val py = ny * size.height
                if (i == 0) edgePath.moveTo(px, py) else edgePath.lineTo(px, py)
              }

              clipPath(contourPath) {
                this@drawWithContent.drawContent()
                if (progress > 0.04f) {
                  drawPath(
                    path = edgePath,
                    color = Color(0xFF1E0904).copy(alpha = 0.95f),
                    style = Stroke(width = 20.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                  )
                }
              }
              if (progress > 0.04f) {
                drawPath(
                  path = edgePath,
                  color = Color(0xFFFF590D),
                  style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawPath(
                  path = edgePath,
                  color = Color(0xFFFFDF73),
                  style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
              }
            },
      ) {
        CardFrontFace(
          card = card,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }

    // Layered flickering flame tongues + 160+ rising embers & ash drifting off the burn front
    Canvas(modifier = Modifier.fillMaxSize()) {
      // Swaying ignition & crest flame tongues along visible burn columns
      if (progress in 0.02f..0.93f) {
        val flameStrength = (sin((progress / 0.93f) * PI.toFloat()).coerceIn(0f, 1f))
        val tongueSpecs = floatArrayOf(0.5f, 0.28f, 0.72f, 0.14f, 0.86f)
        tongueSpecs.forEachIndexed { idx, u ->
          val ny = burnContourNormalizedY(u, progress, seed)
          if (ny in 0.01f..1.03f) {
            val baseX = topLeftX + u * scaledW
            val baseY = topLeftY + ny.coerceIn(0f, 1f) * scaledH
            val heightScale = if (idx == 0) 1.0f else if (idx <= 2) 0.72f else 0.52f
            val flicker = 0.82f + 0.28f * sin(t * (16f + idx * 3.1f) + idx * 2.2f)
            val sway = sin(t * (9.5f + idx * 1.7f) + idx) * with(density) { 8.dp.toPx() }
            val flameH = with(density) { (64f * heightScale * flicker * flameStrength).dp.toPx() }
            val flameW = with(density) { (22f * heightScale * (0.9f + 0.1f * flicker)).dp.toPx() }

            val outerFlame =
              Path().apply {
                moveTo(baseX - flameW, baseY + flameW * 0.28f)
                quadraticTo(baseX - flameW * 0.65f, baseY - flameH * 0.45f, baseX + sway, baseY - flameH)
                quadraticTo(baseX + flameW * 0.65f, baseY - flameH * 0.45f, baseX + flameW, baseY + flameW * 0.28f)
                close()
              }
            drawPath(
              path = outerFlame,
              brush =
                Brush.verticalGradient(
                  colors =
                    listOf(
                      Color.Transparent,
                      Color(0xFFE0390B).copy(alpha = 0.45f * flameStrength),
                      Color(0xFFFF7A14).copy(alpha = 0.78f * flameStrength),
                      Color(0xFFFFDC6E).copy(alpha = 0.85f * flameStrength),
                    ),
                  startY = baseY - flameH,
                  endY = baseY + flameW * 0.28f,
                ),
            )

            val innerH = flameH * 0.58f
            val innerW = flameW * 0.46f
            val innerFlame =
              Path().apply {
                moveTo(baseX - innerW, baseY + innerW * 0.2f)
                quadraticTo(baseX - innerW * 0.4f, baseY - innerH * 0.5f, baseX + sway * 0.55f, baseY - innerH)
                quadraticTo(baseX + innerW * 0.4f, baseY - innerH * 0.5f, baseX + innerW, baseY + innerW * 0.2f)
                close()
              }
            drawPath(
              path = innerFlame,
              brush =
                Brush.verticalGradient(
                  colors =
                    listOf(
                      Color(0xFFFFD966).copy(alpha = 0.0f),
                      Color(0xFFFFEA94).copy(alpha = 0.85f * flameStrength),
                      Color(0xFFFFFBEA).copy(alpha = 0.96f * flameStrength),
                    ),
                  startY = baseY - innerH,
                  endY = baseY + innerW * 0.2f,
                ),
            )
          }
        }
      }

      // Draw sparks, glowing embers, and soft rising ash particles
      for (i in particles.indices) {
        val p = particles[i]
        val lifeRatio = (p.life / p.maxLife).coerceIn(0f, 1f)
        val fade = (1f - lifeRatio).pow(1.4f)
        val twinkle = if (p.isAsh) 1f else (0.55f + 0.45f * sin(t * 28f + p.flickerSeed)).coerceIn(0.2f, 1f)
        val color =
          when {
            p.isAsh -> Color(0xFF3E3532).copy(alpha = fade * 0.58f)
            lifeRatio < 0.25f -> Color(0xFFFFF8D6).copy(alpha = fade * twinkle)
            lifeRatio < 0.58f -> Color(0xFFFFB238).copy(alpha = fade * twinkle)
            else -> Color(0xFFE64612).copy(alpha = fade * twinkle * 0.85f)
          }
        drawCircle(
          color = color,
          radius = p.sizePx * (if (p.isAsh) 1f else (1f - lifeRatio * 0.45f)),
          center = Offset(p.x, p.y),
        )
      }
    }
  }
}
