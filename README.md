# Target Uninstaller

A floating target pill that uninstalls apps by aim.

Tap the app icon → no full UI, just a target pill (black rings, red
centre) floating over your home screen. **Drag it onto a home-screen
app icon and release** → Android's own uninstall dialog appears for
that app. Tap the pill instead to pick from a list. Long-press the
pill, drop it on the ✕ zone, tap its notification, or tap the app
icon again to dismiss it.

- Package: `com.ibrahimdalxa.targetuninstaller`
- Kotlin, Views + Material 3 (no Compose), minSdk 26, targetSdk 35

## How it works

1. **MainActivity** is only a setup screen. While a permission is
   missing it shows two grant buttons; once both are granted,
   launching the app starts the pill and closes immediately.
2. **OverlayService** draws the pill with
   `TYPE_APPLICATION_OVERLAY` (foreground service, type
   `specialUse`, with a low-priority "tap to stop" notification).
   Dragging scales it up slightly, buzzes on pickup/drop, shows a
   ✕ dismiss zone, and snaps to an edge when dropped near one.
3. **TargetAccessibilityService** does nothing on events. Only on
   drop does it walk the active window's node tree, collect labelled
   nodes whose bounds contain the pill centre (smallest first),
   and match the label to an installed launchable app
   (exact → case-insensitive → prefix; launcher and self excluded).
4. On a match it fires `Intent(ACTION_DELETE, package:…)`. Android
   always shows its own confirmation — **no app can uninstall
   silently**, and this one doesn't try.
5. **AppPickerActivity** is the fallback grid (tap pill, or when a
   drop identifies nothing): launchable apps, tap → same system
   uninstall dialog.

## Permissions

| Permission | Why |
|---|---|
| Display over other apps (`SYSTEM_ALERT_WINDOW`) | Draw the floating pill |
| Accessibility service | Read the home-screen icon label under the drop point — only on drop, nothing leaves the phone |
| `QUERY_ALL_PACKAGES` | List/match installed launchable apps |
| `REQUEST_DELETE_PACKAGES` | Open the system uninstall dialog |
| `FOREGROUND_SERVICE` + `..._SPECIAL_USE` | Keep the pill alive |
| `POST_NOTIFICATIONS` | The "pill active, tap to stop" notification |
| `VIBRATE` | Pickup/drop haptics |

## Build (no Android Studio needed)

Same route as Volume Toggle: GitHub Actions builds it.

1. Create a GitHub repo (e.g. `Target-Uninstaller`) and upload this
   whole folder, keeping `.github/workflows/build.yml` in place.
2. **Actions → Build & Release Signed APK → Run workflow** for a
   debug APK artifact (`Target-Uninstaller-debug`), or push a tag
   like `v1.0.0` for a signed release APK on the Releases page.
3. Install the APK on your phone. First launch walks you through
   the two permissions; after that, tapping the icon just shows
   the pill.

> Release signing uses a fresh throwaway key per release (no
> secrets stored), so every release has a different signature —
> uninstall the old version before installing a newer release.

## Honest limits

- **Launcher variance is the big one.** Identification depends on
  your launcher exposing icon labels (text or content description)
  in its accessibility tree. Stock Pixel/Samsung launchers usually
  do; some third-party launchers, folders, widgets, and dock icons
  may not, or may label differently. A failed drop just toasts
  "No app found there" — tap the pill and pick from the list.
- **Label matching can be ambiguous** if two apps share a name or
  one name is a prefix of another. Exact matches win; check the
  name in Android's confirmation dialog before tapping OK — that
  dialog is your safety net.
- **Drop accuracy:** the pill *centre* must land on the icon
  (icon + label area). Dropping on empty wallpaper finds nothing.
- **Play Store policy:** Accessibility + `QUERY_ALL_PACKAGES` +
  overlay is a heavily restricted combination. This is a personal
  / sideload tool; publishing it as-is would very likely be
  rejected. Android may also warn when enabling accessibility for
  a sideloaded app ("restricted setting" — allow it in App info).
- System apps without a launcher entry can't be targeted, and
  Android won't uninstall most preinstalled system apps anyway
  (it offers "disable" instead, where allowed).

## Test checklist

- [ ] First launch shows setup; both grant buttons open the right
      Settings screens; returning with both granted starts the pill
- [ ] Pill appears over home screen; drag is smooth, scales up,
      ✕ zone appears; drop on ✕ dismisses
- [ ] Drop on a normal app icon → toast names it → system
      uninstall dialog for that exact app; Cancel keeps it
- [ ] Drop on empty wallpaper → "No app found there" toast
- [ ] Tap pill → picker grid; tap an app → uninstall dialog;
      after uninstalling, grid no longer shows it
- [ ] Long-press pill dismisses; notification tap dismisses;
      tapping app icon while pill is up dismisses
- [ ] Try: dock icon, folder icon, widget, second home screen —
      note which your launcher identifies
- [ ] Rotate / lock-unlock with pill up; pill still works
