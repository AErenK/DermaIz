#!/usr/bin/env bash
set -e

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
OUT_DIR="$ROOT_DIR/web/assets/screenshots"
mkdir -p "$OUT_DIR"

echo "Ekran görüntüsü klasörü: $OUT_DIR"

# iOS Simulator açıksa ekran görüntüsü al
if command -v xcrun >/dev/null 2>&1 && xcrun simctl list devices booted 2>/dev/null | grep -q "Booted"; then
  xcrun simctl io booted screenshot "$OUT_DIR/ios_current.png"
  echo "iOS ekran görüntüsü kaydedildi: $OUT_DIR/ios_current.png"
else
  echo "Bilgi: Açık iOS simülatörü bulunamadı (xcrun simctl)."
fi

# Android Emulator açıksa ekran görüntüsü al
if command -v adb >/dev/null 2>&1 && adb devices 2>/dev/null | grep -q "device$"; then
  adb exec-out screencap -p > "$OUT_DIR/android_current.png"
  echo "Android ekran görüntüsü kaydedildi: $OUT_DIR/android_current.png"
else
  echo "Bilgi: Açık Android emülatörü bulunamadı (adb)."
fi
