# Task F2.1–F2.4 Report — Auth Screens

## Status: DONE

## Summary

Implemented all 4 auth screens (Splash, Login, Registro, Role) with ViewBinding, Navigation Component, Material3 components, and all required drawables/strings.

## Files Changed

### Modified
- `app/build.gradle.kts` — enabled `viewBinding = true`

### Created — Java
- `app/src/main/java/com/dramos/pits360/ui/auth/SplashFragment.java`
- `app/src/main/java/com/dramos/pits360/ui/auth/LoginFragment.java`
- `app/src/main/java/com/dramos/pits360/ui/auth/RegistroFragment.java`
- `app/src/main/java/com/dramos/pits360/ui/role/RoleFragment.java`

### Created — Layouts
- `app/src/main/res/layout/fragment_splash.xml`
- `app/src/main/res/layout/fragment_login.xml`
- `app/src/main/res/layout/fragment_registro.xml`
- `app/src/main/res/layout/fragment_role.xml`

### Created — Drawables
- `app/src/main/res/drawable/bg_logo.xml`
- `app/src/main/res/drawable/ic_logo_glyph.xml`
- `app/src/main/res/drawable/ic_logo_badge.xml`
- `app/src/main/res/drawable/ic_check_circle.xml`
- `app/src/main/res/drawable/ic_cloud_done.xml`
- `app/src/main/res/drawable/ic_lock.xml`
- `app/src/main/res/drawable/ic_phone.xml`
- `app/src/main/res/drawable/ic_mail_shield.xml`
- `app/src/main/res/drawable/ic_arrow_back.xml`
- `app/src/main/res/drawable/ic_arrow_forward.xml`

### Modified — Resources
- `app/src/main/res/values/strings.xml` — added all splash/login/registro strings

## Verification

- `.\gradlew.bat assembleDebug --no-daemon -q` — **PASS** (no errors)

## Notes

- SplashFragment uses `Handler.postDelayed(2000ms)` with `isAdded()` guard for auto-nav
- LoginFragment: mock nav to `roleFragment` on CTA, nav to `registroFragment` on link
- RegistroFragment: mock nav to `roleFragment` on CTA, `popBackStack()` on login link
- RoleFragment: BottomNav visible by default (mock cliente role), listener stubbed for F3+
- All copy verbatim from briefs (including "Contranseña" typo in login password hint)
- Dark theme support via existing `values-night/` color overrides
