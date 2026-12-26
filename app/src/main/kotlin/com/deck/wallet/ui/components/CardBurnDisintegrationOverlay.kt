package com.deck.wallet.ui.components

import android.graphics.Rect
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.deck.wallet.model.CardItem
import com.deck.wallet.ui.theme.DeckHaptics
import com.deck.wallet.ui.theme.DeckSoundEffects
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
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
 * Full-screen dark obsidian stage AGSL shader (API 33+), inspired by the drifting sparks + smoke
 * shader pattern:
 * - Warm radial fire glare lighting the dark background around the burning contour.
 * - Rising domain-warped translucent slate-grey smoke columns amber-lit at their base.
 * - 3 parallax depth layers of wobbling glowing sparks with tapered fading trails that drift upward,
 *   bend with touch/wind breeze, and burn out organically at varied heights.
 */
private const val STAGE_SPARKS_AGSL = """
uniform float2 resolution;
uniform float2 cardCenter;
uniform float2 cardSize;
uniform float burnY;
uniform float progress;
uniform float time;
uniform float seed;
uniform float wind;
uniform float backdropAlpha;

float hash21(float2 p) {
  p = fract(p * float2(127.1, 311.7));
  p += dot(p, p + 34.53);
  return fract(p.x * p.y);
}

float2 hash22(float2 p) {
  float n = hash21(p);
  return float2(n, hash21(p + 19.37));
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
    p = p * 2.05 + float2(11.3, 27.1);
    amp *= 0.49;
  }
  return v;
}

float sdSegment(float2 p, float2 a, float2 b) {
  float2 pa = p - a;
  float2 ba = b - a;
  float h = clamp(dot(pa, ba) / max(dot(ba, ba), 0.0001), 0.0, 1.0);
  return length(pa - ba * h);
}

half4 main(float2 fragCoord) {
  if (backdropAlpha <= 0.002) {
    return half4(0.0);
  }

  float2 res = max(resolution, float2(1.0));
  float minDim = min(res.x, res.y);
  float activeEnv = sin(clamp(progress, 0.0, 1.0) * 3.14159265);
  float smokeEnv = smoothstep(0.02, 0.14, progress) * (1.0 - smoothstep(0.78, 1.0, progress * 0.92));

  // Pitch obsidian charcoal base
  float3 col = float3(0.018, 0.018, 0.024);

  // Keep all glow, smoke, and sparks cleanly bounded inside the mobile viewport
  float2 scrUv = fragCoord / res;
  float safeFrame = smoothstep(0.06, 0.16, scrUv.x) * (1.0 - smoothstep(0.84, 0.94, scrUv.x))
    * smoothstep(0.10, 0.22, scrUv.y) * (1.0 - smoothstep(0.78, 0.90, scrUv.y));

  // 1. Warm volumetric glare illuminating the dark room around the burning edge
  float2 glareDelta = (fragCoord - float2(cardCenter.x + wind * 18.0, burnY)) / max(cardSize.x * 0.78, 1.0);
  glareDelta.y *= 1.15;
  float glareDist = length(glareDelta);
  float flicker = 0.90 + 0.10 * sin(time * 13.0 + sin(time * 7.3) * 2.1);
  float glare = exp(-glareDist * glareDist * 2.6) * pow(max(activeEnv, 0.0), 0.72) * flicker * safeFrame;
  col += float3(0.95, 0.34, 0.04) * (glare * 0.32);
  col += float3(1.0, 0.74, 0.26) * (exp(-glareDist * glareDist * 7.8) * glare * 0.22);

  // 2. Rising translucent grey smoke plumes backlit by the fire base (bent by wind, kept inside frame)
  float riseDist = (burnY + cardSize.y * 0.12 - fragCoord.y) / max(cardSize.y * 1.75, 1.0);
  if (riseDist > -0.05 && riseDist < 1.25) {
    float riseBand = smoothstep(-0.04, 0.18, riseDist) * (1.0 - smoothstep(0.40, 1.15, riseDist));
    float horizSpan = abs(fragCoord.x - (cardCenter.x + wind * riseDist * 62.0)) / max(cardSize.x * (0.48 + riseDist * 0.34), 1.0);
    float sideFade = 1.0 - smoothstep(0.28, 0.95, horizSpan);

    float2 sUv = float2(
      (fragCoord.x - cardCenter.x) / max(cardSize.x, 1.0) * 2.4 - wind * riseDist * 0.72 + seed,
      fragCoord.y / max(cardSize.y, 1.0) * 1.8 + time * 0.65
    );
    float w1 = fbm(sUv) - 0.5;
    float smokeVal = fbm(sUv * 1.6 + float2(w1 * 1.2, time * 0.42));
    float smokeDensity = smoothstep(0.34, 0.78, smokeVal) * riseBand * sideFade * smokeEnv * safeFrame;

    float3 coolSmoke = float3(0.24, 0.24, 0.27);
    float3 warmSmoke = float3(0.62, 0.28, 0.10);
    float3 smokeCol = mix(warmSmoke, coolSmoke, smoothstep(0.04, 0.42, riseDist));
    col = mix(col, col + smokeCol * 0.48, clamp(smokeDensity * 0.80, 0.0, 0.72));
  }

  // 3. 3 parallax depth layers of smooth wobbling drifting sparks with tapered trails (bounded inside frame)
  float spanMask = 1.0 - smoothstep(cardSize.x * 0.42, cardSize.x * 0.88, abs(fragCoord.x - (cardCenter.x + wind * 42.0)));
  float topStart = burnY - cardSize.y * 1.45;
  float topEnd = burnY - cardSize.y * 0.18;
  float botStart = max(burnY + cardSize.y * 0.18, cardCenter.y + cardSize.y * 0.18);
  float botEnd = max(cardCenter.y + cardSize.y * 0.65, botStart + 20.0);
  float riseZone = smoothstep(topStart, topEnd, fragCoord.y) * (1.0 - smoothstep(botStart, botEnd, fragCoord.y));
  float spawnMask = riseZone * spanMask * safeFrame * smoothstep(0.02, 0.12, progress) * (1.0 - smoothstep(0.88, 1.0, progress));

  if (spawnMask > 0.005) {
    float3 sparkAccum = float3(0.0);
    for (int layer = 0; layer < 3; layer++) {
      float fl = float(layer);
      float cellPx = mix(54.0, 32.0, fl * 0.5) * (minDim / 390.0);
      float speedPx = mix(118.0, 185.0, fl * 0.5) * (minDim / 390.0);
      float2 driftCoord = fragCoord - float2(wind * time * (52.0 + fl * 24.0), -time * speedPx);
      float2 gridPos = driftCoord / max(cellPx, 1.0);
      float2 baseCell = floor(gridPos);

      for (int ox = -1; ox <= 1; ox++) {
        for (int oy = -1; oy <= 1; oy++) {
          float2 cell = baseCell + float2(float(ox), float(oy));
          float2 rnd = hash22(cell + float2(fl * 31.7 + seed, fl * 17.3));
          if (rnd.x > 0.62) {
            float wobble = sin(time * (3.2 + rnd.y * 3.8) + rnd.x * 24.0) * 0.28;
            float2 sparkLocal = float2(rnd.x * 0.7 + 0.15 + wobble, rnd.y * 0.75 + 0.12);
            float2 sparkWorld = (cell + sparkLocal) * cellPx + float2(wind * time * (52.0 + fl * 24.0), -time * speedPx);

            float tailScale = mix(7.0, 13.0, rnd.y) * (minDim / 390.0);
            float2 tailEnd = sparkWorld + float2(-wind * tailScale * 0.75 - wobble * 4.0, tailScale);

            float dSeg = sdSegment(fragCoord, sparkWorld, tailEnd);
            float dHead = length(fragCoord - sparkWorld);

            float headGlow = exp(-dHead * dHead / max(cellPx * 0.045, 2.2));
            float tailGlow = exp(-dSeg * dSeg / max(cellPx * 0.018, 1.2)) * 0.55;
            float lifeFlicker = (0.45 + 0.55 * sin(time * (14.0 + rnd.x * 16.0) + rnd.y * 40.0));
            float distFade = 1.0 - smoothstep(cardSize.y * 0.28, cardSize.y * 1.45, max(burnY - sparkWorld.y, 0.0));

            float intensity = (headGlow * 1.25 + tailGlow) * lifeFlicker * distFade * spawnMask;
            float3 sparkCol = mix(float3(1.0, 0.42, 0.06), float3(1.0, 0.92, 0.62), clamp(headGlow * 1.35, 0.0, 1.0));
            sparkAccum += sparkCol * (intensity * mix(0.82, 0.40, fl * 0.5));
          }
        }
      }
    }
    col += sparkAccum;
  }

  return half4(half3(clamp(col, 0.0, 1.0) * backdropAlpha), half(backdropAlpha));
}
"""

/**
 * Volumetric domain-warped fBm fire & disintegration AGSL shader (API 33+):
 * - Runs on an expanded transparent bounds box (+128dp headroom above, +36dp sides, +40dp bottom)
 *   so golden flames, scorched glowing cracks, and smoky wisps lean seamlessly with wind.
 */
private const val VOLUMETRIC_BURN_AGSL = """
uniform shader contents;
uniform float2 cardOffset;
uniform float2 cardSize;
uniform float cornerRadius;
uniform float progress;
uniform float time;
uniform float seed;
uniform float flameTiltRad;
uniform float wind;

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
  float3 deepCoal = float3(0.28, 0.02, 0.005);
  float3 crimson = float3(0.84, 0.14, 0.015);
  float3 orange = float3(1.0, 0.46, 0.04);
  float3 gold = float3(1.0, 0.82, 0.26);
  float3 whiteHot = float3(1.0, 0.98, 0.88);

  float3 col = mix(deepCoal, crimson, smoothstep(0.0, 0.24, heat));
  col = mix(col, orange, smoothstep(0.20, 0.50, heat));
  col = mix(col, gold, smoothstep(0.46, 0.76, heat));
  col = mix(col, whiteHot, smoothstep(0.72, 1.0, heat));
  return col;
}

half4 main(float2 fragCoord) {
  float2 safeCard = max(cardSize, float2(1.0));
  float2 local = fragCoord - cardOffset;
  float2 uv = local / safeCard;

  float n = fbm(float2(uv.x * 3.8 + seed, uv.y * 3.4 + seed * 0.7));
  float centeredX = abs(uv.x - 0.5) * 2.0;
  float ignitionLag = centeredX * centeredX * 0.24;
  float burnLine = (1.0 - uv.y) + ignitionLag + (n - 0.5) * 0.28;
  float burnFront = mix(-0.18, 1.58, progress);
  float d = burnLine - burnFront;

  float boxDist = sdRoundedBox(local - safeCard * 0.5, safeCard * 0.5, cornerRadius);
  float insideCard = 1.0 - smoothstep(-1.0, 1.0, boxDist);

  float3 cardRgb = float3(0.0);
  float cardA = 0.0;
  if (insideCard > 0.002 && d > 0.0) {
    half4 src = contents.eval(fragCoord);
    if (src.a > 0.01) {
      float3 baseRgb = clamp(float3(src.rgb) / max(float(src.a), 0.01), 0.0, 1.0);
      float activeBurn = smoothstep(0.0, 0.06, progress);

      float scorchT = smoothstep(0.036, 0.140, d);
      float3 charRgb = float3(0.055, 0.022, 0.014);
      cardRgb = mix(charRgb, baseRgb, mix(1.0, scorchT, activeBurn));

      float rimCrimson = (1.0 - smoothstep(0.018, 0.072, d)) * activeBurn;
      float rimHot = (1.0 - smoothstep(0.0, 0.030, d)) * activeBurn;
      cardRgb = mix(cardRgb, float3(0.82, 0.14, 0.02), clamp(rimCrimson * 0.90, 0.0, 1.0));
      cardRgb = mix(cardRgb, float3(1.0, 0.84, 0.36), clamp(rimHot * 0.96, 0.0, 1.0));

      float edgeFade = smoothstep(0.0, 0.024, d);
      cardA = float(src.a) * insideCard * edgeFade;
    }
  }

  float flameEnv = smoothstep(0.0, 0.08, progress) * (1.0 - smoothstep(0.86, 0.995, progress));
  float sideMask = smoothstep(-0.08, 0.06, uv.x) * (1.0 - smoothstep(0.94, 1.08, uv.x));

  // Counter-rotate flow direction + lean tips with breeze/wind
  float sRot = sin(flameTiltRad);
  float cRot = cos(flameTiltRad);
  float2 advUv = float2(
    (uv.x - 0.5) * cRot - (uv.y - 0.5) * sRot + 0.5,
    (uv.x - 0.5) * sRot + (uv.y - 0.5) * cRot + 0.5
  );
  advUv.x -= wind * clamp(d, 0.0, 0.55) * 0.32;

  float2 flowBase = float2(advUv.x * 4.4 + seed * 0.9, advUv.y * 3.0 + time * 2.4);
  float warpX = fbm(flowBase + float2(0.0, 1.7)) - 0.5;
  float warpY = fbm(flowBase + float2(4.3, -time * 1.1)) - 0.5;
  float2 turbUv = float2(advUv.x * 5.6 + warpX * 1.25, advUv.y * 3.2 + time * 3.4 + warpY * 0.75);
  float flameNoise = fbm(turbUv + float2(seed * 1.3, 0.0));
  float lickNoise = fbm(float2(advUv.x * 8.2 - warpX * 1.4, advUv.y * 4.0 + time * 4.2));

  float centerSpike = exp(-centeredX * centeredX * 3.2) * (1.0 - smoothstep(0.45, 0.95, progress)) * 0.16;
  float flameReach = mix(0.18, 0.46, clamp(flameNoise * 0.84 + lickNoise * 0.36, 0.0, 1.0)) + centerSpike;
  float verticalShape = smoothstep(-0.075, 0.015, d) * (1.0 - smoothstep(0.012, flameReach, d));
  float densityRaw = verticalShape * (flameNoise * 0.72 + lickNoise * 0.58) * sideMask * flameEnv;
  float flameHeat = clamp((densityRaw - 0.11) * 1.72, 0.0, 1.0);
  float flameA = clamp(smoothstep(0.015, 0.38, flameHeat) * 0.98, 0.0, 1.0);

  float edgeBoost = (1.0 - smoothstep(0.0, 0.065, abs(d))) * sideMask * flameEnv;
  float glareBoost = (1.0 - smoothstep(0.0, 0.22, abs(d))) * sideMask * flameEnv;
  float finalHeat = clamp(flameHeat * 0.88 + edgeBoost * 0.48, 0.0, 1.0);
  float3 flameRgb = blackbodyFire(finalHeat);

  // Subtle smoky grey crown just above the orange flame tips
  float smokeShape = smoothstep(flameReach * 0.48, flameReach * 0.82, d) * (1.0 - smoothstep(flameReach * 0.82, flameReach * 1.45, d));
  float smokeA = clamp(smokeShape * flameNoise * sideMask * flameEnv * 0.36, 0.0, 0.38);
  float3 smokeRgb = float3(0.24, 0.23, 0.25);

  float glareA = clamp(glareBoost * 0.36 * (0.65 + flameNoise * 0.5), 0.0, 0.45);
  float3 glareRgb = float3(1.0, 0.36, 0.04);

  float cardOverGlareA = cardA + glareA * (1.0 - cardA);
  float3 cardOverGlarePremul = (cardRgb * cardA) + (glareRgb * glareA) * (1.0 - cardA);

  float smokeOverBaseA = smokeA + cardOverGlareA * (1.0 - smokeA);
  float3 smokeOverBasePremul = (smokeRgb * smokeA) + cardOverGlarePremul * (1.0 - smokeA);

  float outA = flameA + smokeOverBaseA * (1.0 - flameA);
  if (outA <= 0.002) {
    return half4(0.0);
  }
  float3 outPremul = flameRgb * flameA + smokeOverBasePremul * (1.0 - flameA);
  return half4(half3(clamp(outPremul, 0.0, 1.0)), half(outA));
}
"""

private data class EmberParticle(
  var x: Float,
  var y: Float,
  var vx: Float,
  var vy: Float,
  var sizePx: Float,
  var angleDeg: Float,
  var spinRate: Float,
  var life: Float,
  var maxLife: Float,
  var flickerSeed: Float,
  val kind: Int, // 0 = rising wobbling spark trail, 1 = glowing void ember aura, 2 = smoky ash flake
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
  val burnFront = lerp(-0.18f, 1.62f, progress)
  val centeredX = abs(u - 0.5f) * 2f
  val ignitionLag = centeredX * centeredX * 0.28f
  var y = (1f - (burnFront - ignitionLag)).coerceIn(-0.15f, 1.15f)
  repeat(2) {
    val n = fbmKt(u * 5.0f + seed, y * 4.2f + seed * 0.7f)
    y = 1f - (burnFront - ignitionLag - (n - 0.5f) * 0.34f)
  }
  return y
}

/**
 * Full-screen dark-stage 3D burning disintegration overlay for card deletion:
 * - Pitch-dark obsidian backdrop (`#050507`) with translucent rising smoke columns, warm fire
 *   glare, and drifting wobbling spark trails (interactive with horizontal drag breeze).
 * - Faux-3D perspective card tilt/rotation (`rotationX`, `rotationY`, `rotationZ`, buoyant upward
 *   drift) over a deliberate ~3.85s sequence.
 * - API 33+: Dual GPU RuntimeShader composition (`STAGE_SPARKS_AGSL` + `VOLUMETRIC_BURN_AGSL`).
 * - API 28–32 / Preview: Smooth layered smoke clouds, radial fire glare, soft glowing spark trails,
 *   and continuous curved flame tongues.
 */
@Composable
fun CardBurnDisintegrationOverlay(
  card: CardItem,
  startRect: Rect?,
  totalCardsCount: Int,
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
  clubbedBackCards: List<CardItem> = emptyList(),
  onRevealUnderlyingStack: () -> Unit = {},
  previewProgress: Float? = null,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val view = LocalView.current
  val seed = remember(card.id) { (card.id.hashCode() and 0x7FFF) / 100f + 1.37f }

  val burnProgress = remember(card.id) { Animatable(previewProgress ?: 0f) }
  val stageBackdrop = remember(card.id) { Animatable(if (previewProgress != null) 1f else 0f) }
  val tiltMix = remember(card.id) { Animatable(if (previewProgress != null) previewProgress else 0f) }
  var elapsedSec by remember(card.id) { mutableFloatStateOf(if (previewProgress != null) 1.65f else 0f) }
  var userWindTarget by remember(card.id) { mutableFloatStateOf(0f) }
  val smoothedUserWind by
    animateFloatAsState(
      targetValue = userWindTarget,
      animationSpec = spring(dampingRatio = 0.72f, stiffness = 90f),
      label = "burn_wind_breeze",
    )

  val particles = remember(card.id) { ArrayList<EmberParticle>(220) }
  val rng = remember(card.id) { Random(card.id.hashCode()) }

  val burnShader =
    remember(card.id) {
      if (previewProgress == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching { RuntimeShader(VOLUMETRIC_BURN_AGSL) }.getOrNull()
      } else {
        null
      }
    }
  val stageShader =
    remember(card.id) {
      if (previewProgress == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching { RuntimeShader(STAGE_SPARKS_AGSL) }.getOrNull()
      } else {
        null
      }
    }

  LaunchedEffect(card.id, previewProgress) {
    if (previewProgress != null) {
      burnProgress.snapTo(previewProgress)
      stageBackdrop.snapTo(1f)
      tiltMix.snapTo(previewProgress)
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
            // Gently decay user drag wind back toward subtle natural breeze
            userWindTarget *= (1f - dt * 1.4f).coerceIn(0f, 1f)

            val naturalDraft = sin(elapsedSec * 1.4f) * 18f
            val totalWindForce = (smoothedUserWind * 210f) + naturalDraft
            val it = particles.iterator()
            while (it.hasNext()) {
              val p = it.next()
              p.life += dt
              if (p.life >= p.maxLife) {
                it.remove()
              } else {
                when (p.kind) {
                  0 -> {
                    val wobble = sin(elapsedSec * 6.8f + p.flickerSeed) * 68f
                    p.vx += (wobble + totalWindForce) * dt
                    p.vy -= 86f * dt
                  }
                  1 -> {
                    val eddyX = sin(elapsedSec * 4.2f + p.flickerSeed) * 48f
                    val eddyY = cos(elapsedSec * 3.0f + p.flickerSeed * 1.7f) * 26f
                    p.vx += (eddyX + totalWindForce * 0.6f) * dt
                    p.vy += (eddyY - 14f) * dt
                  }
                  else -> {
                    val breeze = sin(elapsedSec * 3.4f + p.flickerSeed) * 34f
                    p.vx += (breeze + totalWindForce * 0.5f) * dt
                    p.vy += 20f * dt
                  }
                }
                p.angleDeg += p.spinRate * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
              }
            }
          }
        }
      }

    // 1. Darken stage to 0.78 alpha so the app and cards behind stay subtly visible
    launch {
      stageBackdrop.animateTo(0.78f, tween(220, easing = CubicBezierEasing(0.22f, 0.8f, 0.36f, 1f)))
    }
    launch {
      delay(40L)
      tiltMix.animateTo(1f, tween(1650, easing = CubicBezierEasing(0.20f, 0.08f, 0.45f, 1f)))
    }

    delay(140L)
    DeckHaptics.playBurnIgnite(context, view)
    val audioJob = DeckSoundEffects.startBurnFireAudio(context, durationMs = 1900L, seed = card.id.hashCode())
    val crackleJob =
      launch {
        val crackleRng = Random(card.id.hashCode() xor 0x5A5A)
        val intervals = longArrayOf(210L, 185L, 230L, 175L, 215L, 190L)
        for ((idx, waitMs) in intervals.withIndex()) {
          delay(waitMs)
          val env = 0.30f + 0.46f * sin(((idx + 1) / intervals.size.toFloat()) * PI.toFloat())
          DeckHaptics.playBurnCrackle(
            context = context,
            view = view,
            intensity = env + crackleRng.nextFloat() * 0.14f,
          )
        }
      }

    // 2. Crisp, punchy ~1.42s 3D rotating burn sweep
    burnProgress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 1420, easing = CubicBezierEasing(0.22f, 0.04f, 0.52f, 1f)),
    )
    crackleJob.cancel()
    DeckHaptics.playBurnAshRelease(context, view)

    // 3. Brief ember linger, then dissolve dark veil cleanly back to fanned deck
    delay(180L)
    onRevealUnderlyingStack()
    stageBackdrop.animateTo(0f, tween(300, easing = CubicBezierEasing(0.35f, 0f, 0.25f, 1f)))

    audioJob?.cancel()
    clockJob.cancel()
    onFinished()
  }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .pointerInput(card.id) {
          detectDragGestures { _, dragAmount ->
            userWindTarget = (userWindTarget + dragAmount.x / 180f).coerceIn(-1f, 1f)
          }
        },
  ) {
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
        logoSafeBottomDp + (available - deckCardHeightDp) * 0.68f
      } else {
        val origin =
          (logoSafeBottomDp + (available - stackHeightForLayout) * 0.48f)
            .coerceAtLeast(logoSafeBottomDp)
        origin + (stackHeightForLayout - deckCardHeightDp)
      }

    val extraSideDp = 24f
    val extraTopDp = 72f
    val extraBottomDp = 24f
    val extraSidePx = with(density) { extraSideDp.dp.toPx() }
    val extraTopPx = with(density) { extraTopDp.dp.toPx() }
    val cardWidthPx = with(density) { deckCardWidthDp.dp.toPx() }
    val cardHeightPx = with(density) { deckCardHeightDp.dp.toPx() }
    val cornerRadiusPx = with(density) { 16.dp.toPx() }

    val progress = burnProgress.value
    val t = elapsedSec
    val backdropAlpha = stageBackdrop.value
    val motionT = tiltMix.value
    val activeWind = (smoothedUserWind + sin(t * 1.15f) * 0.14f).coerceIn(-1f, 1f)

    // Center card smoothly and shrink to 0.80f while rotating in 3D so all flames stay well inside the mobile frame
    val originCenterX = startRect?.exactCenterX()?.takeIf { it > 1f } ?: (viewportWPx / 2f)
    val originCenterY =
      startRect?.exactCenterY()?.takeIf { it > 1f }
        ?: with(density) { (fallbackFrontTopDp + deckCardHeightDp / 2f).dp.toPx() }
    val focusCenterY = viewportHPx * 0.48f
    val liftEase = CubicBezierEasing(0.18f, 0.85f, 0.32f, 1f).transform((motionT / 0.28f).coerceIn(0f, 1f))
    val heatRisePx = with(density) { (motionT * 14f).dp.toPx() }

    val centerX = lerp(originCenterX, viewportWPx / 2f, liftEase)
    val centerY = lerp(originCenterY, focusCenterY, liftEase) - heatRisePx
    val topLeftX = centerX - cardWidthPx / 2f
    val topLeftY = centerY - cardHeightPx / 2f
    val flameCenterNormY = burnContourNormalizedY(0.5f, progress, seed).coerceIn(0f, 1f)
    val activeBurnY = topLeftY + flameCenterNormY * cardHeightPx - with(density) { 6.dp.toPx() }

    // Continuous 3D tumble/rotation while shrinking & burning (never upscales > 1.0f so zero pixelation!)
    val swayZ = sin(t * 2.4f) * 1.1f
    val rotZ = lerp(0f, -13.5f, motionT) + (swayZ + activeWind * 2.2f) * motionT.coerceIn(0f, 1f)
    val rotX = lerp(0f, 17.5f, motionT) + sin(t * 2.8f) * 1.2f * motionT.coerceIn(0f, 1f)
    val rotY = lerp(0f, -15.5f, motionT) + (cos(t * 2.0f) * 1.6f + activeWind * 3.0f) * motionT.coerceIn(0f, 1f)
    val cardScale =
      lerp(1f, 0.82f, liftEase) *
        lerp(1f, 0.88f, ((motionT - 0.30f) / 0.70f).coerceIn(0f, 1f))

    // Seed ember & trail storm for static Compose Preview inspection
    if (previewProgress != null && particles.isEmpty()) {
      val prng = Random(37)
      repeat(72) { idx ->
        val u = prng.nextFloat() * 0.96f + 0.02f
        val ny = burnContourNormalizedY(u, progress, seed).coerceIn(0f, 1f)
        val kind =
          when {
            idx % 5 == 0 -> 2
            idx % 2 == 0 -> 0
            else -> 1
          }
        val yPos =
          if (kind == 1) {
            topLeftY + (ny + prng.nextFloat() * (1.15f - ny).coerceAtLeast(0.12f)) * cardHeightPx
          } else {
            topLeftY + ny * cardHeightPx - with(density) { (4f + prng.nextFloat() * 145f).dp.toPx() }
          }
        particles.add(
          EmberParticle(
            x = topLeftX + u * cardWidthPx + (prng.nextFloat() - 0.5f) * 44f,
            y = yPos,
            vx = (prng.nextFloat() - 0.5f) * 52f + 16f,
            vy = if (kind == 0) -(65f + prng.nextFloat() * 110f) else (prng.nextFloat() - 0.5f) * 28f,
            sizePx =
              with(density) {
                when (kind) {
                  0 -> (5f + prng.nextFloat() * 9f).dp.toPx()
                  1 -> (1.1f + prng.nextFloat() * 1.8f).dp.toPx()
                  else -> (2.0f + prng.nextFloat() * 2.2f).dp.toPx()
                }
              },
            angleDeg = prng.nextFloat() * 360f,
            spinRate = (prng.nextFloat() - 0.5f) * 140f,
            life = prng.nextFloat() * 0.58f,
            maxLife = 1.2f,
            flickerSeed = prng.nextFloat() * 40f,
            kind = kind,
          ),
        )
      }
    }

    // Spawn sparks only when fallback Canvas is active (on API 33+, STAGE_SPARKS_AGSL draws GPU trails!)
    val usingGpuStageShader =
      previewProgress == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && stageShader != null
    LaunchedEffect((t * 60f).toInt(), progress, usingGpuStageShader) {
      if (!usingGpuStageShader && previewProgress == null && progress in 0.03f..0.94f && particles.size < 200) {
        repeat(2) {
          val u = rng.nextFloat() * 0.94f + 0.03f
          val ny = burnContourNormalizedY(u, progress, seed)
          if (ny in -0.02f..1.04f) {
            particles.add(
              EmberParticle(
                x = topLeftX + u * cardWidthPx + (rng.nextFloat() - 0.5f) * 14f,
                y = topLeftY + ny.coerceIn(0f, 1f) * cardHeightPx - with(density) { rng.nextFloat().dp.toPx() * 8f },
                vx = (rng.nextFloat() - 0.5f) * 78f + activeWind * 85f,
                vy = -(82f + rng.nextFloat() * 155f),
                sizePx = with(density) { (5f + rng.nextFloat() * 8.5f).dp.toPx() },
                angleDeg = rng.nextFloat() * 360f,
                spinRate = 0f,
                life = 0f,
                maxLife = 0.48f + rng.nextFloat() * 0.55f,
                flickerSeed = rng.nextFloat() * 100f,
                kind = 0,
              ),
            )
          }
        }
        repeat(2) {
          val u = rng.nextFloat() * 0.96f + 0.02f
          val ny = burnContourNormalizedY(u, progress, seed).coerceIn(0.02f, 1.02f)
          if (ny < 0.98f) {
            val isAsh = rng.nextFloat() < 0.25f
            val spawnBelow = ny + rng.nextFloat() * (1.0f - ny).coerceAtMost(0.45f)
            particles.add(
              EmberParticle(
                x = topLeftX + u * cardWidthPx + (rng.nextFloat() - 0.5f) * 16f,
                y = topLeftY + spawnBelow * cardHeightPx,
                vx = (rng.nextFloat() - 0.5f) * 44f,
                vy = if (isAsh) 18f + rng.nextFloat() * 36f else -14f + rng.nextFloat() * 38f,
                sizePx =
                  with(density) {
                    if (isAsh) (1.8f + rng.nextFloat() * 2.2f).dp.toPx()
                    else (1.0f + rng.nextFloat() * 1.6f).dp.toPx()
                  },
                angleDeg = rng.nextFloat() * 360f,
                spinRate = (rng.nextFloat() - 0.5f) * 180f,
                life = 0f,
                maxLife = if (isAsh) 1.0f + rng.nextFloat() * 0.7f else 0.9f + rng.nextFloat() * 0.9f,
                flickerSeed = rng.nextFloat() * 100f,
                kind = if (isAsh) 2 else 1,
              ),
            )
          }
        }
      }
    }

    // 1. Dark stage: GPU Atmospheric Smoke + Glare + Wobbling Spark Trails on API 33+,
    //    or crisp Canvas smoke plumes + ambient glare fallback on API 28–32 & Preview.
    if (usingGpuStageShader && stageShader != null && backdropAlpha > 0.005f) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        stageShader.setFloatUniform("resolution", size.width, size.height)
        stageShader.setFloatUniform("cardCenter", centerX, centerY)
        stageShader.setFloatUniform("cardSize", cardWidthPx, cardHeightPx)
        stageShader.setFloatUniform("burnY", activeBurnY)
        stageShader.setFloatUniform("progress", progress)
        stageShader.setFloatUniform("time", t)
        stageShader.setFloatUniform("seed", seed)
        stageShader.setFloatUniform("wind", activeWind)
        stageShader.setFloatUniform("backdropAlpha", backdropAlpha)
        drawRect(brush = ShaderBrush(stageShader))
      }
    } else {
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .background(Color(0xFF050507).copy(alpha = backdropAlpha)),
      )

      val activeGlowEnv =
        sin((progress.coerceIn(0f, 1f)) * PI.toFloat()).pow(0.75f) * backdropAlpha
      if (activeGlowEnv > 0.01f) {
        val glareOrigin = Offset(x = centerX + activeWind * 24f, y = activeBurnY)
        val glareRadius = cardWidthPx * (1.05f + 0.08f * sin(t * 11f))
        Canvas(modifier = Modifier.fillMaxSize()) {
          // Rising translucent grey smoke plumes behind the flame crest (Sparks Drifting style)
          val plumeOffsets = listOf(-0.26f to 0.72f, 0.0f to 1.0f, 0.28f to 0.78f)
          for ((xShift, heightScale) in plumeOffsets) {
            val smokeCenter =
              Offset(
                x = centerX + cardWidthPx * xShift + activeWind * with(density) { 46.dp.toPx() },
                y = activeBurnY - cardHeightPx * (0.62f * heightScale),
              )
            val smokeR = cardWidthPx * (0.48f * heightScale)
            drawCircle(
              brush =
                Brush.radialGradient(
                  colors =
                    listOf(
                      Color(0xFF423E42).copy(alpha = 0.26f * activeGlowEnv),
                      Color(0xFF28272B).copy(alpha = 0.14f * activeGlowEnv),
                      Color.Transparent,
                    ),
                  center = smokeCenter,
                  radius = smokeR,
                ),
              radius = smokeR,
              center = smokeCenter,
            )
          }

          drawCircle(
            brush =
              Brush.radialGradient(
                colors =
                  listOf(
                    Color(0xFFFFAF3D).copy(alpha = 0.26f * activeGlowEnv),
                    Color(0xFFFF4D08).copy(alpha = 0.15f * activeGlowEnv),
                    Color(0xFF8C1404).copy(alpha = 0.05f * activeGlowEnv),
                    Color.Transparent,
                  ),
                center = glareOrigin,
                radius = glareRadius,
              ),
            radius = glareRadius,
            center = glareOrigin,
          )
        }
      }
    }

    // 2. 3D-tilted burning card stage (rotates cleanly in Z, X, Y with perspective camera distance)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && burnShader != null && progress < 0.995f) {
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
              rotationZ = rotZ
              rotationX = rotX
              rotationY = rotY
              scaleX = cardScale
              scaleY = cardScale
              cameraDistance = 12f * density.density
              transformOrigin = TransformOrigin(0.5f, 0.45f)
              burnShader.setFloatUniform("cardOffset", extraSidePx, extraTopPx)
              burnShader.setFloatUniform("cardSize", cardWidthPx, cardHeightPx)
              burnShader.setFloatUniform("cornerRadius", cornerRadiusPx)
              burnShader.setFloatUniform("progress", progress)
              burnShader.setFloatUniform("time", t)
              burnShader.setFloatUniform("seed", seed)
              burnShader.setFloatUniform("flameTiltRad", Math.toRadians(rotZ.toDouble()).toFloat())
              burnShader.setFloatUniform("wind", activeWind)
              renderEffect =
                RenderEffect.createRuntimeShaderEffect(burnShader, "contents").asComposeRenderEffect()
            },
      ) {
        ClubbedBurnCardsPack(
          frontCard = card,
          backCards = clubbedBackCards,
          modifier =
            Modifier
              .padding(
                start = extraSideDp.dp,
                end = extraSideDp.dp,
                top = extraTopDp.dp,
                bottom = extraBottomDp.dp,
              )
              .fillMaxSize(),
        )
      }
    } else if (progress < 0.96f) {
      // API 28–32 & Compose Preview fallback: 3D-tilted clipped card + multi-layer glowing fire waves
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
            .graphicsLayer {
              rotationZ = rotZ
              rotationX = rotX
              rotationY = rotY
              scaleX = cardScale
              scaleY = cardScale
              cameraDistance = 12f * density.density
              transformOrigin = TransformOrigin(0.5f, 0.45f)
            }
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
                      drawPath(edgePath, Color(0xFF140603).copy(alpha = 0.94f), style = Stroke(18.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                      drawPath(edgePath, Color(0xFF9C1C05).copy(alpha = 0.80f), style = Stroke(9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                      drawPath(edgePath, Color(0xFFFF7A18), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                      edgePath.reset()
                      started = false
                    }
                  }
                  if (started) {
                    drawPath(edgePath, Color(0xFF140603).copy(alpha = 0.94f), style = Stroke(18.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(edgePath, Color(0xFF9C1C05).copy(alpha = 0.80f), style = Stroke(9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(edgePath, Color(0xFFFF7A18), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                  }
                }
              }
            },
      ) {
        ClubbedBurnCardsPack(
          frontCard = card,
          backCards = clubbedBackCards,
          modifier = Modifier.fillMaxSize(),
        )
      }

      if (progress in 0.03f..0.93f) {
        val env = sin(((progress - 0.03f) / 0.90f).coerceIn(0f, 1f) * PI.toFloat()).coerceIn(0f, 1f)
        Canvas(
          modifier =
            Modifier
              .fillMaxSize()
              .graphicsLayer {
                rotationZ = rotZ
                rotationX = rotX
                rotationY = rotY
                scaleX = cardScale
                scaleY = cardScale
                cameraDistance = 12f * density.density
                transformOrigin = TransformOrigin(0.5f, 0.45f)
              },
        ) {
          val layers =
            listOf(
              Triple(72f, 0.72f, listOf(Color.Transparent, Color(0xFFA81A04).copy(alpha = 0.52f * env), Color(0xFFFF500A).copy(alpha = 0.84f * env))),
              Triple(46f, 0.88f, listOf(Color.Transparent, Color(0xFFFF7E14).copy(alpha = 0.82f * env), Color(0xFFFFC132).copy(alpha = 0.94f * env))),
              Triple(26f, 1.0f, listOf(Color.Transparent, Color(0xFFFFE169).copy(alpha = 0.88f * env), Color(0xFFFFFAE0).copy(alpha = 0.98f * env))),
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
                val edgeTaper = sin(u * PI.toFloat()).coerceIn(0.18f, 1f)
                val centerAccent = 1f + exp(-(u - 0.5f) * (u - 0.5f) * 12f) * (1f - progress).coerceIn(0f, 1f) * 0.45f
                val h = with(density) { (maxHdp * env * edgeTaper * centerAccent * (0.28f + nWave * 1.25f)).dp.toPx() }
                val tipX = baseX + (sin(t * 7f + u * 14f + phaseShift) * 4f + activeWind * 14f) * density.density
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

    // 3. Soft-halo wobbling spark trails (Canvas fallback for API 28–32 & Preview)
    if (!usingGpuStageShader) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        for (i in particles.indices) {
          val p = particles[i]
          val lifeRatio = (p.life / p.maxLife).coerceIn(0f, 1f)
          val fade = (1f - lifeRatio).pow(1.3f) * backdropAlpha
          if (fade <= 0.01f) continue

          when (p.kind) {
            0 -> {
              val twinkle = (0.52f + 0.48f * sin(t * 24f + p.flickerSeed)).coerceIn(0.25f, 1f)
              val alpha = fade * twinkle
              val wobbleDx = sin(t * 9f + p.flickerSeed) * with(density) { 3.dp.toPx() }
              val tailEnd = Offset(p.x - p.vx * 0.045f + wobbleDx, p.y + p.sizePx)
              val glowR = with(density) { 5.5.dp.toPx() }
              // Soft bloom aura at head + gradient ember tail
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD875).copy(alpha = alpha * 0.55f), Color.Transparent),
                    center = Offset(p.x, p.y),
                    radius = glowR,
                  ),
                radius = glowR,
                center = Offset(p.x, p.y),
              )
              drawLine(
                brush =
                  Brush.linearGradient(
                    colors = listOf(Color(0xFFFFF8D2).copy(alpha = alpha), Color(0xFFFF6D14).copy(alpha = alpha * 0.45f), Color.Transparent),
                    start = Offset(p.x, p.y),
                    end = tailEnd,
                  ),
                start = Offset(p.x, p.y),
                end = tailEnd,
                strokeWidth = with(density) { 1.6.dp.toPx() },
                cap = StrokeCap.Round,
              )
            }
            1 -> {
              val twinkle = (0.38f + 0.62f * sin(t * 17f + p.flickerSeed)).coerceIn(0.15f, 1f)
              val alpha = fade * twinkle
              val auraR = p.sizePx * 2.2f
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors =
                      listOf(
                        Color(0xFFFFF4C8).copy(alpha = alpha),
                        Color(0xFFFF861F).copy(alpha = alpha * 0.42f),
                        Color.Transparent,
                      ),
                    center = Offset(p.x, p.y),
                    radius = auraR,
                  ),
                radius = auraR,
                center = Offset(p.x, p.y),
              )
              drawCircle(
                color = Color(0xFFFFFAE2).copy(alpha = alpha * 0.92f),
                radius = (p.sizePx * 0.65f).coerceAtLeast(1.1f),
                center = Offset(p.x, p.y),
              )
            }
            else -> {
              rotate(degrees = p.angleDeg, pivot = Offset(p.x, p.y)) {
                drawRect(
                  color = Color(0xFF423630).copy(alpha = fade * 0.55f),
                  topLeft = Offset(p.x - p.sizePx * 0.6f, p.y - p.sizePx * 0.35f),
                  size = Size(p.sizePx * 1.2f, p.sizePx * 0.7f),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ClubbedBurnCardsPack(
  frontCard: CardItem,
  backCards: List<CardItem>,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier) {
    backCards.take(2).asReversed().forEachIndexed { revIdx, backCard ->
      val depth = backCards.take(2).size - revIdx
      CardFrontFace(
        card = backCard,
        receded = true,
        modifier =
          Modifier
            .fillMaxSize()
            .graphicsLayer {
              translationY = -(depth * 8f) * density
              scaleX = 1f - depth * 0.03f
              scaleY = 1f - depth * 0.03f
              transformOrigin = TransformOrigin(0.5f, 0f)
            }
            .clip(RoundedCornerShape(16.dp)),
      )
    }

    CardFrontFace(
      card = frontCard,
      modifier =
        Modifier
          .fillMaxSize()
          .clip(RoundedCornerShape(16.dp)),
    )
  }
}
