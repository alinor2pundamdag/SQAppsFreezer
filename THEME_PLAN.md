# SQAppsFreezer — THEME Redesign Plan (Glassy NavTab)
Locked via 1-on-1 with TokenHarbor free AI (deepseek-v4.1-flash:free). PLAN ONLY.

## Scope lock
- Features LOCKED (success na). THEME + NAV CHROME + 3 new screens (Themes/Settings/About) lang.
- Walang gagalawin sa MainViewModel, Room, features, manifest, services, permissions.

## Bottom nav items (UNCHANGED)
Home, Apps, Profiles, Monitor, Help  -> routes: home, apps, profiles, monitor, help
Hamburger destinations -> themes, settings, about

## Default theme
Glassy (dark) — V1 Neon Wave bilang default variant. Old sci-fi dark = "Classic" option.

## The 4 Glassy NavTab variants (exact from video V5 @paulkodes4)
| Variant | Height/Radius | Active indicator | Glass |
|---|---|---|---|
| V1 Neon Wave | 64dp / 32dp | Neon-green wavy hump (wavePhase + offsetY; FastOutSlowIn; 280ms + idle 1200ms) | dark glass, API31 blur 20dp + border; fallback gradient |
| V2 Spotlight | 62dp / 31dp | Green radial spotlight from bottom (alpha/radius/Y; 260ms) | dark glass |
| V3 Bubble Notch | 68dp / 34dp (+10dp bubble) | Raised circular bubble + notch (offsetY -10dp, scale .85->1; spring 0.65/380; 320ms) | dark glass + notch path |
| V4 Frosted Light | 60dp / 30dp | Small dot below (alpha/scale/Y; 180ms) | light cream glass |

All variants: 5 slots mapped to Home/Apps/Profiles/Monitor/Help, weight(1f).

## Compact rules (5 slots)
weight(1f) each; min 48dp touch; icon 20/22dp; label 10sp maxLines=1 ellipsis; pad 8-12dp horiz.

## Hamburger (upper-right of Home)
IconButton in TopAppBar -> DropdownMenu with: Themes, Settings, About.
Settings: theme mode, nav style shortcut, reduce motion, reset. About: name, version (BuildConfig), build type, description.

## Persistence (SharedPreferences, synchronous read before setContent = zero flash)
glassy_nav_variant=String(V1_NEON_WAVE), glassy_nav_enabled=true, glassy_nav_blur=true (API31+ only),
glassy_nav_reduce_motion=false, theme_mode=SYSTEM

## Compatibility
Modifier.blur = API 31+ ONLY (verified sa Android docs). Fallback: gradient+alpha+border sa API 29-30.
reduceMotion auto-ON kung SDK<31 o Honor/HUAWEI (may override).

## New files
theme/: GlassyNavVariant.kt, GlassyNavTokens.kt, GlassRecipe.kt, GlassyNavPrefs.kt
nav/: GlassyNavHost.kt, GlassyNavBar.kt
ui/: HomeHamburgerMenu.kt, ThemesScreen picker (GlassyNavTabSection), SettingsScreen.kt, AboutScreen.kt

## Coupled (minimal)
MainActivity (sync prefs + wrap theme), HomeScreen (add hamburger), ThemesScreen (add picker), Settings/About routes.
