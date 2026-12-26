package com.deck.wallet.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.deck.wallet.MainActivity
import com.deck.wallet.R
import com.deck.wallet.data.EncryptedCardVault
import com.deck.wallet.shortcuts.DeckIntents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DeckPipWidgetProvider : AppWidgetProvider() {
  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val cards = EncryptedCardVault(context).loadCards()
        val topCard = cards.firstOrNull()
        for (widgetId in appWidgetIds) {
          val views = RemoteViews(context.packageName, R.layout.deck_pip_widget)
          if (topCard != null) {
            views.setTextViewText(R.id.widget_card_title, topCard.nickname)
            views.setTextViewText(
              R.id.widget_card_subtitle,
              "•••• ${topCard.last4} · Tap to float",
            )
          } else {
            views.setTextViewText(R.id.widget_card_title, "WalletDeck")
            views.setTextViewText(R.id.widget_card_subtitle, "Add a card")
          }

          val intent =
            Intent(context, MainActivity::class.java).apply {
              action = if (topCard != null) DeckIntents.ACTION_OPEN_PIP else Intent.ACTION_MAIN
              if (topCard != null) putExtra(DeckIntents.EXTRA_CARD_ID, topCard.id)
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
          val pending =
            PendingIntent.getActivity(
              context,
              widgetId,
              intent,
              PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
          views.setOnClickPendingIntent(R.id.widget_root, pending)
          appWidgetManager.updateAppWidget(widgetId, views)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    fun refreshAll(context: Context) {
      val manager = AppWidgetManager.getInstance(context) ?: return
      val component = ComponentName(context, DeckPipWidgetProvider::class.java)
      val ids = manager.getAppWidgetIds(component)
      if (ids.isEmpty()) return
      val intent =
        Intent(context, DeckPipWidgetProvider::class.java).apply {
          action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
          putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
      context.sendBroadcast(intent)
    }
  }
}
