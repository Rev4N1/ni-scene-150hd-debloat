#!/usr/bin/env bash
# Usage: ./restore.sh <ip>   — re-enables everything in debloat-list.txt
ADB="${ADB:-adb} -s ${1:?ip}:5555"
grep -vE '^\s*(#|$)' debloat-list.txt | while read -r p; do
  printf '%-50s %s\n' "$p" "$($ADB shell pm enable --user 0 "$p" </dev/null 2>&1 | tr -d '\r' | tail -1)"
done
