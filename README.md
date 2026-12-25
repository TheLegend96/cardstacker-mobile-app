# CardStacker (Deck)

Offline Android card wallet with floating Picture-in-Picture checkout.

<table>
  <tr>
    <td align="left" valign="middle">
      <p>
        Keep every credit card, debit card, and linked bank account one swipe away. Flip any card to copy or float the 16 digits, expiry, and CVV over your browser or payment app without switching screens.
      </p>
      <p>
        <strong>How it works</strong>
      </p>
      <ol>
        <li>Swipe vertically through the bottom card stack</li>
        <li>Tap a card to flip it for masked digits, CVV, and <code>Float over apps</code></li>
        <li>Float the card in Picture-in-Picture with your number copied to the clipboard</li>
      </ol>
      <p>
        <strong>Download for Android 9+</strong>
      </p>
      <p>
        <a href="https://github.com/TheLegend96/cardstacker-mobile-app/releases/download/v0.2.23-demo.10/Deck-Demo-v0.2.23-demo.10.apk">
          <img src="docs/assets/btn-latest-preview.svg" width="265" alt="This is the latest preview — Android APK v0.2.23-demo.10" />
        </a>
        &nbsp;
        <a href="https://github.com/TheLegend96/cardstacker-mobile-app/releases/download/v0.2.22/CardStacker-mobile-app-v0.2.22.apk">
          <img src="docs/assets/btn-stable-release.svg" width="265" alt="This is the stable app release — Android APK v0.2.22" />
        </a>
      </p>
      <p>
        <strong>Android only</strong> — No iOS or web version. Soon available to download on <strong>Google Play</strong>; install directly via APK in the meantime.
      </p>
      <p>
        <code>v0.2.23-demo.10</code> (4.2 MB) adds Stack / Grid / List modes with spatial lift-and-flip transitions, floating `Credit / Savings` dock, custom front card photos with adaptive floating titles, and layered chevron Settings. <code>v0.2.22</code> (10.6 MB) is the earlier baseline release.
      </p>
    </td>
    <td align="left" width="270" valign="top">
      <img src="docs/assets/deck-hero-demo.gif" width="248" alt="Live CardStacker flow: scroll stack, flip card, enable Picture-in-Picture over checkout" /><br />
      <sub>Scroll cards · Tap to flip · Float PiP</sub>
    </td>
  </tr>
</table>

## Why CardStacker exists

- **Payment pages reset when you switch apps.** Leaving Chrome, travel apps, or merchant checkouts to check your banking app or photo gallery often reloads the session and drops OTP timers.
- **Screenshot folders expose sensitive data.** Saving photos of cards leaves full numbers and CVVs unencrypted with no quick masking or clipboard auto-clear.
- **Checkout needs context beyond 16 digits.** Alongside card number, expiry, and CVV, each card carries a `Best for` note (lounges, dining, zero forex, salary) and Debit cards keep account numbers and IFSC codes behind a fingerprint lock.
- **Zero network exposure.** Card data stays on-device encrypted with `AndroidKeyStore`, with zero `INTERNET` permission in the manifest.

---

## Product walkthrough

### 1. Thumb-reach stack and filters

Cards stack toward the lower half of the screen for one-handed use. Swipe vertically to move through cards, switch filters (`All`, `Credit`, `Debit`), or tap `+` on the dock to add a card.

<table>
  <tr>
    <td align="left" width="280">
      <img src="docs/screenshots/01-card-stack.png" width="248" alt="Fanned card stack with titanium dock and All/Credit/Debit filter" /><br />
      <strong>Full card stack</strong><br />
      <sub>Card titles and last 4 digits fanned above the dock</sub>
    </td>
    <td align="left" width="280">
      <img src="docs/screenshots/03-debit-filter.png" width="248" alt="Filtered Debit card view showing 3 debit cards" /><br />
      <strong>Credit and Debit filters</strong><br />
      <sub>Switch card sets directly from the bottom bar</sub>
    </td>
  </tr>
</table>

### 2. Tap to flip, reveal, or float

Tap the front card to turn it over. Numbers stay masked (`•••• •••• •••• 6995`) until you reveal them, and `Float over apps` copies the 16 digits while opening Picture-in-Picture over checkout.

<table>
  <tr>
    <td align="left" width="250">
      <img src="docs/screenshots/02-card-flipped.png" width="220" alt="Flipped card back with masked digits, Copy, Reveal eye toggle, and Float over apps" /><br />
      <strong>Flipped card back</strong><br />
      <sub>Masked digits, copy button, and Float over apps</sub>
    </td>
    <td align="left" width="250">
      <img src="docs/screenshots/02b-card-revealed.png" width="220" alt="Unmasked card back showing full 16 digits and CVV" /><br />
      <strong>Revealed details</strong><br />
      <sub>Tap the eye toggle to unmask all 16 digits and CVV</sub>
    </td>
    <td align="left" width="250">
      <img src="docs/screenshots/07-pip-floating.png" width="220" alt="Floating PiP card showing IDFC FIRST 4147 2091 8830 7024 over checkout" /><br />
      <strong>Floating PiP over checkout</strong><br />
      <sub>Single-line digits, expiry, and CVV stay visible on top</sub>
    </td>
  </tr>
</table>

### 3. Fingerprint lock for Debit account details

Debit cards can store a linked `Account number` and `IFSC code`. On the card back, those details sit behind the `Account` lock button (`Bank account · Locked with fingerprint`) and enable `FLAG_SECURE` when unlocked.

<table>
  <tr>
    <td align="left" width="280">
      <img src="docs/screenshots/03b-debit-back.png" width="248" alt="Flipped Debit card showing locked Account button next to Edit" /><br />
      <strong>Locked Account pill</strong><br />
      <sub>Sits beside Edit on Debit cards with saved bank info</sub>
    </td>
    <td align="left" width="280">
      <img src="docs/screenshots/05-debit-account-edit.png" width="248" alt="Edit card back showing Expiry, CVV, Best for, Account number, and IFSC code inputs" /><br />
      <strong>Bank details editor</strong><br />
      <sub>Add Account number and IFSC beneath card details</sub>
    </td>
  </tr>
</table>

### 4. Card finishes and patterns

Match your physical cards across 16 color finishes and 8 independent patterns (`Smooth`, `Prism`, `Brushed`, `Fluted`, `Contour`, `Orbit`, `Carbon`, `Horizon`). Networks (`Visa`, `Mastercard`, `RuPay`, `Amex`) auto-detect as you type, and `Favorite` pins priority cards first.

<table>
  <tr>
    <td align="left" width="280">
      <img src="docs/screenshots/04-edit-color-picker.png" width="248" alt="Edit card sheet showing Color swatches, Debit/Visa toggles, Favorite pill, and inputs" /><br />
      <strong>16 color finishes</strong><br />
      <sub>Live card preview updates as you pick finishes</sub>
    </td>
    <td align="left" width="280">
      <img src="docs/screenshots/04b-edit-pattern-picker.png" width="248" alt="Edit card sheet showing Pattern thumbnails Smooth, Prism, Brushed, Fluted" /><br />
      <strong>8 textured patterns</strong><br />
      <sub>Pair any surface pattern with any color finish</sub>
    </td>
  </tr>
</table>

### 5. Settings, system shortcuts, and safety

Tap the flame mascot at the top of the wallet to open **Settings**. CardStacker also includes an Android Quick Settings tile (`Float Card`) and home screen widget (`Deck PiP Card`).

<table>
  <tr>
    <td align="left" width="270" valign="top">
      <img src="docs/screenshots/06-settings.png" width="248" alt="Settings sheet with clipboard, PiP, lock, screenshot protection, haptics, sound, and hold-to-clear controls" /><br />
      <sub>Settings modal</sub>
    </td>
    <td align="left" valign="middle">
      <ul>
        <li><strong>Auto-clear clipboard</strong> — Clears copied card numbers after 45s</li>
        <li><strong>Float on app switch</strong> — Enters Picture-in-Picture automatically when switching apps from a card back</li>
        <li><strong>Lock with fingerprint or PIN</strong> — Gates wallet access with Android biometric or device credential auth</li>
        <li><strong>Hide in screenshots</strong> — Applies <code>FLAG_SECURE</code> across screens and recent previews</li>
        <li><strong>Haptic feedback and sound effects</strong> — Optional tactile and subtle audio cues on scroll and delete</li>
        <li><strong>Hold to clear all cards</strong> — Press-and-hold confirmation to prevent accidental wipes</li>
      </ul>
    </td>
  </tr>
</table>

---

## Quick start

1. **Install on Android 9+** — Tap **This is the latest preview** ([`Deck-Demo-v0.2.23-demo.10.apk`](https://github.com/TheLegend96/cardstacker-mobile-app/releases/download/v0.2.23-demo.10/Deck-Demo-v0.2.23-demo.10.apk)) for all preview features including Stack / Grid / List spatial flip, custom card photo capture, `Credit / Savings` filters, and layered Settings, or **This is the stable app release** ([`CardStacker-mobile-app-v0.2.22.apk`](https://github.com/TheLegend96/cardstacker-mobile-app/releases/download/v0.2.22/CardStacker-mobile-app-v0.2.22.apk)), or see all builds on [GitHub Releases](https://github.com/TheLegend96/cardstacker-mobile-app/releases) (Google Play listing coming soon).
2. **Add your first card** — Tap `+` on the dock, enter card name and 16 digits, select Credit or Debit, pick a finish and pattern, then flip to add expiry, CVV, `Best for`, or bank details.
3. **Float at checkout** — Tap a card to flip it, tap `Float over apps`, and open Chrome or any payment app with the number on your clipboard and Expiry + CVV floating on screen.

---

## Security and architecture

| Layer | Implementation |
| --- | --- |
| Encryption at rest | Local file `deck_cards_v1.enc` encrypted with `AES/GCM/NoPadding` using a 256-bit key stored in `AndroidKeyStore` |
| Declared permissions | `v0.2.23-demo.10` (`demo/wallet-launch`): `CAMERA` (optional photo snap), `USE_BIOMETRIC`, `USE_FINGERPRINT`, and `VIBRATE` (`allowBackup="false"`, zero `INTERNET`) |
| Screen protection | Optional app-wide `FLAG_SECURE` plus automatic `FLAG_SECURE` when unlocked bank account details are open |
| Stack | Kotlin, Jetpack Compose, Material 3, Android Picture-in-Picture, `minSdk 28`, `targetSdk 36` |

## Build from source

```bash
git clone -b demo/wallet-launch https://github.com/TheLegend96/cardstacker-mobile-app.git
cd cardstacker-mobile-app
./gradlew assembleRelease
```

The release APK is built at `app/build/outputs/apk/release/app-release.apk`. To install a debug build directly onto a connected Android device:

```bash
./gradlew installDebug
```
