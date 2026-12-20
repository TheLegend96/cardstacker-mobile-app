package com.deck.wallet.shortcuts

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import com.deck.wallet.MainActivity
import com.deck.wallet.R
import com.deck.wallet.model.CardItem

object DeckIntents {
  const val ACTION_OPEN_PIP = "com.deck.wallet.demo.ACTION_OPEN_PIP"
  const val ACTION_OPEN_SCAN = "com.deck.wallet.demo.ACTION_OPEN_SCAN"
  const val EXTRA_CARD_ID = "extra_card_id"
}

object DeckShortcutsHelper {
  fun syncShortcuts(context: Context, cards: List<CardItem>) {
    val shortcutManager = context.getSystemService(ShortcutManager::class.java) ?: return
    val shortcuts = buildList {
      add(
        ShortcutInfo.Builder(context, "shortcut_scan_card")
          .setShortLabel("Scan card")
          .setLongLabel("Scan a new card")
          .setIcon(Icon.createWithResource(context, R.drawable.ic_shortcut_scan))
          .setIntent(
            Intent(context, MainActivity::class.java).apply {
              action = DeckIntents.ACTION_OPEN_SCAN
            },
          )
          .build(),
      )

      cards.filter { it.hasFullNumber || it.digitsOnly.isNotEmpty() }.take(2).forEachIndexed { idx, card ->
        add(
          ShortcutInfo.Builder(context, "shortcut_pip_${card.id.take(24)}")
            .setShortLabel(card.nickname.take(14))
            .setLongLabel("Float ${card.nickname} (•••• ${card.last4})")
            .setRank(idx + 1)
            .setIcon(Icon.createWithResource(context, R.drawable.ic_pip_copy))
            .setIntent(
              Intent(context, MainActivity::class.java).apply {
                action = DeckIntents.ACTION_OPEN_PIP
                putExtra(DeckIntents.EXTRA_CARD_ID, card.id)
              },
            )
            .build(),
        )
      }
    }
    runCatching { shortcutManager.dynamicShortcuts = shortcuts }
  }
}
