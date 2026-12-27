#!/bin/bash
set -eu
pkg=org.openwithstyle.selector
adb shell pm path "$pkg" | grep base.apk
query() { adb shell cmd package query-activities --brief -a android.intent.action.VIEW -p "$pkg" "$@"; }
query -d 'http://10.0.0.8:8181/test.mp4?key=synthetic' | grep VideoFileHandlerActivity
query -d 'http://10.0.0.8:8181/test.mp4?key=synthetic' -t video/mp4 | grep VideoStreamHandlerActivity
query -d content://example.invalid/download -t application/pdf | grep PdfFileHandlerActivity
query -d rtsp://example.invalid/live | grep StreamActivity
query -d content://example.invalid/download -t application/vnd.android.package-archive | grep ExtraFileActivity
query -d content://example.invalid/download -t application/x-7z-compressed | grep ExtraFileActivity
