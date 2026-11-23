#!/usr/bin/env bash
# Phase 0 feasibility spike. Run from a PC with adb (USB or wireless debugging to the Pad 7).
# Connect the external monitor FIRST, then run:  bash tools/spike.sh > spike-output.txt
# Send spike-output.txt back to decide go/no-go and finalize command templates.
set -u
sh() { echo; echo "===== $*"; adb shell "$@" 2>&1; }

sh getprop ro.build.version.release
sh getprop ro.build.version.sdk
sh getprop ro.mi.os.version.name
sh getprop ro.product.model

# 1. Does a second display exist? (mirror-only => usually just one display)
sh dumpsys display | grep -E "Display [0-9]+|mDisplayId|DisplayDeviceInfo|FLAG_|type=|mOverrideDisplayInfo" | head -80
sh cmd display get-displays 2>&1 | head -40

# 2. Freeform support flags
sh pm list features | grep -E "freeform|multi_window|picture_in_picture|activities_on_secondary"
sh settings get global enable_freeform_support
sh settings get global force_resizable_activities
sh settings get global force_desktop_mode_on_external_displays

# 3. Enable freeform for the test (reversible)
sh settings put global enable_freeform_support 1
sh settings put global force_resizable_activities 1
sh settings put global force_desktop_mode_on_external_displays 1

# 4. Which am/task subcommands exist on this build?
sh am help | grep -iE "display|windowingMode|task|stack"
sh cmd activity help | grep -iE "task|stack|resize|display"

# 5. Try launching Settings in freeform on display 0, then on display 2 (edit the id if different)
sh am start -n com.android.settings/.Settings --windowingMode 5
sh dumpsys activity activities | grep -E "Task\{|mode=|bounds=" | head -40
echo; echo "If a second display id was listed above, edit the next line and re-run it manually:"
echo "adb shell am start -n com.android.settings/.Settings --display <ID> --windowingMode 5"
