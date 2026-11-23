# PadDesk

Full desktop mode for the Xiaomi Pad 7 (external display + on-device). See `docs/PROJECT_PLAN.md`.

## Status
Phase 0/1 scaffold. Not compiled and not run on a device yet.

## Next steps
1. Plug a monitor into the Pad 7, run `bash tools/spike.sh > spike-output.txt` from a PC with adb.
2. Push this folder to a new GitHub repo; the Actions workflow builds `app-debug.apk`.
3. Install Shizuku on the Pad, start it via wireless debugging, install the APK, open PadDesk.

Build uses Gradle 8.7 via GitHub Actions (no wrapper committed).
