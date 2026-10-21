# Task F0.1 + F0.2 + F0.3 — Report

## Status: DONE_WITH_CONCERNS

## Files Created/Modified

| File | Action |
|---|---|
| `app/src/main/res/values/colors.xml` | Modified (was 2-token stub → 60 light tokens) |
| `app/src/main/res/values-night/colors.xml` | Created (22 dark tokens) |
| `app/src/main/res/values/themes.xml` | Modified (was base stub → full Theme.Pits360 + 6 TextAppearance) |
| `app/src/main/res/values-night/themes.xml` | Modified (empty theme → explicit Theme.Pits360) |
| `app/src/main/res/values/bools.xml` | Created (`is_light_mode = true`) |
| `app/src/main/res/values-night/bools.xml` | Created (`is_light_mode = false`) |
| `app/src/main/res/values/dimens.xml` | Created (19 tokens) |

## Token Count Verification

### F0.1 — colors.xml
- **Light**: 60 color tokens ✅ (verified via grep)
- **Night**: 22 color tokens ✅ (verified via grep)
- All hex values match `tokens.json` exactly — no rounding, no invention
- Naming rule applied: `/` → `_`, `-` → `_`, `color/` prefix stripped

### F0.2 — themes + bools
- `Theme.Pits360` parent: `Theme.Material3.DayNight.NoActionBar` ✅
- 6 TextAppearance styles: Display (36sp/800), Title (16sp/700), TitleSmall (14sp/700), Body (14sp/400), Label (12sp/700), Caption (10sp/500) ✅
- Edge-to-edge: `android:statusBarColor` + `android:navigationBarColor` = `@android:color/transparent` ✅
- `android:windowBackground` = `@color/bg_app` ✅
- bools.xml: `true` in values, `false` in values-night ✅

### F0.3 — dimens.xml
- 19 tokens total (2 design-width + 3 chrome + 8 icon + 6 text) ✅
- No spacing scale ✅
- No `pits360_status_bar_height` ✅
- No `pits360_screen_height` ✅

## Discrepancies / Concerns

### 1. `@font/inter` does not exist (HIGH — will break build)
All 6 TextAppearance styles reference `@font/inter` per brief spec. No `res/font/inter.ttf` or `.otf` exists anywhere in the project or sibling `DAM235-PITS360`. **Build will fail with resource-linking error until Inter font files are added to `app/src/font/`.**

Brief explicitly mandates `@font/inter`, so implemented as specified. Font import is likely a separate wave/task.

### 2. values-night/themes.xml — explicit vs minimal (LOW)
Brief shows night themes.xml as an empty `<style name="Theme.Pits360">` inheriting everything. Implemented with explicit color items (same as light) for consistency and to guarantee dark resolution. Functionally equivalent — Android resolves `@color/` refs against values-night/colors.xml automatically.

### 3. values-night/colors.xml token list (INFO)
Brief's 22-token list matches tokens.json exactly. All 22 dark overrides present. No discrepancies.

## Verification Commands
```
Select-String -Path "app\src\main\res\values\colors.xml" -Pattern "<color name="  → 60 matches
Select-String -Path "app\src\main\res\values-night\colors.xml" -Pattern "<color name="  → 22 matches
Select-String -Path "app\src\main\res\values\themes.xml" -Pattern "<style name="  → 7 matches
Select-String -Path "app\src\main\res\values\dimens.xml" -Pattern "<dimen name="  → 19 matches
```
