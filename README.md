# TeleVip X

<p>
  <img src="https://img.shields.io/badge/Platform-Android%208.1%2B%20(SDK%2027--36)-green">
  <img src="https://img.shields.io/badge/LibXposed-API%20102-blue">
  <img src="https://img.shields.io/badge/R8%20%2F%20DexKit-Supported-purple">
  <img src="https://img.shields.io/badge/License-GPL--3.0-orange">
</p>

> [!IMPORTANT]
> **Fork & Discontinued Upstream Notice:**
> **TeleVip X** is an **independent, actively maintained fork** of the **discontinued / archived original project [mustafa1dev/TeleVip-LSPosed](https://github.com/mustafa1dev/TeleVip-LSPosed)** by **@mustafa1dev**.
> The original repository is no longer maintained. Full credit for the original TeleVip foundation, architecture, and core features belongs to **@mustafa1dev** (and [Re-Telegram](https://github.com/Sakion-Team/Re-Telegram)).
> **TeleVip X** continues development with a full modernization for **libxposed API 102**, automatic **R8 / DexKit** resolution, **Per-Chat Privacy Profiles**, a full **Companion App**, live unhooking, security hardening, and a refreshed Telegram-native UI.

---

## ✨ Complete Feature Overview

### 👻 Privacy & Ghost Mode
- **Hide "Seen" Status** — independently configurable for **Private Chats** and **Channels / Groups**
- **Mark Read After Send** — keeps chats unread until you send a message or reaction (race-free identity tracking)
- **Hide "Typing..." Indicator** — suppresses typing, recording, and uploading status actions
- **Hide Story View Status** — view stories anonymously without sending read receipts
- **Hide Online Status** — forces outgoing status updates to offline and displays `Offline` on your own profile
- **Hide Phone Number** — removes your phone number from `UserConfig` via `setCurrentUser` / `getCurrentUser` with an O(1) pointer guard (zero hot-path overhead)
- **Global Ghost Exceptions** — Blacklist or Whitelist mode with sign-safe User (`+id`), Group/Channel (`-id`), and Bot API (`-100...`) ID matching
- **One-Tap Master Ghost Toggle** — quick ON/OFF pill in the TeleVip Settings Hero Card

### 🛡️ Granular Per-Chat Privacy Profiles
Accessible directly from the **3-dot menu (`Chat Privacy`)** inside any **Chat** or **Profile**:
- Isolated per `(accountId, dialogId)` with three per-chat controls:
  - **Ghost Mode Policy**: `Inherit global` / `Force Ghost ON` / `Exempt (Ghost OFF)`
  - **Anti-Delete Policy**: `Inherit global` / `Always keep deleted messages` / `Disable Anti-Delete`
  - **Secret / TTL Media**: per-chat **Auto-Save** for incoming self-destructing media
- **Live Ghost Toolbar Indicator**: compact Ghost badge in the `ChatActivity` ActionBar showing at a glance when Ghost Mode is active for the current chat (tap to edit the chat's profile)

### 💬 Messages & History
- **Show Deleted Messages (Anti-Delete)** — blocks remote message deletions in private chats, groups, and channels while still allowing your own self-deletes (channel-scoped `(channelScope, msgId)` tracking)
- **Customizable Deleted Marker Style** — choose between Text (`Deleted`), Trash Icon (`🗑`), or Icon + Text (`🗑 Deleted`)
- **Show Message ID** — prepends `ID <msgId>` to message timestamps
- **Save Edits History** — records previous versions of edited messages in a **multi-account-isolated** SQLite database (`0600` owner-only permissions, WAL mode, 90-day / 10,000-row retention), renders **word-level diffs** asynchronously off the UI thread, and includes one-tap copy

### 📸 Media & Stories
- **Secret Media Save** — unlocks viewing and saving self-destructing (TTL) photos and videos in `PhotoViewer` (backed by a thread-safe LRU cache)
- **Prevent Secret Media Deletion** — blocks secret media read/delete receipts and prevents timer-triggered closing
- **Enable Saving Protected Stories** — allows screenshots and saving stories marked `noforwards`
- **Voice to Music (Save Voice Messages)** — exposes voice notes as savable audio/music items
- **Always Show Save Button** — keeps the save/gallery button visible in `PhotoViewer`
- **Disable Stories** — hides stories across chats, profiles, and story controllers

### 🔓 Content Protection & Security Hardening
- **Remove Content Saving Restrictions** — bypasses `noforwards` restrictions on channels, groups, users, and message forwarding
- **Smart `FLAG_SECURE` Stripping** — enables screenshots & screen recordings in protected chats, secret chats, and stories while **strictly preserving `FLAG_SECURE`** on sensitive screens (`PasscodeView`, `TwoStepVerificationActivity`, `LoginActivity`, `SessionsActivity`, Wallet / `BotWebView`)
- **Block Screenshot Notifications** — blocks both `TL_messages_sendScreenshotNotification` and `SecretChatHelper#sendScreenshotMessage` (including R8 / DexKit resolution)

### 🎨 UI, Navigation & Power-User Extras
- **Hide Pinned Messages** banner in chats
- **Disable Channel Swipe-Back** & **Disable Profile Swipe-Back** gestures
- **Hide Proxy Sponsor** dialog and pinned sponsor channel
- **Block Sponsored Messages** (channel ads & sponsored search peers)
- **Show User / Chat ID** in profiles (tap to copy)
- **Copy Profile Name** on tap
- **Approximate Account Creation Date & Age Estimator** in the Profile 3-dot menu
- **Chat Jump Shortcuts** — *Jump to the Beginning* and *Jump to Message ID* in the Chat 3-dot menu
- **Disable Number Rounding** (`5.3K` → `5300`)
- **Custom Calendar** — Gregorian, Hijri, and Persian (Jalali) date formatting
- **Local Telegram Premium** — unlocks client-side Premium features (including iMe `ForkPremiumPreference`)
- **Download Speed Boost** — 3 account-safe presets (`Normal`, `Fast`, `Ultra` — capped to prevent `FLOOD_WAIT` / account flags)
- **Hide App Update Notifications**
- **Fix TL Scheme Parse Errors** — suppresses `tlSchemeParseException` dialogs
- **Telegraph Client Enhancements** — ad & license check removal on Telegraph
- **Multi-Language Support** — English, German, Arabic, Persian, Spanish, Portuguese, Russian, and Chinese

---

## ⚙️ LibXposed API 102 Architecture & Companion App

- **Native LibXposed API 102**:
  - Immediate `detach()` in `system_server` and non-Telegram processes
  - **Live Unhooking (`FeatureModule` lifecycle)**: disabling any feature immediately removes its hooks via `XposedRuntime.unhookByOwner()` for zero runtime overhead
  - **Atomic Hot Reload**: deterministic explicit Hook-IDs across all hooks, `replaceHook()`, automatic `Activity` recovery via `ActivityThread`, and clean cache/FD release on reload
  - **Hybrid R8 / DexKit Engine**: reflection anchors + DexKit bytecode analysis with Split-APK-aware disk caching and background pre-warming in `onPackageReady`
  - **Unified Zero-DEX-Injection Settings UI**: Telegram-native rounded-card UI built directly on `androidx.recyclerview` (no `InMemoryDexClassLoader`)
- **Full Companion App (`ModuleStatusActivity` via `XposedService`)**:
  - **Framework & Target Dashboard**: API version, capabilities, active scope, running hooked processes, per-target Reload & **Hot Reload All**
  - **Central Remote Config Editor**: configure 20+ features centrally across all scoped Telegram clients via `RemotePreferences` (`televip_prefs`) with Last-Write-Wins conflict resolution
  - **JSON Config Backup & Restore**: type-safe export & import via Android Storage Access Framework (SAF)
  - **DexKit Cache Manager**: remotely trigger DexKit symbol cache invalidation & Hot Reload after Telegram updates
  - **Diagnostics & PII-Sanitized Logging**: redacts phone numbers, Telegram tokens, user file paths, and tagged IDs across both the in-memory ring buffer and Xposed logs

---

## 📱 Supported Telegram Clients

| Client | Package Name |
|---|---|
| Telegram (incl. R8 13.4.6+) | `org.telegram.messenger` |
| Telegram Beta (incl. R8 13.4.6+) | `org.telegram.messenger.beta` |
| Telegram Web (incl. R8 13.4.6+) | `org.telegram.messenger.web` |
| Plus Messenger | `org.telegram.plus` |
| TG Connect | `com.tgconnect.android` |
| Nagram | `xyz.nextalone.nagram` |
| NagramX | `nu.gpu.nagram` |
| Nagram XF | `fork.risin42.nagramx` |
| Nekogram | `tw.nekomimi.nekogram` |
| Cherrygram | `uz.unnarsx.cherrygram` |
| Nicegram | `app.nicegram` |
| iMe | `com.iMe.android` |
| iMe Direct | `com.iMe.android.web` |
| X Plus | `com.xplus.messenger` |
| ForkClient | `org.forkgram.messenger` |
| ForkClient Beta | `org.forkclient.messenger.beta` |
| Forkgram Classic | `org.forkgram.classic` |
| Telegraph | `ir.ilmili.telegraph` |
| Telega | `ru.dahl.messenger` |
| Momogram | `nekox.messenger.broken` |
| Turrit | `org.telegram.group` |

---

## 📋 Requirements

- Android **8.1+** (SDK 27 – SDK 36 / Android 16)
- A **libxposed API 102+** framework (e.g., **Vector 2.2+** / LSPosed API 102+)
- Enable **TeleVip X** in your Xposed manager and scope it to your Telegram client(s)

---

## 📢 Updates

All TeleVip X updates are published on Telegram:
➡️ https://t.me/+gZj737b2yho4ODdi

---

## ⚠️ Disclaimer

> This module is intended for educational and personal customization purposes only. Modifying Telegram clients may violate Telegram's Terms of Service and could result in account restrictions, `FLOOD_WAIT` limits, or suspension. Use at your own risk.

---

## 📄 License

This project is licensed under the **GNU General Public License v3.0 (GPLv3)**.
See the [LICENSE](./LICENSE) file for full details.

---

## 🙏 Credits & Attribution

- **Original Project (Discontinued / Dead Upstream):** [**TeleVip-LSPosed**](https://github.com/mustafa1dev/TeleVip-LSPosed) by **[@mustafa1dev](https://github.com/mustafa1dev)** — TeleVip X is a direct fork of this discontinued project. All credit for the original codebase, multi-client obfuscation architecture, and core Telegram hooks goes to **@mustafa1dev**.
- **Partially based on:** [**Re-Telegram**](https://github.com/Sakion-Team/Re-Telegram) by **Sakion-Team**.
- **Fork & Modernization (TeleVip X):** Maintained by **fzer0x** — libxposed API 102 migration, atomic Hot Reload, live unhooking, R8/DexKit automation, Per-Chat Privacy Profiles, Companion App (Remote Config, SAF Backup/Restore, DexKit Cache Manager), security hardening, and Telegram-native UI redesign.
