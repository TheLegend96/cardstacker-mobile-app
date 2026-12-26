# Privacy Policy — WalletDeck

**Last updated:** December 26, 2026

WalletDeck is an offline payment-card and bank-detail organizer built to keep your card information strictly on your own phone.

## 1. Zero Network Access & Zero Data Collection
- WalletDeck does **not** request Android `INTERNET` or `ACCESS_NETWORK_STATE` permissions.
- The app contains **no analytics, crash telemetry, ad SDKs, tracking pixels, or cloud servers**.
- We do not collect, transmit, sell, or share any personal, financial, or device data.

## 2. How Your Data Is Stored
- Card names, card numbers, expiry dates, CVVs, notes, linked savings account numbers / IFSC codes, and optional card photos are stored **exclusively inside app-private encrypted storage** on your device using Android Keystore (`AES-256-GCM`).
- Android cloud auto-backup is disabled (`android:allowBackup="false"`), so your vault is never uploaded automatically.

## 3. Permissions Used
- **Biometrics / Device Lock (`USE_BIOMETRIC`):** Optional lock screen to open WalletDeck and required check before viewing saved savings account numbers or IFSC codes. Biometric templates stay inside Android's system hardware keystore; WalletDeck never reads or stores fingerprint data.
- **Camera (`CAMERA`, optional):** Used solely when you choose to take a photo of a card front inside the app. Captured images are cropped locally and encrypted on-device.
- **Vibration (`VIBRATE`):** Optional tactile haptic feedback when scrolling cards or using UI actions.

## 4. Encrypted Backups (`.deck` files)
- Exporting a `.deck` backup is entirely user-initiated and encrypted using a passphrase you set.
- You choose where to save or restore `.deck` files through the Android system file picker.

## 5. Clipboard & Screen Privacy
- Copied card numbers are marked sensitive on Android 13+ (`IS_SENSITIVE`) and automatically cleared from the clipboard after 45 seconds when enabled in Settings.
- Screenshot and Recent Apps preview blocking (`FLAG_SECURE`) can be toggled in **Settings → Privacy & lock**.

## 6. Deleting Your Data
- Delete individual cards anytime from the card's **Edit** screen, wipe the entire vault in **Settings → Backup & data**, or uninstall WalletDeck to erase all app-private data.

## 7. Contact
For privacy questions or support regarding WalletDeck, contact via the GitHub repository issues page or your Play Console support email listed on the store listing.
