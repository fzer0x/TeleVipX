# Changelog

## v1.1.2

### Fixed
- **Telegram 13.5.0+ R8 / DexKit Runtime Fixes (`TelegramDexKitResolver` schema v11):**
  - **`SaveEditsHistory` (`MessageObject#getDialogIdMsg` / `getDialogId`):** added dynamic DexKit resolution for `MessageObject.getDialogId(TLRPC$Message)` and `MessageObject.getDialogId()`, fixing `NoSuchMethodError` on R8-obfuscated Telegram builds (e.g. `h27#B0`).
  - **`ChatHook` (`ChatActivity#headerItem`):** added dynamic DexKit resolution for `ChatActivity#headerItem` (selecting the primary `ActionBarMenuItem` field referenced across `ChatActivity`) plus a runtime `ActionBarMenuItem` type guard in `ChatActivity.getHeaderItem()`, preventing `NoSuchMethodError` when stale fallback field names point to unrelated fields (e.g. a `Drawable`).
  - **`HideSeen` / `GhostMode` (`TL_messages_affectedMessages` R8-stripped `<init>()`):** added `ReflectHelper.newInstanceOrAllocate()` with a `sun.misc.Unsafe.allocateInstance` fallback for `TLObject` subclasses whose no-arg `<init>()` was inlined and stripped by R8 (fixing `NoSuchMethodError: pyc#<init>[]` in `HideSeen.sendFakeReadResponse`).

## v1.1.1

### Fixed
- **Full Telegram 13.5.0+ R8 / DexKit Compatibility (`TelegramDexKitResolver` schema v10):**
  - **Obfuscated `tgnet` / `TLRPC` Resolution:** automatically resolves R8-obfuscated `TLRPC$User`, `TLRPC$UserFull`, `TLRPC$Chat`, `TLRPC$Peer`, `TLRPC$messages_Messages`, `TLRPC$InputPeer`, `TLRPC$InputChannel`, and 22 MTProto request/update classes (via unobfuscated TL field signatures and unique 32-bit `serializeToStream` constructor IDs).
  - **Dynamic `tgnet` Obfuscation Detection (`ClientManager.isTgnetObfuscated`):** detects R8-obfuscated `tgnet` at runtime (cached per `ClassLoader`) instead of only for Nekogram/Cherrygram.
  - **`TLMethod` Signature Compatibility (`GhostMode` & `ShowDeletedMessages`):** automatically detects `org.telegram.tgnet.TLMethod` vs. `TLObject` parameters for `ConnectionsManager#sendRequestInternal` and `MessagesController#deleteMessages` via `ReflectHelper.findMethodExactIfExists`.
  - **Complete Dynamic Resolution of Missing/Stale Symbols:** added DexKit/reflection resolvers for `AndroidUtilities#isTabletInternal`, `FileLoadOperation` (`updateParams` + write-only chunk/request fields), `ChatActivity$ChatMessageCellDelegate#didPressImage`, `ChatActivity#processSelectedOption` / `hasSelectedNoforwardsMessage`, `ProfileActivity#updateProfileData` / `createActionBarMenu`, `PhotoViewer#setIsAboutToSwitchToIndex`, `ActionBarMenuItem`, `SimpleTextView`, `Browser#openUrl`, `LaunchActivity#frameLayout`, `ChatMessageCell#currentTimeString`, `MessageObject#isSecret` / `isSecretMedia` / `canForwardMessage`, `MessagesStorage#database`, `StoriesController`, `VoIPHelper`, and `MessagesController#dialogMessage` / `dialogMessagesByIds` (fixing `ShowDeletedMessages` `ConcurrentHashMap#f` crash).
  - **Fixed `DispatchQueue` Misresolution:** prevents `Utilities.<clinit>` lookup from matching `java.util.regex.Pattern`.
- **TeleVip X Menu Theme Inversion (White-on-White Text in Dark Mode):** `TelegramDexKitResolver` now dynamically resolves `Theme#isCurrentThemeDark` (`ThemeInfo#isDark()` without negation) instead of falling back to `isCurrentThemeDay()`.
- **First-Launch DexKit Race Condition (`ObfuscationManager.current`):** `attemptedLoad` is now set in `finally` after `load(type)` completes so `LaunchActivity#onCreate` waits for an in-flight `prewarmAsync()` DexKit scan instead of receiving `null`.
- **DexKit Cache Reset & Hot Reload Error (`ModuleStatusActivity`):** `hotReloadAll()` now skips `DETACHED` / `UNLOADED` and `system_server` (`android`) targets so resetting the DexKit cache no longer triggers `"No attached entry ... can accept a hot reload"` errors.
- **Stale Menu Listener Cache & Resilient Hooks (`FeatureInitializer`, `FeatureStateManager`, `PreventMedia`, `ConfirmActions`, `ProfileActivity`):** validates cached `ChatOnItemClick`/`ProfileOnItemClick` classes against `ActionBarMenuOnItemClick` before hooking, updates stale `ProfileOnItemClick` entries, guards optional `ChatActivity` secret-media hooks, adds `BaseFragment` `Bundle` fallback for `ProfileActivity.getUserId()`/`getChatId()`, and supports obfuscated `VoIPHelper#startCall` in `ConfirmActions`.

## v1.1.0

### Added
- **Ghost Mode & Privacy:**
  - **Mark as Read Now** (`HideSeen.markDialogReadNow`, `ChatHook` 3-dot menu, and long-press on the Ghost toolbar badge) to mark the current chat as read on-demand without disabling Ghost Mode globally.
  - **Central Per-Chat Privacy Profiles Manager** (`PerChatPrivacyDialog.showProfilesManager`, `PerChatPrivacyManager.getAllProfiles` / `clearAllProfiles`, `MessagesController.getDialogDisplayName`) in TeleVip Settings to inspect, edit, or reset all customized chat profiles in one place.
  - **Android Quick Settings Tile** (`GhostModeTileService` + `ic_ghost_tile.xml`) to toggle Master Ghost Mode directly from the Android status bar via `RemotePreferences` and libxposed API 102 Hot Reload.
  - **Scheduled Ghost Mode** (`GhostSchedule`) supporting same-day and overnight time windows (e.g. `22:00 – 07:00`) with zero background alarms/wake-locks and a 24h `TimePickerDialog` UI in Settings.
  - **Independent Voice / Video-Note Read Receipt Control** (`HideReadMessageContents`) to hide played status (`TL_messages_readMessageContents` / `TL_channels_readMessageContents`) independently of text read receipts, available in both Telegram Settings and Companion Remote Config.
- **Messages, Comfort & Media:**
  - **Live Settings Search Bar** in `SettingsActivity` / `SettingsAdapter` to filter TeleVip settings in real time.
  - **1-Tap Configuration Presets** (`ConfigPresets`: *Stealth Max*, *Balanced*, *Minimal*) with instant live hook synchronization.
  - **Anti-Missclick Call Confirmation** (`ConfirmActions` hooking `VoIPHelper#startCall`) with live enable/disable toggle.
  - **Anti-Delete Deletion Timestamp** (`ShowDeletedMessages.recordDeletedTimestamp` + `MessageTimeModifier`) displaying the deletion time (`HH:mm`) directly on deleted message markers.
  - **Group Keyword & Regex Filter** (`KeywordFilter`) supporting plain keywords and `/regex/` patterns with safe syntax error handling and `[Filtered]` badges in groups/channels.
  - **View-Once Voice & Video Note Support** in `SecretMediaSave` (`MessageObject#isSecretMedia` hook + clearing `message.media.ttl_seconds`).
- **Diagnostics, Testing & CI/CD:**
  - **Hook-Health Traffic Lights** (`🟢`/`🟡`/`🔴`/`⚪`) in `DiagnosticsBuilder` and a visual **Health Summary Banner** in `ModuleStatusActivity`.
  - **1-Tap PII-Sanitized Markdown Bug Report** generator (`DiagnosticsBuilder.buildGitHubIssueMarkdown` & Companion App *Bug Report* button).
  - **Edit History Retention & Storage Controls** (**30 / 90 / 365 days** retention selector + **Clear Edit History** with DB size display, `PRAGMA wal_checkpoint(TRUNCATE)`, and `VACUUM`).
  - **GitHub Actions CI/CD Workflow** (`.github/workflows/ci.yml`) running `testDebugUnitTest`, `lintDebug`, `assembleDebug`, and tagged `assembleRelease` builds.
  - **Expanded Unit Tests** (`TeleVipCoreUnitTest` — 27 tests covering i18n key parity across all 8 locales, SQLite retention/sidecar hardening, `GhostSchedule`, `PerChatPrivacyManager`, `ConfigPresets`, `KeywordFilter`, deleted timestamps, and `DiagnosticsBuilder` health badges).

### Changed
- **Companion App Material 3 Redesign (`ModuleStatusActivity`):** migrated from programmatic legacy widgets to XML layout (`activity_module_status.xml`) with `Theme.Material3.DayNight.NoActionBar`, `MaterialToolbar`, `TabLayout` (*Status / Remote Config / Backup & Tools*), `MaterialCardView`, `MaterialSwitch`, `MaterialButton`, Android 15/16 `EdgeToEdge` window insets, and localized `strings.xml` (English & German).
- **Android 13–16 Predictive Back (`SettingsController`):** registers an `OnBackInvokedCallback` (`PRIORITY_OVERLAY`) on `OnBackInvokedDispatcher` when TeleVip Settings are shown and cleanly unregisters it on hide (with double-hide guard).

### Security
- **SQLite Sidecar Hardening:** `MessageDatabase.hardenDatabaseFiles()` now applies owner-only (`0600`) permissions to `-wal`, `-shm`, and `-journal` sidecar files in addition to `saveMessages.db`.

### Fixed
- **i18n Translation Drift:** added 17 previously missing translation keys to `ar.json`, `fa.json`, and `zh.json` and synchronized all new feature keys across all 8 locales (`ar`, `de`, `en`, `es`, `fa`, `pt`, `ru`, `zh`).

## v1.0.1

### Fixed
- **Open Chat Privacy directly from the chat 3-dot menu:** "Chat Privacy" in chats is now added via `ActionBarMenuItem#addSubItem` with a direct `OnClickListener` and safe popup dismissal (`closeSubMenuSafe`), instead of relying solely on the indirect `lazilyAddSubItem` → `onItemClick` dispatch.
- **Obfuscation-safe `dialogId` & `ActionBar` resolution:** `ChatActivity.getDialogId()` now falls back to the `BaseFragment` `Bundle` (`user_id`, `chat_id`, `enc_id`, `dialog_id`) and a runtime peer-field type scan (`TLRPC$User`/`TLRPC$Chat`/`TLRPC$EncryptedChat`) on R8-obfuscated Telegram clients (e.g. Telegram Web 13.4.6); `BaseFragment.getActionBar()` resolves the primary `ActionBar` from the `BaseFragment` superclass first.
- **More resilient hook management (`ChatHook` / `ProfileHook` / `FeatureInitializer` / `XposedRuntime`):**
  - `XposedRuntime.hook()` now only calls `replaceHook(...)` when `existing.getExecutable()` matches the new target executable.
  - Per-class `hookId` in `ChatHook` and a persistent `ActionBar#setActionBarMenuOnItemClick` hook in `FeatureInitializer` so stale cached listener classes are automatically updated.
  - Type-based fallback for resolving the outer `ChatActivity`/`ProfileActivity` instance regardless of obfuscated `this$0` field names.
