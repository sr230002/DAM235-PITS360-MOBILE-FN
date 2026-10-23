# Task F0.5 + F0.6 — Report

**Status: DONE_WITH_CONCERNS**

## F0.5 — Material Symbols webfont

### Files created
- `app/src/main/res/font/material_symbols_outlined.ttf` — 10,728,488 bytes, valid TTF (magic `00 01 00 00`). Downloaded from `google/material-design-icons` repo, `variablefont/MaterialSymbolsOutlined[FILL,GRAD,opsz,wght].ttf` (the brief's `font/` path 404s; Symbols live under `variablefont/`).
- `app/src/main/res/font/material_symbols.xml` — font-family descriptor per brief (GMS provider attributes kept verbatim; font is bundled locally so provider is unused at runtime).
- `app/src/main/res/values/arrays.xml` — `com_google_android_gms_fonts_certs` + dev/prod cert arrays. Real X.509 certs fetched from googlesamples `android-DownloadableFonts` (brief had `...` placeholders). Used `string-array` (canonical AOSP pattern) instead of brief's `<array>` — functionally equivalent for `fontProviderCerts`.

## F0.6 — Base drawables

### Files created (all per brief, verbatim)
- `app/src/main/res/drawable/bg_pill.xml` — rect, `bg_subtle`, 12dp
- `app/src/main/res/drawable/bg_card.xml` — rect, `bg_surface`, 16dp, 1dp `border_default` stroke
- `app/src/main/res/drawable/bg_button_primary.xml` — selector, `action_pressed`/`action_primary`, 12dp
- `app/src/main/res/drawable/bg_button_secondary.xml` — rect, `bg_surface`, 12dp, 1dp `border_default` stroke
- `app/src/main/res/drawable/bg_input.xml` — rect, `bg_surface`, 12dp, 1dp `border_input` stroke
- `app/src/main/res/drawable/bg_chip.xml` — rect, `action_subtle`, 8dp
- `app/src/main/res/drawable/bg_avatar.xml` — oval, `action_subtle`
- `app/src/main/res/drawable/ic_notification_dot.xml` — oval, `status_danger`, 8dp

All referenced colors verified present in `values/colors.xml`.

## Verification

- All 10 new XML files parse as well-formed XML.
- `.\gradlew.bat assembleDebug` → **FAILS**, but NOT due to this task's files. Only errors are 6× `resource style/TextAppearance.Material3.Body1 not found` — **pre-existing bug** in `app/src/main/res/values/themes.xml` (lines 15, 23, 31, 39, 45, 53). `TextAppearance.Material3.Body1` was the alpha name; in `com.google.android.material:material:1.14.0` it is `TextAppearance.Material3.BodyLarge`. No error references any file from this task.

## Concern / follow-up (out of scope, not fixed)

Fix for pre-existing build break: in `themes.xml`, replace all 6 `parent="TextAppearance.Material3.Body1"` with `parent="TextAppearance.Material3.BodyLarge"`. Left untouched — outside this task's brief.
