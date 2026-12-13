#!/usr/bin/env bash
# Usage: ./speed.sh <ip>   — no animations, precompile the apps you use (undo notes in README)
ADB="${ADB:-adb} -s ${1:?ip}:5555"
for k in window_animation_scale transition_animation_scale animator_duration_scale; do $ADB shell settings put global $k 0 </dev/null; done
for p in io.android.hxlauncher.tv com.google.android.youtube.tv com.stremio.one org.videolan.vlc com.dazn com.android.tv.settings com.android.systemui; do
  printf '%-35s %s\n' "$p" "$($ADB shell cmd package compile -m speed -f "$p" </dev/null 2>&1 | tr -d '\r' | tail -1)"
done
