# Task F0.4 — Inter Font Resources

**Status:** DONE
**Date:** 2026-09-27

## Summary

Downloaded Inter v4.0 from GitHub releases (`rsms/inter` v4.0 zip, 26.6 MB), extracted the 5 required static weights from `extras/ttf/`, and installed them as Android font resources with a `font-family` XML.

## Files Created

| File | Size | Source |
|------|------|--------|
| `app/src/main/res/font/inter_regular.ttf` | 407,056 B | `Inter-4.0.zip` → `extras/ttf/Inter-Regular.ttf` |
| `app/src/main/res/font/inter_medium.ttf` | 411,500 B | `extras/ttf/Inter-Medium.ttf` |
| `app/src/main/res/font/inter_semibold.ttf` | 413,976 B | `extras/ttf/Inter-SemiBold.ttf` |
| `app/src/main/res/font/inter_bold.ttf` | 415,072 B | `extras/ttf/Inter-Bold.ttf` |
| `app/src/main/res/font/inter_extrabold.ttf` | 416,228 B | `extras/ttf/Inter-ExtraBold.ttf` |
| `app/src/main/res/font/inter.xml` | — | font-family descriptor (400/500/600/700/800) |

## Verification

- All 5 TTFs have valid TrueType magic bytes (`00 01 00 00`).
- `inter.xml` parses as valid XML.
- Fonts are the static (non-variable) TTF builds from the official Inter v4.0 release.
- Usage in code: `android:fontFamily="@font/inter"` or `@font/inter_regular` etc.

## Notes

- PowerShell `curl` is aliased to `Invoke-WebRequest`; used `curl.exe` for real curl.
- `Test-Path`/`Copy-Item` reported the font dir missing even though it existed (possible AV/filter driver quirk); used `[System.IO.File]::Copy` directly — succeeded.
- Did not touch `DAM235-PITS360` (read-only sibling).
- No layouts or Activities created.
