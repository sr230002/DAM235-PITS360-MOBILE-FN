# Task F1.1–F1.4 Report — Architecture Layer

## Status: DONE

## Build result

```
.\gradlew.bat assembleDebug --no-daemon -q
```
Exit code: 0. APK produced: `app/build/outputs/apk/debug/app-debug.apk` (13 MB).

---

## F1.1 — Navigation Component setup

### Files changed
- `gradle/libs.versions.toml` — added `navigation = "2.7.7"` version + `navigation-fragment-ktx` / `navigation-ui-ktx` library entries
- `app/build.gradle.kts` — added `implementation(libs.navigation.fragment.ktx)` + `implementation(libs.navigation.ui.ktx)`
- `app/src/main/res/navigation/nav_graph.xml` — **new** nav graph with 4 destinations: `SplashFragment` → `LoginFragment` → `RegistroFragment` → `RoleFragment` (start = splash)

### Notes
- `AndroidManifest.xml` already matched the brief — no changes needed.
- Fragment classes (`SplashFragment`, `LoginFragment`, `RegistroFragment`, `RoleFragment`) do not exist yet. Build succeeds because AAPT does not validate fragment class existence at build time — only at runtime. Expected; F2 will create them.

---

## F1.2 — MainActivity refactor

### Files changed
- `app/src/main/java/com/dramos/pits360/MainActivity.java` — rewrote: removed EdgeToEdge/insets boilerplate, added `NavController` + `BottomNavigationView` fields, `getNavController()` / `getBottomNav()` accessors
- `app/src/main/res/layout/activity_main.xml` — rewrote: `CoordinatorLayout` root → `FragmentContainerView` (NavHostFragment, `app:navGraph="@navigation/nav_graph"`) + `BottomNavigationView` (visibility=gone, `app:menu="@menu/bottom_nav_cliente"`)

### Notes
- Brief code followed exactly. EdgeToEdge removed — theme already sets transparent system bars.
- BottomNav starts `GONE` — Fragments will toggle visibility per role.

---

## F1.3 — BottomNav 3 roles

### Files changed
- `app/src/main/res/menu/bottom_nav_cliente.xml` — **new** — 5 items: Inicio, Garaje, Citas, Talleres, Perfil
- `app/src/main/res/menu/bottom_nav_tecnico.xml` — **new** — 3 items: Ordenes, Taller, Perfil
- `app/src/main/res/menu/bottom_nav_admin.xml` — **new** — 5 items: Inicio, Solicitudes, Ordenes, Catalog., Config.
- `app/src/main/res/color/bottom_nav_tint.xml` — **new** — selector: `action_primary` (checked) / `text_muted` (default)
- `app/src/main/res/drawable/ic_home.xml` — **new** placeholder vector
- `app/src/main/res/drawable/ic_directions_car.xml` — **new** placeholder vector
- `app/src/main/res/drawable/ic_calendar_month.xml` — **new** placeholder vector
- `app/src/main/res/drawable/ic_build.xml` — **new** placeholder vector
- `app/src/main/res/drawable/ic_person.xml` — **new** placeholder vector
- `app/src/main/res/drawable/ic_assignment.xml` — **new** placeholder vector
- `app/src/main/res/drawable/ic_inbox.xml` — **new** placeholder vector

### Notes
- All icons use Material Design standard paths with `fillColor="@color/icon_default"`.
- Labels exact per blueprint ("Catalog.", "Config." — not expanded).
- ColorStateList created but not yet wired into `activity_main.xml` — Fragments will apply via `app:itemIconTint` / `app:itemTextColor` when they own the BottomNav.

---

## F1.4 — TopAppBar reusable layout

### Files changed
- `app/src/main/res/layout/pits360_top_app_bar.xml` — **new** — `MaterialToolbar` with `bg_app` background, `icon_default` nav tint, `text_primary` title, `TextAppearance.Pits360.Title` title style

### Notes
- Height uses existing `pits360_top_app_bar_height` (48dp) dimen.
- Reusable via `<include layout="@layout/pits360_top_app_bar"/>` in fragment layouts.

---

## Deviations from brief

None. All briefs followed exactly.

## Risks / follow-ups

- **nav_graph runtime crash**: App will crash on launch until F2 creates `SplashFragment` (start destination). Expected — F2 unblocks.
- **Icon quality**: Placeholder vectors use generic Material paths. May need refinement during visual QA.
- **ColorStateList not wired**: BottomNav tint resource exists but `activity_main.xml` doesn't reference it. Fragments must apply it when making BottomNav visible.
