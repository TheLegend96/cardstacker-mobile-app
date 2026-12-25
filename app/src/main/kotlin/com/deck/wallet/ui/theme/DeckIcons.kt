package com.deck.wallet.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object DeckIcons {
  private fun strokeIcon(
    name: String,
    block: ImageVector.Builder.() -> Unit,
  ): ImageVector =
    ImageVector.Builder(
      name = name,
      defaultWidth = 24.dp,
      defaultHeight = 24.dp,
      viewportWidth = 24f,
      viewportHeight = 24f,
    ).apply(block).build()

  private val strokeBrush = SolidColor(Color.Black)

  val DeckMark: ImageVector by lazy {
    strokeIcon("DeckMark") {
      // Back card outline
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.6f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(5f, 7.5f)
        lineTo(5f, 6.2f)
        quadTo(5f, 4.5f, 6.8f, 4.5f)
        lineTo(17.2f, 4.5f)
        quadTo(19f, 4.5f, 19f, 6.2f)
        lineTo(19f, 7.5f)
      }
      // Front card frame
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.7f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(3.5f, 10.5f)
        quadTo(3.5f, 8.5f, 5.5f, 8.5f)
        lineTo(18.5f, 8.5f)
        quadTo(20.5f, 8.5f, 20.5f, 10.5f)
        lineTo(20.5f, 17.5f)
        quadTo(20.5f, 19.5f, 18.5f, 19.5f)
        lineTo(5.5f, 19.5f)
        quadTo(3.5f, 19.5f, 3.5f, 17.5f)
        close()
      }
      // Small chip notch
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
      ) {
        moveTo(7f, 13.5f)
        lineTo(10f, 13.5f)
      }
    }
  }

  val PipWindow: ImageVector by lazy {
    strokeIcon("PipWindow") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(3f, 5f)
        quadTo(3f, 4f, 4f, 4f)
        lineTo(20f, 4f)
        quadTo(21f, 4f, 21f, 5f)
        lineTo(21f, 19f)
        quadTo(21f, 20f, 20f, 20f)
        lineTo(4f, 20f)
        quadTo(3f, 20f, 3f, 19f)
        close()
      }
      path(
        fill = strokeBrush,
        pathFillType = PathFillType.NonZero,
      ) {
        moveTo(12f, 12.5f)
        quadTo(12f, 11.5f, 13f, 11.5f)
        lineTo(18f, 11.5f)
        quadTo(19f, 11.5f, 19f, 12.5f)
        lineTo(19f, 16.5f)
        quadTo(19f, 17.5f, 18f, 17.5f)
        lineTo(13f, 17.5f)
        quadTo(12f, 17.5f, 12f, 16.5f)
        close()
      }
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(6.5f, 7.5f)
        lineTo(9.5f, 10f)
        moveTo(9.5f, 7.5f)
        lineTo(9.5f, 10f)
        lineTo(7f, 10f)
      }
    }
  }

  val Plus: ImageVector by lazy {
    strokeIcon("Plus") {
      path(stroke = strokeBrush, strokeLineWidth = 1.7f, strokeLineCap = StrokeCap.Round) {
        moveTo(12f, 5f)
        lineTo(12f, 19f)
        moveTo(5f, 12f)
        lineTo(19f, 12f)
      }
    }
  }

  val Close: ImageVector by lazy {
    strokeIcon("Close") {
      path(stroke = strokeBrush, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round) {
        moveTo(6f, 6f)
        lineTo(18f, 18f)
        moveTo(18f, 6f)
        lineTo(6f, 18f)
      }
    }
  }

  val Search: ImageVector by lazy {
    strokeIcon("Search") {
      path(stroke = strokeBrush, strokeLineWidth = 1.5f, strokeLineCap = StrokeCap.Round) {
        moveTo(11f, 4f)
        arcTo(7f, 7f, 0f, true, true, 10.99f, 4f)
        moveTo(20f, 20f)
        lineTo(16f, 16f)
      }
    }
  }

  val StackLayers: ImageVector by lazy {
    strokeIcon("StackLayers") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(4f, 9f)
        lineTo(12f, 5f)
        lineTo(20f, 9f)
        lineTo(12f, 13f)
        close()
        moveTo(4f, 13.5f)
        lineTo(12f, 17.5f)
        lineTo(20f, 13.5f)
        moveTo(4f, 17.5f)
        lineTo(12f, 21f)
        lineTo(20f, 17.5f)
      }
    }
  }

  val ListRows: ImageVector by lazy {
    strokeIcon("ListRows") {
      path(stroke = strokeBrush, strokeLineWidth = 1.5f, strokeLineCap = StrokeCap.Round) {
        moveTo(4f, 7f)
        lineTo(20f, 7f)
        moveTo(4f, 12f)
        lineTo(20f, 12f)
        moveTo(4f, 17f)
        lineTo(20f, 17f)
      }
    }
  }

  val Eye: ImageVector by lazy {
    strokeIcon("Eye") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(2f, 12f)
        reflectiveCurveTo(5.5f, 6f, 12f, 6f)
        reflectiveCurveTo(22f, 12f, 22f, 12f)
        reflectiveCurveTo(18.5f, 18f, 12f, 18f)
        reflectiveCurveTo(2f, 12f, 2f, 12f)
        close()
      }
      path(stroke = strokeBrush, strokeLineWidth = 1.5f) {
        moveTo(12f, 9.5f)
        arcTo(2.5f, 2.5f, 0f, true, true, 11.99f, 9.5f)
      }
    }
  }

  val EyeOff: ImageVector by lazy {
    strokeIcon("EyeOff") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(3f, 3f)
        lineTo(21f, 21f)
        moveTo(9.9f, 5.1f)
        arcTo(10.9f, 10.9f, 0f, false, true, 12f, 5f)
        curveTo(18.5f, 5f, 22f, 12f, 22f, 12f)
        arcTo(16.9f, 16.9f, 0f, false, true, 19.4f, 15.5f)
        moveTo(6.3f, 6.3f)
        arcTo(16.7f, 16.7f, 0f, false, false, 2f, 12f)
        reflectiveCurveTo(5.5f, 19f, 12f, 19f)
        arcTo(10.4f, 10.4f, 0f, false, false, 16.5f, 18f)
      }
    }
  }

  val Copy: ImageVector by lazy {
    strokeIcon("Copy") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(9f, 9f)
        lineTo(18f, 9f)
        quadTo(20f, 9f, 20f, 11f)
        lineTo(20f, 18f)
        quadTo(20f, 20f, 18f, 20f)
        lineTo(11f, 20f)
        quadTo(9f, 20f, 9f, 18f)
        close()
        moveTo(6f, 15f)
        lineTo(5f, 15f)
        quadTo(3.5f, 15f, 3.5f, 13.5f)
        lineTo(3.5f, 5.5f)
        quadTo(3.5f, 4f, 5f, 4f)
        lineTo(13.5f, 4f)
        quadTo(15f, 4f, 15f, 5.5f)
        lineTo(15f, 6f)
      }
    }
  }

  val Check: ImageVector by lazy {
    strokeIcon("Check") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(5f, 12.5f)
        lineTo(9.5f, 17f)
        lineTo(19.5f, 7f)
      }
    }
  }

  val Edit: ImageVector by lazy {
    strokeIcon("Edit") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(14f, 5f)
        lineTo(19f, 10f)
        moveTo(4f, 20f)
        lineTo(8.5f, 19f)
        lineTo(19.5f, 8f)
        lineTo(16f, 4.5f)
        lineTo(5f, 15.5f)
        close()
      }
    }
  }

  val Trash: ImageVector by lazy {
    strokeIcon("Trash") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(4f, 6f)
        lineTo(20f, 6f)
        moveTo(9f, 6f)
        lineTo(9f, 4f)
        lineTo(15f, 4f)
        lineTo(15f, 6f)
        moveTo(6.5f, 6f)
        lineTo(7.5f, 19.5f)
        quadTo(7.6f, 20.5f, 8.6f, 20.5f)
        lineTo(15.4f, 20.5f)
        quadTo(16.4f, 20.5f, 16.5f, 19.5f)
        lineTo(17.5f, 6f)
        moveTo(10f, 10.5f)
        lineTo(10f, 16.5f)
        moveTo(14f, 10.5f)
        lineTo(14f, 16.5f)
      }
    }
  }

  val Camera: ImageVector by lazy {
    strokeIcon("Camera") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(7.5f, 6.5f)
        lineTo(9.5f, 4f)
        lineTo(14.5f, 4f)
        lineTo(16.5f, 6.5f)
        lineTo(19f, 6.5f)
        quadTo(21f, 6.5f, 21f, 8.5f)
        lineTo(21f, 18f)
        quadTo(21f, 20f, 19f, 20f)
        lineTo(5f, 20f)
        quadTo(3f, 20f, 3f, 18f)
        lineTo(3f, 8.5f)
        quadTo(3f, 6.5f, 5f, 6.5f)
        close()
      }
      path(stroke = strokeBrush, strokeLineWidth = 1.5f) {
        moveTo(12f, 10f)
        arcTo(3f, 3f, 0f, true, true, 11.99f, 10f)
      }
    }
  }

  val Photo: ImageVector by lazy {
    strokeIcon("Photo") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(4f, 6f)
        quadTo(4f, 4f, 6f, 4f)
        lineTo(18f, 4f)
        quadTo(20f, 4f, 20f, 6f)
        lineTo(20f, 18f)
        quadTo(20f, 20f, 18f, 20f)
        lineTo(6f, 20f)
        quadTo(4f, 20f, 4f, 18f)
        close()
        moveTo(4.5f, 16.5f)
        lineTo(9.5f, 11.5f)
        lineTo(13f, 15f)
        lineTo(16f, 12f)
        lineTo(19.5f, 16f)
      }
      path(stroke = strokeBrush, strokeLineWidth = 1.5f) {
        moveTo(8.5f, 8f)
        arcTo(1f, 1f, 0f, true, true, 8.49f, 8f)
      }
    }
  }

  val Lock: ImageVector by lazy {
    strokeIcon("Lock") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(5.5f, 11f)
        quadTo(5.5f, 9.5f, 7f, 9.5f)
        lineTo(17f, 9.5f)
        quadTo(18.5f, 9.5f, 18.5f, 11f)
        lineTo(18.5f, 19f)
        quadTo(18.5f, 20.5f, 17f, 20.5f)
        lineTo(7f, 20.5f)
        quadTo(5.5f, 20.5f, 5.5f, 19f)
        close()
        moveTo(8.5f, 9.5f)
        lineTo(8.5f, 7f)
        arcTo(3.5f, 3.5f, 0f, false, true, 15.5f, 7f)
        lineTo(15.5f, 9.5f)
        moveTo(12f, 14f)
        lineTo(12f, 16.5f)
      }
    }
  }

  val SettingsSliders: ImageVector by lazy {
    strokeIcon("SettingsSliders") {
      path(stroke = strokeBrush, strokeLineWidth = 1.5f, strokeLineCap = StrokeCap.Round) {
        moveTo(4f, 7f)
        lineTo(20f, 7f)
        moveTo(4f, 12f)
        lineTo(20f, 12f)
        moveTo(4f, 17f)
        lineTo(20f, 17f)
      }
      path(stroke = strokeBrush, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
        moveTo(9f, 5.5f)
        lineTo(9f, 8.5f)
        moveTo(15f, 10.5f)
        lineTo(15f, 13.5f)
        moveTo(10f, 15.5f)
        lineTo(10f, 18.5f)
      }
    }
  }

  val ChevronUp: ImageVector by lazy {
    strokeIcon("ChevronUp") {
      path(stroke = strokeBrush, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(6.5f, 14.5f)
        lineTo(12f, 9f)
        lineTo(17.5f, 14.5f)
      }
    }
  }

  val ChevronDown: ImageVector by lazy {
    strokeIcon("ChevronDown") {
      path(stroke = strokeBrush, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(6.5f, 9.5f)
        lineTo(12f, 15f)
        lineTo(17.5f, 9.5f)
      }
    }
  }

  val Contactless: ImageVector by lazy {
    strokeIcon("Contactless") {
      path(stroke = strokeBrush, strokeLineWidth = 1.6f, strokeLineCap = StrokeCap.Round) {
        moveTo(6f, 10f)
        arcTo(5f, 5f, 0f, false, true, 6f, 14f)
        moveTo(9.5f, 8f)
        arcTo(8f, 8f, 0f, false, true, 9.5f, 16f)
        moveTo(13f, 6f)
        arcTo(11f, 11f, 0f, false, true, 13f, 18f)
        moveTo(16.5f, 4f)
        arcTo(14f, 14f, 0f, false, true, 16.5f, 20f)
      }
    }
  }

  val Torch: ImageVector by lazy {
    strokeIcon("Torch") {
      // Flashlight bezel head
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.6f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(7.5f, 7f)
        lineTo(16.5f, 7f)
        lineTo(14.5f, 10.8f)
        lineTo(9.5f, 10.8f)
        close()
      }
      // Flashlight cylindrical handle
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.6f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(9.8f, 10.8f)
        lineTo(9.8f, 19.5f)
        quadTo(9.8f, 21f, 12f, 21f)
        quadTo(14.2f, 21f, 14.2f, 19.5f)
        lineTo(14.2f, 10.8f)
        // Power switch tick on handle
        moveTo(12f, 13.8f)
        lineTo(12f, 15.8f)
      }
      // Light beam rays above lens
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.6f,
        strokeLineCap = StrokeCap.Round,
      ) {
        moveTo(12f, 2.2f)
        lineTo(12f, 4.4f)
        moveTo(7.4f, 3.2f)
        lineTo(8.7f, 4.8f)
        moveTo(16.6f, 3.2f)
        lineTo(15.3f, 4.8f)
      }
    }
  }

  val Flip: ImageVector by lazy {
    strokeIcon("Flip") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(4f, 11f)
        arcTo(8f, 8f, 0f, false, true, 19f, 8f)
        moveTo(19f, 4.5f)
        lineTo(19.5f, 8.5f)
        lineTo(15.5f, 8.5f)
        moveTo(20f, 13f)
        arcTo(8f, 8f, 0f, false, true, 5f, 16f)
        moveTo(5f, 19.5f)
        lineTo(4.5f, 15.5f)
        lineTo(8.5f, 15.5f)
      }
    }
  }

  val ArrowLeft: ImageVector by lazy {
    strokeIcon("ArrowLeft") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.7f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(19f, 12f)
        lineTo(5f, 12f)
        moveTo(11f, 6f)
        lineTo(5f, 12f)
        lineTo(11f, 18f)
      }
    }
  }

  val ArrowRight: ImageVector by lazy {
    strokeIcon("ArrowRight") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.7f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(5f, 12f)
        lineTo(19f, 12f)
        moveTo(13f, 6f)
        lineTo(19f, 12f)
        lineTo(13f, 18f)
      }
    }
  }

  val ShieldCheck: ImageVector by lazy {
    strokeIcon("ShieldCheck") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.6f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(12f, 3f)
        lineTo(19f, 6f)
        lineTo(19f, 11.5f)
        curveTo(19f, 16.2f, 15.9f, 19.5f, 12f, 21f)
        curveTo(8.1f, 19.5f, 5f, 16.2f, 5f, 11.5f)
        lineTo(5f, 6f)
        close()
        moveTo(9f, 12f)
        lineTo(11f, 14f)
        lineTo(15.2f, 9.8f)
      }
    }
  }

  val GridTiles: ImageVector by lazy {
    strokeIcon("GridTiles") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        // Top-left tile
        moveTo(4.5f, 4.5f)
        lineTo(10f, 4.5f)
        lineTo(10f, 10f)
        lineTo(4.5f, 10f)
        close()
        // Top-right tile
        moveTo(14f, 4.5f)
        lineTo(19.5f, 4.5f)
        lineTo(19.5f, 10f)
        lineTo(14f, 10f)
        close()
        // Bottom-left tile
        moveTo(4.5f, 14f)
        lineTo(10f, 14f)
        lineTo(10f, 19.5f)
        lineTo(4.5f, 19.5f)
        close()
        // Bottom-right tile
        moveTo(14f, 14f)
        lineTo(19.5f, 14f)
        lineTo(19.5f, 19.5f)
        lineTo(14f, 19.5f)
        close()
      }
    }
  }

  val SettingsCog: ImageVector by lazy {
    strokeIcon("SettingsCog") {
      path(
        stroke = strokeBrush,
        strokeLineWidth = 1.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        val cx = 12f
        val cy = 12f
        val rInner = 6.9f
        val rOuter = 9.5f
        val teeth = 8
        for (i in 0 until teeth) {
          val baseDeg = i * (360f / teeth) - 90f
          val pts =
            listOf(
              Pair(baseDeg - 13f, rInner),
              Pair(baseDeg - 9f, rOuter),
              Pair(baseDeg + 9f, rOuter),
              Pair(baseDeg + 13f, rInner),
            )
          pts.forEachIndexed { idx, (deg, r) ->
            val rad = Math.toRadians(deg.toDouble())
            val x = cx + (r * kotlin.math.cos(rad)).toFloat()
            val y = cy + (r * kotlin.math.sin(rad)).toFloat()
            if (i == 0 && idx == 0) moveTo(x, y) else lineTo(x, y)
          }
        }
        close()
        // Center axle ring
        moveTo(15f, 12f)
        arcTo(3f, 3f, 0f, true, true, 9f, 12f)
        arcTo(3f, 3f, 0f, true, true, 15f, 12f)
        close()
      }
    }
  }
}
