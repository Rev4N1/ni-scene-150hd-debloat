#!/usr/bin/env bash
# Usage: ./debloat.sh <ip>   — disables everything in debloat-list.txt, logs results
ADB="${ADB:-adb} -s ${1:?ip}:5555"
grep -vE '^\s*(#|$)' debloat-list.txt | while read -r p; do
  printf '%-50s %s\n' "$p" "$($ADB shell pm disable-user --user 0 "$p" </dev/null 2>&1 | tr -d '\r' | tail -1)"
done
