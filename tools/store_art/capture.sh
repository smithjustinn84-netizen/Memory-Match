#!/bin/sh
# Save a full-resolution screenshot of a booted iOS simulator for compose_art.py.
#
#   tools/store_art/capture.sh <udid> <dir> --prepare   # 9:41, full battery, full bars
#   tools/store_art/capture.sh <udid> <dir> <name>      # save <dir>/<name>.png
#   tools/store_art/capture.sh <udid> <dir> --clear     # restore the real status bar
set -eu

if [ $# -ne 3 ]; then
    echo "usage: $0 <simulator-udid> <dir> <name|--prepare|--clear>" >&2
    exit 2
fi
udid=$1 dir=$2 name=$3

case "$name" in
--prepare)
    xcrun simctl status_bar "$udid" override --time 9:41 --batteryState charged \
        --batteryLevel 100 --wifiBars 3 --cellularBars 4 --dataNetwork wifi
    ;;
--clear)
    xcrun simctl status_bar "$udid" clear
    ;;
*)
    mkdir -p "$dir"
    xcrun simctl io "$udid" screenshot "$dir/$name.png" >/dev/null 2>&1
    echo "saved $dir/$name.png"
    ;;
esac
