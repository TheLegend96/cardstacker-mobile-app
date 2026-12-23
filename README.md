# CardStacker (`Deck`)

**Your offline Android card stack with one-tap Picture-in-Picture checkout.**

<table>
  <tr>
    <td align="center" width="300" valign="top">
      <img src="docs/assets/deck-hero-demo.gif" width="250" alt="Live CardStacker demo: swipe through stacked cards, tap to flip, and tap Float over apps to hover over a checkout form" /><br />
      <sub><strong>Scroll stack · Tap to flip · Float Picture-in-Picture</strong></sub>
    </td>
    <td valign="middle">
      <p>
        <img src="docs/assets/android-only-badge.svg" height="32" alt="Android app only (.apk) — No iOS version" />
      </p>
      <p>
        Keep every credit card, debit card, and linked bank account one swipe away — and float the exact digits, expiry, and CVV over any browser or payment app without switching screens.
      </p>
      <ol>
        <li><strong>Swipe through your stack</strong> one-handed from the lower reach of your screen.</li>
        <li><strong>Tap any card to flip it</strong> for masked digits, one-tap copy, and <code>Float over apps</code>.</li>
        <li><strong>Tap Float over apps</strong> to auto-copy your 16 digits and keep <strong>Expiry</strong> &amp; <strong>CVV</strong> floating in Picture-in-Picture over checkout.</li>
      </ol>
      <p>
        <a href="https://github.com/TheLegend96/cardstacker-mobile-app/releases/download/v0.2.23-demo.5/Deck-Demo-v0.2.23-demo.5.apk">
          <img src="docs/assets/btn-latest-preview.svg" width="340" alt="This is the latest preview — Download Android APK v0.2.23-demo.5 (3.6 MB)" />
        </a>
      </p>
      <p>
        <a href="https://github.com/TheLegend96/cardstacker-mobile-app/releases/download/v0.2.22/CardStacker-mobile-app-v0.2.22.apk">
          <img src="docs/assets/btn-stable-release.svg" width="340" alt="This is the stable app release — Download Android APK v0.2.22 (10.6 MB)" />
        </a>
      </p>
      <p>
        <strong>Built for Android 9+ only</strong> (<code>minSdk 28</code>, no iOS or web app): <strong>Latest preview</strong> (<code>v0.2.23-demo.5</code>, 3.6 MB) includes everything pictured with zero <code>CAMERA</code> or <code>INTERNET</code> permissions. <strong>Stable release</strong> (<code>v0.2.22</code>, 10.6 MB) is the baseline build.
      </p>
    </td>
  </tr>
</table>

- **100% offline**: Zero `INTERNET` permission anywhere, and zero `CAMERA` permission in the [`v0.2.23-demo.5` manifest](https://github.com/TheLegend96/cardstacker-mobile-app/blob/demo/wallet-launch/app/src/main/AndroidManifest.xml)
- **AES-256-GCM local vault**: Hardware-backed key storage via `AndroidKeyStore`
- **All releases & changelog**: [GitHub Releases](https://github.com/TheLegend96/cardstacker-mobile-app/releases)

---

## Why we built CardStacker

Paying by card on mobile usually means bouncing between apps:

1. **Merchant sessions time out when you switch apps.** Leaving Chrome, a ticket app, or a utility portal to dig through a banking app or screenshot folder often reloads the page and clears your checkout state.
2. **Reading or copying card photos gets messy.** Scrolling through `Screenshots` exposes sensitive photos and gives you no quick way to mask digits, copy cleanly, or auto-clear the clipboard afterward.
3. **Cards aren't just 16 digits.** At checkout you need the expiry, CVV, and which card is best suited for the purchase (lounges, dining, zero forex, salary account). During bank transfers you also need your Debit account number and IFSC code — without keeping them in plain-text notes.
4. **A card vault shouldn't phone home.** CardStacker runs completely on-device with zero analytics, zero cloud sync, and zero network permissions.

---

## How it works

### 1. Browse & filter one-handed

Cards sit in an interactive stacked deck near the bottom half of the screen for thumb reach. Swipe vertically through the stack, toggle the metallic dock filters between **All**, **Credit**, and **Debit**, or tap **+** to add a card.

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/01-card-stack.png" width="250" alt="Full stack view with 8 cards and All filter active" /><br />
      <sub><strong>All cards stack</strong><br />Fanned titles and last 4 digits at a glance</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/03-debit-filter.png" width="250" alt="Filtered Debit card view showing 3 debit cards" /><br />
      <sub><strong>Credit & Debit filters</strong><br />Isolate credit or debit cards right from the dock</sub>
    </td>
  </tr>
</table>

### 2. Tap to flip: copy, reveal, or float

Tap the active front card to flip it over cleanly:

- **Masked by default** (`•••• •••• •••• 6995`) with hidden CVV (`•••`) until you tap the eye toggle.
- **One-tap Copy** puts the full number into your clipboard (auto-cleared after 45 seconds when enabled).
- **Float over apps** automatically copies the 16-digit card number and shrinks the card into an Android Picture-in-Picture overlay showing single-line numbers, **Expiry**, and **CVV** while you type in another app.
- **Context tag** (`Best for`) reminds you why you reach for that card (`Travel & lounges`, `Salary account`, and more).

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/02-card-flipped.png" width="220" alt="Flipped card back with masked digits, Copy, Reveal eye toggle, and Float over apps button" /><br />
      <sub><strong>Flipped card back</strong><br />Masked digits + Float over apps</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/02b-card-revealed.png" width="220" alt="Unmasked card back showing full 16 digits and CVV" /><br />
      <sub><strong>Revealed details</strong><br />Tap the eye icon to read all 16 digits</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/07-pip-floating.png" width="220" alt="Floating PiP card showing IDFC FIRST 4147 2091 8830 7024 over checkout" /><br />
      <sub><strong>Live Picture-in-Picture</strong><br />Paste PAN, then read Expiry & CVV directly</sub>
    </td>
  </tr>
</table>

### 3. Debit bank account & IFSC lock

Every Debit card can store its linked **Account number** and **IFSC code** alongside card details. When stored on a Debit card, the flipped card shows a locked **Account** pill next to **Edit** so your account number and IFSC remain behind device biometric or PIN authentication (`Bank account · Locked with fingerprint`) and hidden (`FLAG_SECURE`) when unlocked.

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/03b-debit-back.png" width="250" alt="Flipped Debit card showing locked Account button next to Edit" /><br />
      <sub><strong>Locked Account pill</strong><br />Available on Debit card backs next to Edit</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/05-debit-account-edit.png" width="250" alt="Edit card back showing Expiry, CVV, Best for, Account number, and IFSC code inputs" /><br />
      <sub><strong>Bank details editor</strong><br />Save Account number & IFSC under the fingerprint lock</sub>
    </td>
  </tr>
</table>

### 4. Match your physical cards (16 finishes × 8 patterns)

Customize each card with **16 metallic & tinted finishes** and **8 independent surface patterns** (`Smooth`, `Prism`, `Brushed`, `Fluted`, `Contour`, `Orbit`, `Carbon`, `Horizon`) for 128 combinations:

- Auto-detects card network (`Visa`, `Mastercard`, `RuPay`, `Amex`) as you type, with manual dropdown override.
- Switch between `Credit` and `Debit`, toggle **Favorite** to prioritize a card, and flip the preview card inside the sheet to edit `Expiry`, `CVV`, `Best for`, and Debit bank fields.

<table>
  <tr>
    <td align="center" width="50%">
      <img src="docs/screenshots/04-edit-color-picker.png" width="250" alt="Edit card sheet showing Color swatches, Debit/Visa toggles, Favorite pill, and inputs" /><br />
      <sub><strong>16 color finishes</strong><br />Instant card preview while you customize</sub>
    </td>
    <td align="center" width="50%">
      <img src="docs/screenshots/04b-edit-pattern-picker.png" width="250" alt="Edit card sheet showing Pattern thumbnails Smooth, Prism, Brushed, Fluted" /><br />
      <sub><strong>8 textured patterns</strong><br />Independent gradients & surface textures per finish</sub>
    </td>
  </tr>
</table>

### 5. Privacy, system shortcuts & Settings

Tap the flame mascot at the top of the wallet to open **Settings**:

- **Auto-clear clipboard** — clears copied card numbers after 45s.
- **Float on app switch** — automatically enters Picture-in-Picture when you switch away while viewing a flipped card's details.
- **Lock with fingerprint or PIN** — gates the wallet behind Android biometric / device credential authentication.
- **Hide in screenshots** — sets `FLAG_SECURE` to blank out cards in screen captures and recent app previews.
- **Haptic feedback & Sound effects** — optional tactile detents while fanning through cards and burning deleted cards.
- **Hold to clear all cards** — press-and-hold destructive action to prevent accidental wipes.

The app also provides an Android Quick Settings tile (**Float Card**) and home screen widget (**Deck PiP Card**) for faster launch.

<p align="center">
  <img src="docs/screenshots/06-settings.png" width="260" alt="Settings sheet with clipboard, PiP, lock, screenshot protection, haptics, sound, and hold-to-clear toggles" />
</p>

---

## Quick start: using CardStacker

1. **Install the Android APK**: Tap **This is the latest preview** ([`Deck-Demo-v0.2.23-demo.5.apk`](https://github.com/TheLegend96/cardstacker-mobile-app/releases/download/v0.2.23-demo.5/Deck-Demo-v0.2.23-demo.5.apk)) for everything pictured above, or **This is the stable app release** ([`CardStacker-mobile-app-v0.2.22.apk`](https://github.com/TheLegend96/cardstacker-mobile-app/releases/download/v0.2.22/CardStacker-mobile-app-v0.2.22.apk)), then open the `.apk` on any Android 9+ phone.
2. **Add a card**: Tap **+** in the bottom dock, enter your card name and 16-digit number (network detects automatically), pick **Credit** or **Debit**, choose a **Color** and **Pattern**, then flip/continue to add **Expiry**, **CVV**, and optional **Best for** tag or Debit bank details.
3. **Check out faster**: Tap a card in the stack to flip it, tap **Copy**, or tap **Float over apps** and open Chrome / your payment app — the 16-digit number is already on your clipboard while Expiry and CVV float cleanly on screen.
4. **Harden your privacy**: Tap the top mascot icon to turn on biometric/PIN lock, `Auto-clear clipboard`, and `Hide in screenshots`.

---

## Security & architecture

| Layer | Implementation |
| --- | --- |
| **Encryption at rest** | Card payloads are serialized locally to `deck_cards_v1.enc` inside app-private storage using `AES/GCM/NoPadding` with a 256-bit key stored in `AndroidKeyStore`. |
| **Declared permissions** | In `v0.2.23-demo.5` (`demo/wallet-launch`): `android.permission.USE_BIOMETRIC` and `android.permission.VIBRATE` only (`android:allowBackup="false"`), with no `INTERNET`, `CAMERA`, or storage permissions. (`v0.2.22` on `main` additionally declares optional `CAMERA` for card scanning.) |
| **Screen protection** | Optional app-wide `FLAG_SECURE` plus automatic `FLAG_SECURE` while viewing unlocked bank account / IFSC details. |
| **Tech stack** | Kotlin, Jetpack Compose, Material 3, Android Picture-in-Picture, `minSdk 28`, `targetSdk 36`. |

---

## Building from source

```bash
git clone -b demo/wallet-launch https://github.com/TheLegend96/cardstacker-mobile-app.git
cd cardstacker-mobile-app
./gradlew assembleRelease
```

The release APK is written to `app/build/outputs/apk/release/app-release.apk`.

To install directly onto a connected Android device or emulator:

```bash
./gradlew installDebug
```
