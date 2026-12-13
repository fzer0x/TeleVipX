# Changelog

## v1.0.1

### Fixed
- **Open Chat Privacy directly from the chat 3-dot menu:** "Chat Privacy" in chats is now added via `ActionBarMenuItem#addSubItem` with a direct `OnClickListener` and safe popup dismissal (`closeSubMenuSafe`), instead of relying solely on the indirect `lazilyAddSubItem` → `onItemClick` dispatch.
- **Obfuscation-safe `dialogId` & `ActionBar` resolution:** `ChatActivity.getDialogId()` now falls back to the `BaseFragment` `Bundle` (`user_id`, `chat_id`, `enc_id`, `dialog_id`) and a runtime peer-field type scan (`TLRPC$User`/`TLRPC$Chat`/`TLRPC$EncryptedChat`) on R8-obfuscated Telegram clients (e.g. Telegram Web 13.4.6); `BaseFragment.getActionBar()` resolves the primary `ActionBar` from the `BaseFragment` superclass first.
- **More resilient hook management (`ChatHook` / `ProfileHook` / `FeatureInitializer` / `XposedRuntime`):**
  - `XposedRuntime.hook()` now only calls `replaceHook(...)` when `existing.getExecutable()` matches the new target executable.
  - Per-class `hookId` in `ChatHook` and a persistent `ActionBar#setActionBarMenuOnItemClick` hook in `FeatureInitializer` so stale cached listener classes are automatically updated.
  - Type-based fallback for resolving the outer `ChatActivity`/`ProfileActivity` instance regardless of obfuscated `this$0` field names.
