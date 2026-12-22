#!/system/bin/sh
# System-owned bootstrap. No accounts or personal state are shipped in the ROM.
set -eu
uid=$(dumpsys package ro.leo.visual | sed -n 's/^[[:space:]]*userId=\([0-9]*\)[[:space:]]*$/\1/p' | head -n 1)
case "$uid" in ''|*[!0-9]*) exit 1;; esac
[ "$uid" -ge 10000 ] && [ "$uid" -le 19999 ] || exit 1
# PackageManager assigns a new UID after a wipe. Never bake the developer UID
# into system. Refresh authorization before permitting terminal/FM connections.
umask 077
printf '%s\n' "$uid" > /data/system/leo-terminal-root.uid.new
chown 0:0 /data/system/leo-terminal-root.uid.new
chmod 600 /data/system/leo-terminal-root.uid.new
mv /data/system/leo-terminal-root.uid.new /data/system/leo-terminal-root.uid
restorecon /data/system/leo-terminal-root.uid
setprop ctl.start leo_terminal_root
mkdir -p /data/system/leo-firstboot
# Set the ROM's cache default once. Keep other ActivityManager settings and
# allow later changes to the cache limit to survive reboots.
if [ ! -f /data/system/leo-firstboot/process-cache-v1 ] &&
        constants=$(cmd settings get global activity_manager_constants); then
    case "$constants" in
        null|'') constants= ;;
        *) constants=$(printf '%s\n' ",$constants," |
            sed 's/,[[:space:]]*max_cached_processes[[:space:]]*=[^,]*//g; s/^,*//; s/,*$//') ;;
    esac
    constants=${constants:+$constants,}max_cached_processes=8
    if cmd settings put global activity_manager_constants "$constants" &&
            [ "$(cmd settings get global activity_manager_constants)" = "$constants" ]; then
        touch /data/system/leo-firstboot/process-cache-v1
    fi
fi
# Enable the optional ROM overlays once. Earlier ROMs omit these packages.
if [ ! -f /data/system/leo-firstboot/android-dark-v1 ] &&
        cmd overlay list --user 0 | grep -q 'ro.leo.systemdark.framework'; then
    dark_ready=1
    for overlay in framework installer settings systemui; do
        cmd overlay enable --user 0 "ro.leo.systemdark.$overlay" || dark_ready=0
    done
    if [ "$dark_ready" = 1 ] && cmd uimode night yes; then
        touch /data/system/leo-firstboot/android-dark-v1
    fi
fi
# The native chooser overlay is independent of the selected Android theme.
if [ ! -f /data/system/leo-firstboot/chooser-focus-v1 ] &&
        cmd overlay list --user 0 android | grep -q 'ro.leo.keypad.chooser'; then
    cmd overlay enable --user 0 ro.leo.keypad.chooser &&
        touch /data/system/leo-firstboot/chooser-focus-v1
fi
# Version this migration separately: ui-v1 predates the global menu/pointer
# access and a wipe re-enables every factory launcher. Preserve other services.
if [ ! -f /data/system/leo-firstboot/access-v2 ]; then
    cmd package set-home-activity --user 0 ro.leo.visual/.MainActivity
    cmd appops set ro.leo.visual WRITE_SETTINGS allow
    cmd notification allow_dnd ro.leo.visual
    cmd notification allow_listener ro.leo.visual/.LeoNotificationService
    services=$(cmd settings get secure enabled_accessibility_services)
    case "$services" in null) services=;; esac
    component=ro.leo.visual/ro.leo.visual.LeoPointerService
    case ":$services:" in
        *":$component:"*|*":ro.leo.visual/.LeoPointerService:"*) ;;
        *) services=${services:+$services:}$component;;
    esac
    cmd settings put secure enabled_accessibility_services "$services"
    cmd settings put secure accessibility_enabled 1
    for legacy in com.android.launcher3 ro.leo.shell; do
        if cmd package list packages "$legacy" | grep -qx "package:$legacy"; then
            /system/bin/sh /system/bin/pm disable-user --user 0 "$legacy"
        fi
    done
    [ "$(cmd settings get secure accessibility_enabled)" = 1 ]
    touch /data/system/leo-firstboot/access-v2
fi
[ ! -f /data/system/leo-firstboot/ui-v1 ] || exit 0
cmd settings put global device_provisioned 1
cmd settings put secure user_setup_complete 1
cmd settings put secure show_ime_with_hard_keyboard 0
if [ "$(cmd settings get system time_12_24)" = null ]; then
    cmd settings put system time_12_24 24
fi
cmd settings put system screen_off_timeout 60000
cmd settings put system end_button_behavior 1
for key in window_animation_scale transition_animation_scale animator_duration_scale; do
    cmd settings put global "$key" 0
done
cmd lock_settings set-disabled true
cmd package set-home-activity --user 0 ro.leo.visual/.MainActivity
cmd settings put secure dialer_default_application ro.leo.visual
/system/bin/sh /system/bin/ime enable ro.leo.keypad/.KeypadIme
/system/bin/sh /system/bin/ime set ro.leo.keypad/.KeypadIme
cmd settings put secure enabled_notification_listeners ro.leo.visual/ro.leo.visual.LeoNotificationService
cmd settings put secure enabled_notification_policy_access_packages ro.leo.visual
for permission in READ_PHONE_STATE READ_CONTACTS WRITE_CONTACTS READ_CALL_LOG WRITE_CALL_LOG CALL_PHONE READ_SMS RECEIVE_SMS SEND_SMS READ_CALENDAR WRITE_CALENDAR READ_EXTERNAL_STORAGE WRITE_EXTERNAL_STORAGE RECORD_AUDIO ACCESS_COARSE_LOCATION ACCESS_FINE_LOCATION CAMERA; do
    cmd package grant --user 0 ro.leo.visual android.permission.$permission || true
done
# Verify essential results before marking initialization complete. Later boots
# refresh only root authorization; user choices must survive.
[ "$(cmd settings get secure default_input_method)" = ro.leo.keypad/.KeypadIme ]
[ "$(cmd settings get secure dialer_default_application)" = ro.leo.visual ]
touch /data/system/leo-firstboot/ui-v1
cmd activity start-activity -n ro.leo.visual/.MainActivity
