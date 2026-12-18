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
 * Transparent AGSL burn shader (API 33+):
 * - Enforces exact rounded-corner SDF so no rectangular seam ever appears at the card corners/top.
 * - Consumes the real card pixels cleanly from bottom-center upward along a jagged fractal edge.
 * - Outputs 100% transparent alpha everywhere outside the remaining unburned card silhouette,
 *   letting the live deck underneath show through cleanly with zero dark full-screen slab.
 */
private const val CARD_BURN_AGSL = """
uniform shader contents;
uniform float2 resolution;
uniform float cornerRadius;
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

float sdRoundedBox(float2 p, float2 b, float r) {
  float2 q = abs(p) - b + float2(r);
  return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - r;
}

half4 main(float2 fragCoord) {
  float2 safeRes = max(resolution, float2(1.0));
  // Strict rounded-rectangle mask so edges and top corners are always cleanly transparent
  float boxDist = sdRoundedBox(fragCoord - safeRes * 0.5, safeRes * 0.5, cornerRadius);
  if (boxDist > 0.5) {
    return half4(0.0);
  }
  float cornerAlpha = 1.0 - smoothstep(-0.5, 0.5, boxDist);

  float2 uv = fragCoord / safeRes;
  float n = fbm(float2(uv.x * 5.0 + seed, uv.y * 4.2 + seed * 0.7));
  float micro = valueNoise(float2(uv.x * 16.0 - time * 1.4 + seed, uv.y * 13.0 + time * 1.8));
  float centeredX = abs(uv.x - 0.5) * 2.0;
  float ignitionLag = centeredX * centeredX * 0.20;

  float burnLine = (1.0 - uv.y) + ignitionLag + (n - 0.5) * 0.34 + (micro - 0.5) * 0.05;
  float burnFront = mix(-0.22, 1.58, progress);
  float d = burnLine - burnFront;

  // Fully consumed area is 100% transparent
  if (d <= 0.0) {
    return half4(0.0);
  }

  half4 src = contents.eval(clamp(fragCoord, float2(0.0), safeRes - float2(1.0)));
  if (src.a <= 0.01) {
    return half4(0.0);
  }

  float3 baseRgb = clamp(float3(src.rgb) / max(float(src.a), 0.01), 0.0, 1.0);
  float activeBurn = smoothstep(0.0, 0.06, progress);
  float flicker = 0.88 + 0.18 * sin(time * 20.0 + uv.x * 16.0 + micro * 5.0);

  // Narrow charred scorch darkening right behind the ember lip
  float scorchT = smoothstep(0.042, 0.115, d);
  float3 charRgb = float3(0.08, 0.035, 0.025);
  float3 col = mix(charRgb, baseRgb, mix(1.0, scorchT, activeBurn));

  // Crisp glowing ember rim (crimson -> blazing orange -> gold -> warm white lip)
  float crimsonBand = (1.0 - smoothstep(0.018, 0.060, d)) * activeBurn;
  float orangeBand = (1.0 - smoothstep(0.006, 0.034, d)) * activeBurn;
  float coreBand = (1.0 - smoothstep(0.0, 0.014, d)) * activeBurn;

  float3 crimson = float3(0.68, 0.10, 0.03);
  float3 orange = float3(0.98, 0.35, 0.06);
  float3 gold = float3(1.0, 0.78, 0.28);
  float3 whiteHot = float3(1.0, 0.96, 0.82);

  col = mix(col, crimson, clamp(crimsonBand * 0.92, 0.0, 1.0));
  col = mix(col, orange, clamp(orangeBand * flicker, 0.0, 1.0));
  col = mix(col, mix(gold, whiteHot, 1.0 - smoothstep(0.0, 0.007, d)), clamp(coreBand * flicker, 0.0, 1.0));

  float edgeAlpha = smoothstep(0.0, 0.010, d);
  float outA = float(src.a) * cornerAlpha * edgeAlpha;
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
 * Matches the AGSL burn-front height curve so soft ember glows and rising ash/sparks burst
 * directly off the jagged glowing card edge with zero detached lines or spikes.
 */
private fun burnContourNormalizedY(u: Float, progress: Float, seed: Float): Float {
  val burnFront = lerp(-0.22f, 1.58f, progress)
  val centeredX = abs(u - 0.5f) * 2f
  val ignitionLag = centeredX * centeredX * 0.20f
  var y = (1f - (burnFront - ignitionLag)).coerceIn(-0.15f, 1.15f)
  repeat(2) {
    val n = fbmKt(u * 5.0f + seed, y * 4.2f + seed * 0.7f)
    y = 1f - (burnFront - ignitionLag - (n - 0.5f) * 0.34f)
  }
  return y
}

/**
 * Transparent full-screen burn disintegration overlay for card deletion.
 * Leaves the live Deck background completely transparent and untouched — only the card itself
 * burns away from bottom-center upward into soft glowing embers and drifting ash.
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
  var elapsedSec by remember(card.id) { mutableFloatStateOf(if (previewProgress != null) 0.7f else 0f) }

  val particles = remember(card.id) { ArrayList<BurnParticle>(170) }
  val rng = remember(card.id) { Random(card.id.hashCode()) }

  val burnShader =
    remember(card.id) {
      if (previewProgress == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching { RuntimeShader(CARD_BURN_AGSL) }.getOrNull()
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

            val it = particles.iterator()
            while (it.hasNext()) {
              val p = it.next()
              p.life += dt
              if (p.life >= p.maxLife) {
                it.remove()
              } else {
                val swirl = sin(elapsedSec * 5.0f + p.flickerSeed) * (if (p.isAsh) 34f else 22f)
                p.vx += swirl * dt
                p.vy -= (if (p.isAsh) 20f else 54f) * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
              }
            }
          }
        }
      }

    // Brief beat so the user sees the card in place before ignition
    delay(70L)
    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    launch {
      delay(440L)
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      delay(460L)
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    burnProgress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 1480, easing = CubicBezierEasing(0.26f, 0.04f, 0.56f, 1f)),
    )

    // Let final embers drift upward and disappear cleanly
    delay(460L)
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

    val cardWidthPx = with(density) { deckCardWidthDp.dp.toPx() }
    val cardHeightPx = with(density) { deckCardHeightDp.dp.toPx() }
    val cornerRadiusPx = with(density) { 16.dp.toPx() }

    // Stay pinned strictly at the card's exact deck position — no floating dark slab or awkward jump
    val centerX = startRect?.exactCenterX()?.takeIf { it > 1f } ?: (viewportWPx / 2f)
    val centerY =
      startRect?.exactCenterY()?.takeIf { it > 1f }
        ?: with(density) { (fallbackFrontTopDp + deckCardHeightDp / 2f).dp.toPx() }
    val topLeftX = centerX - cardWidthPx / 2f
    val topLeftY = centerY - cardHeightPx / 2f

    val progress = burnProgress.value
    val t = elapsedSec

    // Seed static sample embers when rendered inside Compose Preview
    if (previewProgress != null && particles.isEmpty()) {
      val previewRng = Random(42)
      repeat(42) {
        val u = previewRng.nextFloat() * 0.92f + 0.04f
        val ny = burnContourNormalizedY(u, progress, seed).coerceIn(0f, 1f)
        val isAsh = previewRng.nextFloat() < 0.3f
        particles.add(
          BurnParticle(
            x = topLeftX + u * cardWidthPx + (previewRng.nextFloat() - 0.5f) * 20f,
            y = topLeftY + ny * cardHeightPx - previewRng.nextFloat() * with(density) { 52.dp.toPx() },
            vx = 0f,
            vy = 0f,
            sizePx = with(density) { (if (isAsh) 2.2f else 1.8f + previewRng.nextFloat() * 2.0f).dp.toPx() },
            life = previewRng.nextFloat() * 0.55f,
            maxLife = 1f,
            flickerSeed = previewRng.nextFloat() * 10f,
            isAsh = isAsh,
          ),
        )
      }
    }

    // Spawn sparks & ash continuously directly along the live burn contour
    LaunchedEffect((t * 60f).toInt(), progress) {
      if (previewProgress == null && progress in 0.04f..0.93f && particles.size < 165) {
        val burstCount = if (progress in 0.14f..0.82f) 5 else 3
        repeat(burstCount) {
          val u = rng.nextFloat() * 0.96f + 0.02f
          val ny = burnContourNormalizedY(u, progress, seed)
          if (ny in -0.02f..1.03f) {
            val sx = topLeftX + u * cardWidthPx
            val sy = topLeftY + ny.coerceIn(0f, 1f) * cardHeightPx
            val isAsh = rng.nextFloat() < 0.30f
            particles.add(
              BurnParticle(
                x = sx + (rng.nextFloat() - 0.5f) * 8f,
                y = sy + (rng.nextFloat() - 0.5f) * 5f,
                vx = (rng.nextFloat() - 0.5f) * (if (isAsh) 42f else 54f),
                vy = -(48f + rng.nextFloat() * (if (isAsh) 64f else 120f)),
                sizePx = with(density) { (if (isAsh) 1.5f + rng.nextFloat() * 2.1f else 1.2f + rng.nextFloat() * 2.2f).dp.toPx() },
                life = 0f,
                maxLife = if (isAsh) 0.9f + rng.nextFloat() * 0.7f else 0.42f + rng.nextFloat() * 0.65f,
                flickerSeed = rng.nextFloat() * 100f,
                isAsh = isAsh,
              ),
            )
          }
        }
      }
    }

    // Check whether any unburned card pixels remain before rendering the card layer
    val hasRemainingCard =
      remember(progress, seed) {
        if (progress >= 0.96f) false
        else {
          var anyVisible = false
          for (i in 0..16) {
            if (burnContourNormalizedY(i / 16f, progress, seed) > 0.004f) {
              anyVisible = true
              break
            }
          }
          anyVisible
        }
      }

    if (hasRemainingCard) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && burnShader != null) {
        Box(
          modifier =
            Modifier
              .offset { IntOffset(topLeftX.roundToInt(), topLeftY.roundToInt()) }
              .width(deckCardWidthDp.dp)
              .aspectRatio(5f / 3f)
              .graphicsLayer {
                burnShader.setFloatUniform("resolution", cardWidthPx, cardHeightPx)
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
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp)),
          )
        }
      } else {
        // API 28–32 & Preview path: intersect rounded card rect with organic fractal burn path
        val roundedCardPath = remember { Path() }
        val burnMaskPath = remember { Path() }
        val finalClipPath = remember { Path() }
        val edgePath = remember { Path() }
        val samples = 56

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
                burnMaskPath.moveTo(0f, -size.height * 0.2f)
                burnMaskPath.lineTo(size.width, -size.height * 0.2f)
                for (i in samples downTo 0) {
                  val u = i / samples.toFloat()
                  val ny = burnContourNormalizedY(u, progress, seed).coerceIn(-0.18f, 1.15f)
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
                        // Break path when contour exits top/bottom so no flat connector line draws
                        drawPath(
                          path = edgePath,
                          color = Color(0xFF1F0904).copy(alpha = 0.90f),
                          style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                        drawPath(
                          path = edgePath,
                          color = Color(0xFFE8460C),
                          style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                        drawPath(
                          path = edgePath,
                          color = Color(0xFFFFD858),
                          style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )
                        edgePath.reset()
                        started = false
                      }
                    }
                    if (started) {
                      drawPath(
                        path = edgePath,
                        color = Color(0xFF1F0904).copy(alpha = 0.90f),
                        style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                      )
                      drawPath(
                        path = edgePath,
                        color = Color(0xFFE8460C),
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                      )
                      drawPath(
                        path = edgePath,
                        color = Color(0xFFFFD858),
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                      )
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
      }
    }

    // Soft organic ember puffs & rising sparks/ash hugging the exact active burn frontier (no spikes/lines)
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (progress in 0.03f..0.92f) {
        val envelope = sin(((progress - 0.03f) / 0.89f).coerceIn(0f, 1f) * PI.toFloat()).coerceIn(0f, 1f)
        val puffCount = 12
        for (i in 0 until puffCount) {
          val u = (i + 0.5f) / puffCount.toFloat()
          val ny = burnContourNormalizedY(u, progress, seed)
          if (ny in 0.0f..1.02f) {
            val px = topLeftX + u * cardWidthPx
            val py = topLeftY + ny * cardHeightPx
            val pulse = 0.80f + 0.28f * sin(t * 14f + i * 1.9f)
            val radius = with(density) { (18f + (i % 3) * 6f).dp.toPx() } * pulse * envelope
            if (radius > 1f) {
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors =
                      listOf(
                        Color(0xFFFFE07A).copy(alpha = 0.42f * envelope),
                        Color(0xFFFF6212).copy(alpha = 0.26f * envelope),
                        Color(0xFF9E1B08).copy(alpha = 0.08f * envelope),
                        Color.Transparent,
                      ),
                    center = Offset(px, py - radius * 0.22f),
                    radius = radius,
                  ),
                radius = radius,
                center = Offset(px, py - radius * 0.22f),
              )
            }
          }
        }
      }

      for (i in particles.indices) {
        val p = particles[i]
        val lifeRatio = (p.life / p.maxLife).coerceIn(0f, 1f)
        val fade = (1f - lifeRatio).pow(1.35f)
        val twinkle = if (p.isAsh) 1f else (0.60f + 0.40f * sin(t * 24f + p.flickerSeed)).coerceIn(0.25f, 1f)
        val color =
          when {
            p.isAsh -> Color(0xFF2B2320).copy(alpha = fade * 0.62f)
            lifeRatio < 0.28f -> Color(0xFFFFF5C2).copy(alpha = fade * twinkle)
            lifeRatio < 0.62f -> Color(0xFFFF9824).copy(alpha = fade * twinkle)
            else -> Color(0xFFC9320B).copy(alpha = fade * twinkle * 0.85f)
          }
        drawCircle(
          color = color,
          radius = p.sizePx * (if (p.isAsh) 1f else (1f - lifeRatio * 0.35f)),
          center = Offset(p.x, p.y),
        )
      }
    }
  }
}
