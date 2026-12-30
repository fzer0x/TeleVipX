<div align="center">

<a href="https://github.com/fzer0x/TeleVipX">
  <img src="./assets/banner.svg" alt="TeleVip X — Next-Generation Telegram Xposed Module" width="100%" />
</a>

<p>
  <a href="https://github.com/fzer0x/TeleVipX/releases">
    <img src="https://img.shields.io/badge/v1.1.2-2AABEE?style=flat-square&logo=github&logoColor=white" alt="Version v1.1.2" />
  </a>
  <a href="https://github.com/fzer0x/TeleVipX/actions/workflows/ci.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/fzer0x/TeleVipX/ci.yml?branch=main&style=flat-square&logo=githubactions&logoColor=white&label=CI" alt="Android CI" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.1%E2%80%9316-10B981?style=flat-square&logo=android&logoColor=white" alt="Android 8.1 to 16" />
  <img src="https://img.shields.io/badge/LibXposed-API%20102-6366F1?style=flat-square&logo=kotlin&logoColor=white" alt="LibXposed API 102" />
  <img src="https://img.shields.io/badge/DexKit-R8%20v10-8B5CF6?style=flat-square&logo=androidstudio&logoColor=white" alt="R8 and DexKit v11" />
  <img src="https://img.shields.io/badge/Clients-21%2B-0EA5E9?style=flat-square&logo=telegram&logoColor=white" alt="21+ Supported Telegram Clients" />
  <a href="./LICENSE">
    <img src="https://img.shields.io/badge/License-GPL--3.0-F59E0B?style=flat-square&logo=gnu&logoColor=white" alt="GPL-3.0 License" />
  </a>
  <a href="https://t.me/+gZj737b2yho4ODdi">
    <img src="https://img.shields.io/badge/Telegram-Updates-26A5E4?style=flat-square&logo=telegram&logoColor=white" alt="Telegram Updates Channel" />
  </a>
</p>

<p>
  <a href="#-at-a-glance">✨ Highlights</a> ·
  <a href="#-complete-feature-overview">👻 Features</a> ·
  <a href="#%EF%B8%8F-libxposed-api-102-architecture--companion-app">⚙️ Architecture</a> ·
  <a href="#-supported-telegram-clients">📱 Clients</a> ·
  <a href="#-requirements--quick-start">🚀 Setup</a> ·
  <a href="./CHANGELOG.md">📜 Changelog</a>
</p>

</div>

> [!IMPORTANT]
> **Fork & Discontinued Upstream Notice:**
> **TeleVip X** is an **independent, actively maintained fork** of the **discontinued / archived original project [mustafa1dev/TeleVip-LSPosed](https://github.com/mustafa1dev/TeleVip-LSPosed)** by **@mustafa1dev**.
> Full credit for the original TeleVip foundation, architecture, and core features belongs to **@mustafa1dev** (and [Re-Telegram](https://github.com/Sakion-Team/Re-Telegram)).
> **TeleVip X** continues development with a full modernization for **libxposed API 102**, automatic **R8 / DexKit v10** resolution (incl. Telegram 13.5.0+ obfuscated `tgnet`), **Per-Chat Privacy Profiles**, **Scheduled Ghost Mode & Quick Settings Tile**, a **Material 3 Companion App**, live unhooking, security hardening, and a refreshed Telegram-native UI.

<p align="center">
  <img src="./assets/divider.svg" alt="" width="100%" />
</p>

## ✨ At a Glance

- **👻 Next-Level Ghost Mode** — independent private/group read-receipt control, **voice & video-note** read blocking, **Scheduled Ghost Mode** (same-day & overnight windows), **Android Quick Settings Tile**, and on-demand *Mark as Read Now*.
- **🛡️ Granular Per-Chat Privacy** — override Ghost Mode, Anti-Delete, and Secret/TTL Media Auto-Save per `(accountId, dialogId)` from any chat's 3-dot menu, the live **Ghost Toolbar Badge**, or the central **Profiles Manager**.
- **🧬 Hybrid R8 / DexKit v10 Engine** — automatic bytecode resolution for **Telegram 13.5.0+** R8-obfuscated `tgnet`/`TLRPC` classes & 21+ clients, with Split-APK-aware disk caching and background pre-warming.
- **⚡ LibXposed API 102 & Hot Reload** — **Atomic Hot Reload**, **Live Unhooking** for zero runtime overhead when disabled, immediate `system_server` detach, and a **Zero-DEX-Injection** Telegram-native UI with Predictive Back.
- **💬 Anti-Delete, Diffs & Filters** — keep deleted messages with **deletion timestamps (`HH:mm`)**, track edits with async **word-level diffs** in a `0600`-hardened WAL SQLite DB, and mute group spam with **Keyword & Regex Filters**.
- **🎛️ Material 3 Companion App** — central Remote Config across all scoped clients, **Hook-Health Traffic Lights** (`🟢`/`🟡`/`🔴`/`⚪`), SAF JSON Backup & Restore, DexKit Cache Manager, and **1-Tap PII-Sanitized Bug Reports**.

<p align="center">
  <img src="./assets/divider.svg" alt="" width="100%" />
</p>

## 👻 Complete Feature Overview

<details open>
<summary><b>👻 Privacy, Ghost Mode &amp; Scheduling</b> — <i>Stealth receipts, QS Tile, schedules &amp; exceptions</i></summary>
<br />

- **Hide "Seen" Status** — independently configurable for **Private Chats** and **Channels / Groups**
- **Independent Voice & Video-Note Read Receipts** — hide played status (`TL_messages_readMessageContents` / `TL_channels_readMessageContents`) independently of text read receipts
- **Mark Read After Send** — keeps chats unread until you send a message or reaction (race-free identity tracking)
- **Mark as Read Now** — mark the current chat as read on-demand from the 3-dot menu or by **long-pressing the Ghost toolbar badge** without disabling Ghost Mode globally
- **Scheduled Ghost Mode** — automatic same-day or overnight time windows (e.g. `22:00 – 07:00`) with zero background alarms/wake-locks and a 24h `TimePickerDialog`
- **Android Quick Settings Tile** — toggle Master Ghost Mode directly from the Android status bar via `RemotePreferences` and API 102 Hot Reload
- **Hide "Typing..." Indicator** — suppresses typing, recording, and uploading status actions
- **Hide Story View Status** — view stories anonymously without sending read receipts
- **Hide Online Status** — forces outgoing status updates to offline and displays `Offline` on your own profile
- **Hide Phone Number** — removes your phone number from `UserConfig` via `setCurrentUser` / `getCurrentUser` with an O(1) pointer guard (zero hot-path overhead)
- **Global Ghost Exceptions** — Blacklist or Whitelist mode with sign-safe User (`+id`), Group/Channel (`-id`), and Bot API (`-100...`) ID matching
- **One-Tap Master Ghost Toggle** — quick ON/OFF pill in the TeleVip Settings Hero Card

</details>

<details>
<summary><b>🛡️ Granular Per-Chat Privacy Profiles</b> — <i>Per-chat overrides, live toolbar badge &amp; central manager</i></summary>
<br />

Accessible directly from the **3-dot menu (`Chat Privacy`)** inside any **Chat** or **Profile**, or centrally via **Per-Chat Profiles Manager** in TeleVip Settings:
- Isolated per `(accountId, dialogId)` with three per-chat controls:
  - **Ghost Mode Policy**: `Inherit global` / `Force Ghost ON` / `Exempt (Ghost OFF)`
  - **Anti-Delete Policy**: `Inherit global` / `Always keep deleted messages` / `Disable Anti-Delete`
  - **Secret / TTL Media**: per-chat **Auto-Save** for incoming self-destructing media
- **Live Ghost Toolbar Indicator**: compact Ghost badge in the `ChatActivity` ActionBar showing at a glance when Ghost Mode is active for the current chat (tap to edit profile, **long-press** to *Mark as Read Now*)
- **Central Per-Chat Profiles Manager**: inspect, edit, or reset all customized chat profiles in one place with resolved dialog display names

</details>

<details>
<summary><b>💬 Messages, Anti-Delete, Edit History &amp; Filters</b> — <i>Deletion timestamps, word diffs &amp; regex filtering</i></summary>
<br />

- **Show Deleted Messages (Anti-Delete)** — blocks remote message deletions in private chats, groups, and channels while still allowing your own self-deletes (channel-scoped `(channelScope, msgId)` tracking)
- **Deletion Timestamps (`HH:mm`)** — displays the exact deletion time directly on deleted message markers
- **Customizable Deleted Marker Style** — choose between Text (`Deleted`), Trash Icon (`🗑`), or Icon + Text (`🗑 Deleted`)
- **Save Edits History** — records previous versions of edited messages in a **multi-account-isolated** SQLite database (`0600` owner-only permissions on DB + `-wal`/`-shm`/`-journal` sidecars, WAL mode, configurable **30 / 90 / 365-day** retention, DB size display, `VACUUM` cleanup), renders **word-level diffs** asynchronously off the UI thread, and includes one-tap copy
- **Group Keyword & Regex Filter** — filter unwanted messages in groups and channels using plain keywords or `/regex/` patterns with safe syntax error handling and `[Filtered]` badges
- **Show Message ID** — prepends `ID <msgId>` to message timestamps

</details>

<details>
<summary><b>📸 Media, View-Once &amp; Stories</b> — <i>Secret media, view-once voice/video notes &amp; protected stories</i></summary>
<br />

- **Secret Media & View-Once Save** — unlocks viewing and saving self-destructing (TTL) photos, videos, and **view-once voice & video notes** in `PhotoViewer` (backed by a thread-safe LRU cache)
- **Prevent Secret Media Deletion** — blocks secret media read/delete receipts and prevents timer-triggered closing
- **Enable Saving Protected Stories** — allows screenshots and saving stories marked `noforwards`
- **Voice to Music (Save Voice Messages)** — exposes voice notes as savable audio/music items
- **Always Show Save Button** — keeps the save/gallery button visible in `PhotoViewer`
- **Disable Stories** — hides stories across chats, profiles, and story controllers

</details>

<details>
<summary><b>🔓 Content Protection &amp; Security Hardening</b> — <i>Smart FLAG_SECURE &amp; screenshot stealth</i></summary>
<br />

- **Remove Content Saving Restrictions** — bypasses `noforwards` restrictions on channels, groups, users, and message forwarding
- **Smart `FLAG_SECURE` Stripping** — enables screenshots & screen recordings in protected chats, secret chats, and stories while **strictly preserving `FLAG_SECURE`** on sensitive screens (`PasscodeView`, `TwoStepVerificationActivity`, `LoginActivity`, `SessionsActivity`, Wallet / `BotWebView`)
- **Block Screenshot Notifications** — blocks both `TL_messages_sendScreenshotNotification` and `SecretChatHelper#sendScreenshotMessage` (including R8 / DexKit resolution)

</details>

<details>
<summary><b>🎨 UI, Presets, Navigation &amp; Power-User Extras</b> — <i>Live search, 1-tap presets, anti-missclick &amp; 8 locales</i></summary>
<br />

- **Live Settings Search Bar** — filter all TeleVip settings in real time
- **1-Tap Configuration Presets** — instantly apply *Stealth Max*, *Balanced*, or *Minimal* with live hook synchronization
- **Anti-Missclick Call Confirmation** — confirmation prompt before starting voice/video calls (`VoIPHelper#startCall`, R8-compatible)
- **Android 13–16 Predictive Back** — native `OnBackInvokedCallback` integration in TeleVip Settings
- **Hide Pinned Messages** banner in chats
- **Disable Channel Swipe-Back** & **Disable Profile Swipe-Back** gestures
- **Hide Proxy Sponsor** dialog and pinned sponsor channel
- **Block Sponsored Messages** (channel ads & sponsored search peers)
- **Show User / Chat ID** in profiles (tap to copy) & **Copy Profile Name** on tap
- **Approximate Account Creation Date & Age Estimator** in the Profile 3-dot menu
- **Chat Jump Shortcuts** — *Jump to the Beginning* and *Jump to Message ID* in the Chat 3-dot menu
- **Disable Number Rounding** (`5.3K` → `5300`)
- **Custom Calendar** — Gregorian, Hijri, and Persian (Jalali) date formatting
- **Local Telegram Premium** — unlocks client-side Premium features (including iMe `ForkPremiumPreference`)
- **Download Speed Boost** — 3 account-safe presets (`Normal`, `Fast`, `Ultra` — capped to prevent `FLOOD_WAIT` / account flags)
- **Hide App Update Notifications** & **Fix TL Scheme Parse Errors** (`tlSchemeParseException`)
- **Telegraph Client Enhancements** — ad & license check removal on Telegraph
- **Multi-Language Support (8 Locales)** — English, German, Arabic, Persian, Spanish, Portuguese, Russian, and Chinese (verified by automated i18n key-parity unit tests)

</details>

<p align="center">
  <img src="./assets/divider.svg" alt="" width="100%" />
</p>

## ⚙️ LibXposed API 102 Architecture & Companion App

<p align="center">
  <img src="./assets/architecture.svg" alt="TeleVip X LibXposed API 102 Runtime Pipeline" width="100%" />
</p>

- **Native LibXposed API 102 Engine** — immediate `detach()` in `system_server` & non-Telegram processes, **Live Unhooking** via `XposedRuntime.unhookByOwner()`, **Atomic Hot Reload** with deterministic Hook-IDs, **Hybrid R8 / DexKit v10** with dynamic `tgnet`/`TLRPC` resolution & Split-APK disk cache, and a **Zero-DEX-Injection** UI built natively on `androidx.recyclerview`.
- **Material 3 Companion App** — Edge-to-Edge M3 dashboard (*Status*, *Remote Config*, *Backup & Tools*), **Hook-Health Traffic Lights** (`🟢`/`🟡`/`🔴`/`⚪`), central `RemotePreferences` sync (Last-Write-Wins), **SAF JSON Backup & Restore**, remote **DexKit Cache Reset & Hot Reload**, and **1-Tap PII-Sanitized Bug Reports** (redacts phone numbers, tokens, paths & IDs).

<p align="center">
  <img src="./assets/divider.svg" alt="" width="100%" />
</p>

## 📱 Supported Telegram Clients

<details>
<summary><b>View all 21+ supported Telegram clients &amp; package names</b> (incl. Telegram 13.5.0+ R8 builds)</summary>
<br />

| Client | Package Name |
| :--- | :--- |
| **Telegram** *(R8 13.5.0+)* | `org.telegram.messenger` |
| **Telegram Beta** *(R8 13.5.0+)* | `org.telegram.messenger.beta` |
| **Telegram Web** *(R8 13.5.0+)* | `org.telegram.messenger.web` |
| **Plus Messenger** | `org.telegram.plus` |
| **TG Connect** | `com.tgconnect.android` |
| **Nagram** | `xyz.nextalone.nagram` |
| **NagramX** | `nu.gpu.nagram` |
| **Nagram XF** | `fork.risin42.nagramx` |
| **Nekogram** | `tw.nekomimi.nekogram` |
| **Cherrygram** | `uz.unnarsx.cherrygram` |
| **Nicegram** | `app.nicegram` |
| **iMe** | `com.iMe.android` |
| **iMe Direct** | `com.iMe.android.web` |
| **X Plus** | `com.xplus.messenger` |
| **ForkClient** | `org.forkgram.messenger` |
| **ForkClient Beta** | `org.forkclient.messenger.beta` |
| **Forkgram Classic** | `org.forkgram.classic` |
| **Telegraph** | `ir.ilmili.telegraph` |
| **Telega** | `ru.dahl.messenger` |
| **Momogram** | `nekox.messenger.broken` |
| **Turrit** | `org.telegram.group` |

</details>

<p align="center">
  <img src="./assets/divider.svg" alt="" width="100%" />
</p>

## 🚀 Requirements & Quick Start

1. **System Requirements** — Android **8.1 – 16** (SDK 27 – SDK 36) with a **libxposed API 102+** framework (e.g., **Vector 2.2+** / LSPosed API 102+)
2. **Install & Scope** — Install the latest **TeleVip X** APK from [Releases](https://github.com/fzer0x/TeleVipX/releases) or our [Telegram Channel](https://t.me/+gZj737b2yho4ODdi), enable it in your Xposed manager, and scope it to your Telegram client(s)
3. **Configure & Reload** — Force-stop and reopen Telegram, or use the **TeleVip X Companion App** to configure features centrally and trigger **Hot Reload All**

> [!TIP]
> Add the **Ghost Mode Quick Settings Tile** to your Android status bar for instant 1-tap stealth, or pick a **1-Tap Preset** (*Stealth Max*, *Balanced*, *Minimal*) inside TeleVip Settings to get started in seconds.

<p align="center">
  <img src="./assets/divider.svg" alt="" width="100%" />
</p>

## 📢 Updates & Community

<div align="center">

All TeleVip X releases, previews, and announcements are published on Telegram:

<p>
  <a href="https://t.me/+gZj737b2yho4ODdi">
    <img src="https://img.shields.io/badge/Join%20Telegram%20Channel-2AABEE?style=flat-square&logo=telegram&logoColor=white" alt="Join TeleVip X on Telegram" />
  </a>
  <a href="./CHANGELOG.md">
    <img src="https://img.shields.io/badge/Full%20Changelog-6366F1?style=flat-square&logo=markdown&logoColor=white" alt="Read Full Changelog" />
  </a>
</p>

</div>

---

## ⚠️ Disclaimer

> [!CAUTION]
> This module is intended for educational and personal customization purposes only. Modifying Telegram clients may violate Telegram's Terms of Service and could result in account restrictions, `FLOOD_WAIT` limits, or suspension. Use at your own risk.

---

## 📄 License

This project is licensed under the **GNU General Public License v3.0 (GPLv3)**.
See the [LICENSE](./LICENSE) file for full details.

---

## 🙏 Credits & Attribution

- **Original Project (Discontinued / Dead Upstream):** [**TeleVip-LSPosed**](https://github.com/mustafa1dev/TeleVip-LSPosed) by **[@mustafa1dev](https://github.com/mustafa1dev)** — TeleVip X is a direct fork of this discontinued project. All credit for the original codebase, multi-client obfuscation architecture, and core Telegram hooks goes to **@mustafa1dev**.
- **Partially based on:** [**Re-Telegram**](https://github.com/Sakion-Team/Re-Telegram) by **Sakion-Team**.
- **Fork & Modernization (TeleVip X):** Maintained by **[fzer0x](https://github.com/fzer0x)** — libxposed API 102 migration, atomic Hot Reload, live unhooking, R8/DexKit v10 automation, Per-Chat Privacy Profiles, Scheduled Ghost Mode & QS Tile, Material 3 Companion App (Remote Config, SAF Backup/Restore, DexKit Cache Manager, Hook-Health Telemetry, PII-Sanitized Bug Report), security hardening, and Telegram-native UI redesign.

<div align="center">
  <img src="./assets/footer.svg" alt="TeleVip X — Open Source under GPLv3" width="100%" />
</div>
