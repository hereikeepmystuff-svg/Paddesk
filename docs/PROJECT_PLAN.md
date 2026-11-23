# PadDesk: full desktop mode for Xiaomi Pad 7

Working name: **PadDesk**. Target: Xiaomi Pad 7 (HyperOS 2, Android 15). Reference product: Samsung DeX (for feature ideas only).

## 1. Goal

A complete desktop environment that runs:

1. on an external monitor connected over USB-C, with the tablet free for other use or acting as a touchpad, and
2. on the tablet's own screen, launched on demand.

"Complete" means: freely sized and movable windows, snapping, taskbar with running apps, start menu, app switching, keyboard and mouse shortcuts, notifications, per-display scaling, and persistent window layouts. It is not just a home-screen launcher.

## 2. Starting facts

| Fact | Consequence |
|---|---|
| Pad 7 already ships HyperOS "Workstation mode" (floating, resizable windows, toggled from Control Center). | Our value is what it lacks, not basic floating windows. Be honest about this in the pitch. |
| Pad 7 USB-C is USB 3.2 Gen 1 and supports wired video out. | Hardware is capable. |
| Whether HyperOS **extends** to a monitor or only **mirrors** is unverified; some Pad 7 Pro owners say extend is missing. | Single biggest risk. Settled by Phase 0 spike. |
| Android 15 AOSP desktop windowing is a developer preview; per-display desktop windowing arrives in Android 17. Pad 7 gets 2 Android upgrades. | Google's native desktop will not arrive for this device. We build our own shell. |
| No root, no custom ROM assumed. Privileges come from **Shizuku** (wireless ADB). | We can call privileged shell commands (launch on display N, windowing mode, task resize) but cannot patch the system. |
| Prior art: Taskbar (farmerbb, Apache-2.0), FreeformShell, SmartDock, Mi-FreeForm, SideScreen (Shizuku virtual displays). | Study and reuse ideas; check licenses before copying code. |

## 3. Architecture

```
┌─────────────────────────── PadDesk app ───────────────────────────┐
│  Shell UI (Compose)        taskbar · start menu · tray · switcher │
│  Window decorations        title bars, resize handles, snap zones │
│  Mode manager              on-device ⇄ external display          │
│  Window layer              launch / move / resize / focus / close │
│  Display layer             DisplayManager tracking, DPI profiles  │
│  Privileged layer          Shizuku UserService (shell as ADB)     │
└────────────────────────────────────────────────────────────────────┘
        │ ActivityOptions.launchDisplayId, `am start --display --windowingMode 5`,
        │ `cmd activity task resize`, dumpsys parsing
        ▼
   HyperOS / Android 15 ActivityTaskManager (freeform windowing)
```

Key design choices

- **Shell is a HOME + SECONDARY_HOME activity.** One codebase renders on display 0 (on-device mode) or on the external display.
- **Real app windows are system freeform tasks**, not emulated. This keeps app compatibility and performance. Chrome (title bars, buttons) is drawn by us as overlays positioned from task bounds.
- **Privileged calls behind one interface** (`Privileged.exec`). Swap Shizuku for root later without touching the rest.
- **Command templates are data, not code.** HyperOS may differ from AOSP; templates are verified in Phase 0 and kept in one file.

## 4. Roadmap

**Phase 0: feasibility spike (days).** Run `tools/spike.sh` over adb with a monitor attached. Answer: does a second `Display` exist? Does `am start --display N --windowingMode 5` work? Does `task resize` work? Can an overlay window be added on display N? Decide go/no-go and pick final command templates.

**Phase 1: minimal both-modes shell (this scaffold).** Shizuku connection, display tracker, shell activity with taskbar and start menu, launch app on the shell's own display in freeform, launch buttons for both modes.

**Phase 2: window management.** Task list from dumpsys, title bars with close/minimize/maximize, drag and resize handles, edge snapping (halves, quarters), Alt+Tab switcher, remembered window geometry per app.

**Phase 3: desktop polish.** Notification tray and quick settings, desktop icons and wallpaper, keyboard shortcuts, right-click menus, per-display DPI and scaling, hot corners, multiple desks.

**Phase 4: DeX-class extras.** Tablet as touchpad while monitor is active, drag and drop between windows, shared clipboard history, audio routing, dock/keyboard-attach auto-launch, window layout presets, screen-off while docked.

## 5. Risks

1. Mirror-only external output (kills the external mode; on-device mode still works).
2. HyperOS restricts freeform or secondary-display launches for third-party callers.
3. Overlays (title bars) may not be allowed on the secondary display without system privileges.
4. Non-resizable apps and apps that crash on resize.
5. Shizuku must be restarted after each reboot (wireless ADB). Acceptable, but mention in onboarding.
6. Battery and thermals with long external-display sessions.
7. Distribution is sideload only.

## 6. Build and test

- Build runs on GitHub Actions (Gradle 8.7, same as PixelHome); no local Android Studio needed.
- Test device: Pad 7 only. Test matrix: HDMI adapter, DP cable, keyboard cover, Bluetooth mouse.
- Unverified in this scaffold: nothing here has been compiled or run on a device.

## 7. Open decisions

- Package and app name (PadDesk is a placeholder).
- Whether to reuse any Taskbar code (Apache-2.0 permits it with attribution).
- Whether to add a root backend after Phase 2.
