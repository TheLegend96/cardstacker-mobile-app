package com.deck.wallet.ui.components

import android.graphics.Rect
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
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
 * Volumetric domain-warped fBm fire & disintegration AGSL shader (API 33+):
 * - Runs on an expanded transparent bounds box (+96dp headroom above, +24dp sides/bottom)
 *   so real fluid flames curl and lick UPWARD off the burning card into open air with zero clipping.
 * - Uses strict rounded-rectangle SDF masking on the card pixels so zero rectangular seams appear.
 * - Uses advected multi-octave domain-warped noise + blackbody color ramp (crimson -> orange ->
 *   molten gold -> incandescent white) — zero circles, zero dots, zero WebView/Three.js overhead.
 */
private const val VOLUMETRIC_BURN_AGSL = """
uniform shader contents;
uniform float2 cardOffset;
uniform float2 cardSize;
uniform float cornerRadius;
uniform float progress;
uniform float time;
uniform float seed;

float hash21(float2 p) {
  p = fract(p * float2(127.1, 311.7));
  p += dot(p, p + 34.53);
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
  float amp = 0.52;
  for (int i = 0; i < 4; i++) {
    v += amp * valueNoise(p);
    p = p * 2.04 + float2(13.7, 29.3);
    amp *= 0.49;
  }
  return v;
}

float sdRoundedBox(float2 p, float2 b, float r) {
  float2 q = abs(p) - b + float2(r);
  return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - r;
}

float3 blackbodyFire(float heat) {
  float3 darkRed = float3(0.42, 0.04, 0.01);
  float3 crimson = float3(0.82, 0.14, 0.02);
  float3 orange = float3(1.0, 0.44, 0.05);
  float3 gold = float3(1.0, 0.80, 0.24);
  float3 whiteHot = float3(1.0, 0.97, 0.84);

  float3 col = mix(darkRed, crimson, smoothstep(0.0, 0.28, heat));
  col = mix(col, orange, smoothstep(0.24, 0.54, heat));
  col = mix(col, gold, smoothstep(0.50, 0.78, heat));
  col = mix(col, whiteHot, smoothstep(0.75, 1.0, heat));
  return col;
}

half4 main(float2 fragCoord) {
  float2 safeCard = max(cardSize, float2(1.0));
  float2 local = fragCoord - cardOffset;
  float2 uv = local / safeCard;

  // Compute organic jagged burn frontier across card space
  float n = fbm(float2(uv.x * 4.8 + seed, uv.y * 4.0 + seed * 0.7));
  float micro = valueNoise(float2(uv.x * 16.0 - time * 1.4 + seed, uv.y * 12.0 + time * 1.7));
  float centeredX = abs(uv.x - 0.5) * 2.0;
  float ignitionLag = centeredX * centeredX * 0.20;
  float burnLine = (1.0 - uv.y) + ignitionLag + (n - 0.5) * 0.34 + (micro - 0.5) * 0.045;
  float burnFront = mix(-0.22, 1.58, progress);
  float d = burnLine - burnFront;

  // 1) Evaluate unburned card pixels (strictly rounded-rect masked)
  float boxDist = sdRoundedBox(local - safeCard * 0.5, safeCard * 0.5, cornerRadius);
  float insideCard = 1.0 - smoothstep(-0.6, 0.6, boxDist);

  float3 cardRgb = float3(0.0);
  float cardA = 0.0;
  if (insideCard > 0.002 && d > 0.0) {
    half4 src = contents.eval(fragCoord);
    if (src.a > 0.01) {
      float3 baseRgb = clamp(float3(src.rgb) / max(float(src.a), 0.01), 0.0, 1.0);
      float activeBurn = smoothstep(0.0, 0.05, progress);

      // Narrow warm scorch right behind the glowing lip
      float scorchT = smoothstep(0.040, 0.125, d);
      float3 charRgb = float3(0.08, 0.032, 0.020);
      cardRgb = mix(charRgb, baseRgb, mix(1.0, scorchT, activeBurn));

      // Glowing ember rim along the charred edge
      float rimCrimson = (1.0 - smoothstep(0.016, 0.062, d)) * activeBurn;
      float rimHot = (1.0 - smoothstep(0.0, 0.024, d)) * activeBurn;
      cardRgb = mix(cardRgb, float3(0.75, 0.11, 0.02), clamp(rimCrimson * 0.90, 0.0, 1.0));
      cardRgb = mix(cardRgb, float3(1.0, 0.64, 0.14), clamp(rimHot * 0.95, 0.0, 1.0));

      float edgeFade = smoothstep(0.0, 0.012, d);
      cardA = float(src.a) * insideCard * edgeFade;
    }
  }

  // 2) Volumetric domain-warped fluid fire sheet rising upward off the exact burn contour
  float flameEnv = smoothstep(0.0, 0.08, progress) * (1.0 - smoothstep(0.84, 0.99, progress));
  // Horizontal window fades smoothly just outside card sides so flames never clip sharply
  float sideMask = smoothstep(-0.08, 0.04, uv.x) * (1.0 - smoothstep(0.96, 1.08, uv.x));

  // Domain-warped turbulence scrolling rapidly upward like real heated air
  float2 flowBase = float2(uv.x * 5.6 + seed * 0.9, uv.y * 3.4 + time * 2.1);
  float warpX = fbm(flowBase + float2(0.0, 1.7)) - 0.5;
  float warpY = fbm(flowBase + float2(4.3, -time * 0.9)) - 0.5;
  float2 turbUv = float2(uv.x * 7.2 + warpX * 1.45, uv.y * 3.6 + time * 3.3 + warpY * 0.8);
  float flameNoise = fbm(turbUv + float2(seed * 1.3, 0.0));
  float lickNoise = fbm(float2(uv.x * 11.0 - warpX * 1.8, uv.y * 4.8 + time * 4.4));

  // Flame sits tightly around d=0 and licks UPWARD (d > 0, smaller uv.y) into open air above card
  float flameReach = mix(0.18, 0.56, clamp(flameNoise * 0.85 + lickNoise * 0.35, 0.0, 1.0));
  float verticalShape = smoothstep(-0.065, 0.015, d) * (1.0 - smoothstep(0.010, flameReach, d));
  float densityRaw = verticalShape * (flameNoise * 0.72 + lickNoise * 0.56) * sideMask * flameEnv;
  float flameHeat = clamp((densityRaw - 0.14) * 1.65, 0.0, 1.0);
  float flameA = clamp(smoothstep(0.02, 0.42, flameHeat) * 0.96, 0.0, 1.0);

  // Taper slightly cooler at extreme top wisps, hotter right on the burning edge
  float edgeBoost = (1.0 - smoothstep(0.0, 0.055, abs(d))) * sideMask * flameEnv;
  float finalHeat = clamp(flameHeat * 0.88 + edgeBoost * 0.42, 0.0, 1.0);
  float3 flameRgb = blackbodyFire(finalHeat);

  // Premultiplied source-over composition: glowing fluid fire naturally rides OVER the card & empty air
  float outA = flameA + cardA * (1.0 - flameA);
  if (outA <= 0.002) {
    return half4(0.0);
  }
  float3 outPremul = flameRgb * flameA + (cardRgb * cardA) * (1.0 - flameA);
  return half4(half3(clamp(outPremul, 0.0, 1.0)), half(outA));
}
"""

private data class EmberFleck(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  var lengthPx: Float,
  var life: Float,
  var maxLife: Float,
  var flickerSeed: Float,
  val isAsh: Boolean,
)

private fun hash21Kt(px: Float, py: Float): Float {
  var fx = (px * 127.1f).let { it - floor(it) }
  var fy = (py * 311.7f).let { it - floor(it) }
  val d = fx * (fx + 34.53f) + fy * (fy + 34.53f)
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
  var amp = 0.52f
  repeat(4) {
    v += amp * valueNoiseKt(x, y)
    x = x * 2.04f + 13.7f
    y = y * 2.04f + 29.3f
    amp *= 0.49f
  }
  return v
}

private fun burnContourNormalizedY(u: Float, progress: Float, seed: Float): Float {
  val burnFront = lerp(-0.22f, 1.58f, progress)
  val centeredX = abs(u - 0.5f) * 2f
  val ignitionLag = centeredX * centeredX * 0.20f
  var y = (1f - (burnFront - ignitionLag)).coerceIn(-0.15f, 1.15f)
  repeat(2) {
    val n = fbmKt(u * 4.8f + seed, y * 4.0f + seed * 0.7f)
    y = 1f - (burnFront - ignitionLag - (n - 0.5f) * 0.34f)
  }
  return y
}

/**
 * Transparent full-screen burn disintegration overlay for card deletion.
 * - Android 13+ (API 33+): GPU-native volumetric domain-warped fBm shader fire rising cleanly
 *   above the card into open transparent air, with zero dark box, zero dots, zero WebView bloat.
 * - Android 9–12 & Preview: Organic continuous layered flame-ribbon wave (no polka dots!) plus
 *   fine rising spark flecks and ash flakes.
 */
@Composable
fun CardBurnDisintegrationOverlay(
  card: CardItem,
  startRect: Rect?,
  totalCardsCount: Int,
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
  previewProgress: Float? = null,
) {
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val seed = remember(card.id) { (card.id.hashCode() and 0x7FFF) / 100f + 1.37f }

  val burnProgress = remember(card.id) { Animatable(previewProgress ?: 0f) }
  var elapsedSec by remember(card.id) { mutableFloatStateOf(if (previewProgress != null) 0.9f else 0f) }

  val flecks = remember(card.id) { ArrayList<EmberFleck>(140) }
  val rng = remember(card.id) { Random(card.id.hashCode()) }

  val burnShader =
    remember(card.id) {
      if (previewProgress == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching { RuntimeShader(VOLUMETRIC_BURN_AGSL) }.getOrNull()
      } else {
        null
      }
    }

  LaunchedEffect(card.id, previewProgress) {
    if (previewProgress != null) {
      burnProgress.snapTo(previewProgress)
      return@LaunchedEffect
    }

    val startNanos = withFrameNanos { it }
    val clockJob =
      launch {
        var lastNanos = startNanos
        while (true) {
          withFrameNanos { now ->
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.034f)
            lastNanos = now
            elapsedSec = (now - startNanos) / 1_000_000_000f

            val it = flecks.iterator()
            while (it.hasNext()) {
              val p = it.next()
              p.life += dt
              if (p.life >= p.maxLife) {
                it.remove()
              } else {
                val swirl = sin(elapsedSec * 6.5f + p.flickerSeed) * (if (p.isAsh) 34f else 48f)
                p.vx += swirl * dt
                p.vy -= (if (p.isAsh) 18f else 72f) * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
              }
            }
          }
        }
      }

    delay(70L)
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    launch {
      delay(460L)
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      delay(480L)
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    burnProgress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 1520, easing = CubicBezierEasing(0.25f, 0.04f, 0.56f, 1f)),
    )

    delay(420L)
    clockJob.cancel()
    onFinished()
  }

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val viewportW = maxWidth.value
    val viewportH = maxHeight.value
    val viewportWPx = with(density) { maxWidth.toPx() }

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
        logoSafeBottomDp + (available - deckCardHeightDp) * 0.68f
      } else {
        val origin =
          (logoSafeBottomDp + (available - stackHeightForLayout) * 0.48f)
            .coerceAtLeast(logoSafeBottomDp)
        origin + (stackHeightForLayout - deckCardHeightDp)
      }

    val extraSideDp = 24f
    val extraTopDp = 96f
    val extraBottomDp = 24f
    val extraSidePx = with(density) { extraSideDp.dp.toPx() }
    val extraTopPx = with(density) { extraTopDp.dp.toPx() }
    val cardWidthPx = with(density) { deckCardWidthDp.dp.toPx() }
    val cardHeightPx = with(density) { deckCardHeightDp.dp.toPx() }
    val cornerRadiusPx = with(density) { 16.dp.toPx() }

    val centerX = startRect?.exactCenterX()?.takeIf { it > 1f } ?: (viewportWPx / 2f)
    val centerY =
      startRect?.exactCenterY()?.takeIf { it > 1f }
        ?: with(density) { (fallbackFrontTopDp + deckCardHeightDp / 2f).dp.toPx() }
    val topLeftX = centerX - cardWidthPx / 2f
    val topLeftY = centerY - cardHeightPx / 2f

    val progress = burnProgress.value
    val t = elapsedSec

    // Seed delicate micro spark streaks in Preview
    if (previewProgress != null && flecks.isEmpty()) {
      val prng = Random(19)
      repeat(26) {
        val u = prng.nextFloat() * 0.90f + 0.05f
        val ny = burnContourNormalizedY(u, progress, seed).coerceIn(0f, 1f)
        val isAsh = prng.nextFloat() < 0.35f
        flecks.add(
          EmberFleck(
            x = topLeftX + u * cardWidthPx + (prng.nextFloat() - 0.5f) * 16f,
            y = topLeftY + ny * cardHeightPx - with(density) { (10f + prng.nextFloat() * 58f).dp.toPx() },
            vx = (prng.nextFloat() - 0.5f) * 28f,
            vy = -(40f + prng.nextFloat() * 60f),
            lengthPx = with(density) { (if (isAsh) 2.5f else 4f + prng.nextFloat() * 5f).dp.toPx() },
            life = prng.nextFloat() * 0.5f,
            maxLife = 1f,
            flickerSeed = prng.nextFloat() * 10f,
            isAsh = isAsh,
          ),
        )
      }
    }

    // Spawn fine rising spark streaks (not chunky dots!) along the active fire crest
    LaunchedEffect((t * 60f).toInt(), progress) {
      if (previewProgress == null && progress in 0.05f..0.90f && flecks.size < 120) {
        repeat(3) {
          val u = rng.nextFloat() * 0.94f + 0.03f
          val ny = burnContourNormalizedY(u, progress, seed)
          if (ny in -0.02f..1.03f) {
            val isAsh = rng.nextFloat() < 0.32f
            flecks.add(
              EmberFleck(
                x = topLeftX + u * cardWidthPx + (rng.nextFloat() - 0.5f) * 6f,
                y = topLeftY + ny.coerceIn(0f, 1f) * cardHeightPx - with(density) { rng.nextFloat().dp.toPx() * 8f },
                vx = (rng.nextFloat() - 0.5f) * (if (isAsh) 46f else 62f),
                vy = -(64f + rng.nextFloat() * (if (isAsh) 70f else 155f)),
                lengthPx = with(density) { (if (isAsh) 2.0f + rng.nextFloat() * 2.2f else 3.5f + rng.nextFloat() * 5.5f).dp.toPx() },
                life = 0f,
                maxLife = if (isAsh) 0.9f + rng.nextFloat() * 0.7f else 0.38f + rng.nextFloat() * 0.52f,
                flickerSeed = rng.nextFloat() * 100f,
                isAsh = isAsh,
              ),
            )
          }
        }
      }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && burnShader != null && progress < 0.995f) {
      // Single-pass GPU volumetric domain-warped shader fire with extended headroom above the card
      Box(
        modifier =
          Modifier
            .offset {
              IntOffset(
                (topLeftX - extraSidePx).roundToInt(),
                (topLeftY - extraTopPx).roundToInt(),
              )
            }
            .size(
              width = (deckCardWidthDp + extraSideDp * 2f).dp,
              height = (deckCardHeightDp + extraTopDp + extraBottomDp).dp,
            )
            .graphicsLayer {
              burnShader.setFloatUniform("cardOffset", extraSidePx, extraTopPx)
              burnShader.setFloatUniform("cardSize", cardWidthPx, cardHeightPx)
              burnShader.setFloatUniform("cornerRadius", cornerRadiusPx)
              burnShader.setFloatUniform("progress", progress)
              burnShader.setFloatUniform("time", t)
              burnShader.setFloatUniform("seed", seed)
              renderEffect =
                RenderEffect.createRuntimeShaderEffect(burnShader, "contents").asComposeRenderEffect()
            },
      ) {
        CardFrontFace(
          card = card,
          modifier =
            Modifier
              .padding(
                start = extraSideDp.dp,
                end = extraSideDp.dp,
                top = extraTopDp.dp,
                bottom = extraBottomDp.dp,
              )
              .fillMaxSize()
              .clip(RoundedCornerShape(16.dp)),
        )
      }
    } else if (progress < 0.96f) {
      // API 28–32 & Compose Preview fallback: clipped card + continuous multi-layer wavy flame curtain
      val roundedCardPath = remember { Path() }
      val burnMaskPath = remember { Path() }
      val finalClipPath = remember { Path() }
      val edgePath = remember { Path() }
      val samples = 60

      Box(
        modifier =
          Modifier
            .offset { IntOffset(topLeftX.roundToInt(), topLeftY.roundToInt()) }
            .width(deckCardWidthDp.dp)
            .aspectRatio(5f / 3f)
            .drawWithContent {
              roundedCardPath.reset()
              roundedCardPath.addRoundRect(
                RoundRect(
                  left = 0f,
                  top = 0f,
                  right = size.width,
                  bottom = size.height,
                  cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
                ),
              )
              burnMaskPath.reset()
              burnMaskPath.moveTo(0f, -size.height * 0.25f)
              burnMaskPath.lineTo(size.width, -size.height * 0.25f)
              for (i in samples downTo 0) {
                val u = i / samples.toFloat()
                val ny = burnContourNormalizedY(u, progress, seed).coerceIn(-0.20f, 1.15f)
                burnMaskPath.lineTo(u * size.width, ny * size.height)
              }
              burnMaskPath.close()

              finalClipPath.op(roundedCardPath, burnMaskPath, PathOperation.Intersect)
              clipPath(finalClipPath) {
                this@drawWithContent.drawContent()
                if (progress > 0.03f) {
                  edgePath.reset()
                  var started = false
                  for (i in 0..samples) {
                    val u = i / samples.toFloat()
                    val ny = burnContourNormalizedY(u, progress, seed)
                    if (ny in -0.04f..1.04f) {
                      val px = u * size.width
                      val py = ny * size.height
                      if (!started) {
                        edgePath.moveTo(px, py)
                        started = true
                      } else {
                        edgePath.lineTo(px, py)
                      }
                    } else if (started) {
                      drawPath(edgePath, Color(0xFF1F0904).copy(alpha = 0.88f), style = Stroke(14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                      drawPath(edgePath, Color(0xFFE03E08), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                      edgePath.reset()
                      started = false
                    }
                  }
                  if (started) {
                    drawPath(edgePath, Color(0xFF1F0904).copy(alpha = 0.88f), style = Stroke(14.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(edgePath, Color(0xFFE03E08), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                  }
                }
              }
            },
      ) {
        CardFrontFace(
          card = card,
          modifier =
            Modifier
              .fillMaxSize()
              .clip(RoundedCornerShape(16.dp)),
        )
      }

      // Continuous wavy layered flame ribbons (outer crimson -> mid orange -> inner molten gold/white)
      if (progress in 0.03f..0.93f) {
        val env = sin(((progress - 0.03f) / 0.90f).coerceIn(0f, 1f) * PI.toFloat()).coerceIn(0f, 1f)
        Canvas(modifier = Modifier.fillMaxSize()) {
          val layers =
            listOf(
              Triple(54f, 0.72f, listOf(Color.Transparent, Color(0xFFA81D06).copy(alpha = 0.55f * env), Color(0xFFE8460A).copy(alpha = 0.82f * env))),
              Triple(36f, 0.88f, listOf(Color.Transparent, Color(0xFFFF6D0E).copy(alpha = 0.82f * env), Color(0xFFFFB52B).copy(alpha = 0.92f * env))),
              Triple(20f, 1.0f, listOf(Color.Transparent, Color(0xFFFFDC5E).copy(alpha = 0.85f * env), Color(0xFFFFF8D8).copy(alpha = 0.96f * env))),
            )
          val ribbonPath = Path()
          val segs = 54
          layers.forEachIndexed { layerIdx, (maxHdp, freqBoost, colors) ->
            ribbonPath.reset()
            val phaseShift = layerIdx * 1.4f
            var open = false
            var minY = Float.MAX_VALUE
            var maxY = -Float.MAX_VALUE
            val bottomPts = ArrayList<Offset>(segs + 1)
            for (i in 0..segs) {
              val u = i / segs.toFloat()
              val ny = burnContourNormalizedY(u, progress, seed)
              if (ny in -0.02f..1.03f) {
                val baseX = topLeftX + u * cardWidthPx
                val baseY = topLeftY + ny.coerceIn(0f, 1f) * cardHeightPx
                val nWave =
                  fbmKt(u * (5.8f * freqBoost) + seed + phaseShift, t * (2.8f + layerIdx * 0.6f))
                val edgeTaper = sin(u * PI.toFloat()).coerceIn(0.15f, 1f)
                val h = with(density) { (maxHdp * env * edgeTaper * (0.28f + nWave * 1.25f)).dp.toPx() }
                val tipX = baseX + sin(t * 7f + u * 14f + phaseShift) * with(density) { 4.dp.toPx() }
                val tipY = baseY - h
                minY = min(minY, tipY)
                maxY = max(maxY, baseY + with(density) { 3.dp.toPx() })
                bottomPts.add(Offset(baseX, baseY + with(density) { 3.dp.toPx() }))
                if (!open) {
                  ribbonPath.moveTo(tipX, tipY)
                  open = true
                } else {
                  ribbonPath.lineTo(tipX, tipY)
                }
              }
            }
            if (open && bottomPts.size >= 2) {
              for (j in bottomPts.lastIndex downTo 0) {
                ribbonPath.lineTo(bottomPts[j].x, bottomPts[j].y)
              }
              ribbonPath.close()
              drawPath(
                path = ribbonPath,
                brush = Brush.verticalGradient(colors = colors, startY = minY, endY = maxY),
              )
            }
          }
        }
      }
    }

    // Crisp upward spark streaks & drifting ash flakes (drawn as fine streaks/flecks, never big dots)
    Canvas(modifier = Modifier.fillMaxSize()) {
      for (i in flecks.indices) {
        val p = flecks[i]
        val lifeRatio = (p.life / p.maxLife).coerceIn(0f, 1f)
        val fade = (1f - lifeRatio).pow(1.4f)
        val twinkle = if (p.isAsh) 1f else (0.55f + 0.45f * sin(t * 28f + p.flickerSeed)).coerceIn(0.2f, 1f)
        if (p.isAsh) {
          drawCircle(
            color = Color(0xFF2B221E).copy(alpha = fade * 0.56f),
            radius = p.lengthPx * 0.42f,
            center = Offset(p.x, p.y),
          )
        } else {
          val color =
            when {
              lifeRatio < 0.28f -> Color(0xFFFFF6C7).copy(alpha = fade * twinkle)
              lifeRatio < 0.65f -> Color(0xFFFF9B26).copy(alpha = fade * twinkle)
              else -> Color(0xFFD6380B).copy(alpha = fade * twinkle * 0.8f)
            }
          drawLine(
            color = color,
            start = Offset(p.x, p.y),
            end = Offset(p.x - p.vx * 0.025f, p.y + p.lengthPx),
            strokeWidth = with(density) { 1.4.dp.toPx() },
            cap = StrokeCap.Round,
          )
        }
      }
    }
  }
}
