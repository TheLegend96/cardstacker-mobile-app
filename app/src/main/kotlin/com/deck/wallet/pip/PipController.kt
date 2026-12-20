package com.deck.wallet.pip

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import com.deck.wallet.R

object PipController {
  const val ACTION_PIP_CONTROL = "com.deck.wallet.demo.ACTION_PIP_CONTROL"
  const val EXTRA_CONTROL_TYPE = "extra_control_type"

  const val CONTROL_TOGGLE_CVV = 1
  const val CONTROL_COPY_NUMBER = 2
  const val CONTROL_NEXT_CARD = 3

  private val PIP_ASPECT_RATIO = Rational(16, 10)

  fun buildParams(
    context: Context,
    cvvVisible: Boolean,
    hasCopyableNumber: Boolean,
    hasMultipleCards: Boolean,
    autoEnterEnabled: Boolean,
    sourceRect: Rect?,
  ): PictureInPictureParams {
    val actions = buildList {
      add(
        createAction(
          context = context,
          controlType = CONTROL_TOGGLE_CVV,
          iconRes = if (cvvVisible) R.drawable.ic_pip_eye_off else R.drawable.ic_pip_eye,
          title = if (cvvVisible) "Hide CVV" else "Show CVV",
        ),
      )
      if (hasCopyableNumber) {
        add(
          createAction(
            context = context,
            controlType = CONTROL_COPY_NUMBER,
            iconRes = R.drawable.ic_pip_copy,
            title = "Copy number",
          ),
        )
      }
      if (hasMultipleCards) {
        add(
          createAction(
            context = context,
            controlType = CONTROL_NEXT_CARD,
            iconRes = R.drawable.ic_pip_next,
            title = "Next card",
          ),
        )
      }
    }

    val builder =
      PictureInPictureParams.Builder()
        .setAspectRatio(PIP_ASPECT_RATIO)
        .setActions(actions)

    if (sourceRect != null && !sourceRect.isEmpty) {
      builder.setSourceRectHint(sourceRect)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      builder.setAutoEnterEnabled(autoEnterEnabled)
      builder.setSeamlessResizeEnabled(false)
    }

    return builder.build()
  }

  fun updateParams(
    activity: Activity,
    cvvVisible: Boolean,
    hasCopyableNumber: Boolean,
    hasMultipleCards: Boolean,
    autoEnterEnabled: Boolean,
    sourceRect: Rect?,
  ) {
    runCatching {
      activity.setPictureInPictureParams(
        buildParams(
          context = activity,
          cvvVisible = cvvVisible,
          hasCopyableNumber = hasCopyableNumber,
          hasMultipleCards = hasMultipleCards,
          autoEnterEnabled = autoEnterEnabled,
          sourceRect = sourceRect,
        ),
      )
    }
  }

  fun enterPip(
    activity: Activity,
    cvvVisible: Boolean,
    hasCopyableNumber: Boolean,
    hasMultipleCards: Boolean,
    autoEnterEnabled: Boolean,
    sourceRect: Rect?,
  ): Boolean =
    runCatching {
      activity.enterPictureInPictureMode(
        buildParams(
          context = activity,
          cvvVisible = cvvVisible,
          hasCopyableNumber = hasCopyableNumber,
          hasMultipleCards = hasMultipleCards,
          autoEnterEnabled = autoEnterEnabled,
          sourceRect = sourceRect,
        ),
      )
    }.getOrDefault(false)

  private fun createAction(
    context: Context,
    controlType: Int,
    iconRes: Int,
    title: String,
  ): RemoteAction {
    val intent =
      Intent(ACTION_PIP_CONTROL).apply {
        setPackage(context.packageName)
        putExtra(EXTRA_CONTROL_TYPE, controlType)
      }
    val pendingIntent =
      PendingIntent.getBroadcast(
        context,
        controlType,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    return RemoteAction(
      Icon.createWithResource(context, iconRes),
      title,
      title,
      pendingIntent,
    )
  }
}
