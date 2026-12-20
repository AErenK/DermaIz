#!/usr/bin/env bash
set -e

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT_DIR"

echo "=== 1) Test hesaplari hazirlaniyor ==="
python3 maestro/scripts/setup_test_accounts.py

echo "=== 2) Android Giriş & Kayıt Testleri ==="
maestro --platform android test maestro/android/login_flow.yaml
maestro --platform android test maestro/android/register_flow.yaml

echo "=== 3) iOS Giriş & Kayıt Testleri ==="
maestro --platform ios test maestro/ios/login_flow.yaml
maestro --platform ios test maestro/ios/register_flow.yaml

echo "=== 4) Android Hasta Uygulama İçi E2E ==="
maestro --platform android test \
  -e DERMAIZ_EMAIL="maestro.hasta@dermaiz.test" \
  -e DERMAIZ_PASSWORD="DermaIz2026!" \
  maestro/android/patient_app_flow.yaml

echo "=== 5) iOS Hasta Uygulama İçi E2E ==="
maestro --platform ios test \
  -e DERMAIZ_EMAIL="maestro.hasta@dermaiz.test" \
  -e DERMAIZ_PASSWORD="DermaIz2026!" \
  maestro/ios/patient_app_flow.yaml

echo "=== 6) Android Hekim Paneli E2E ==="
maestro --platform android test \
  -e DERMAIZ_DOCTOR_EMAIL="maestro.hekim@dermaiz.test" \
  -e DERMAIZ_DOCTOR_PASSWORD="DermaIz2026!" \
  maestro/android/doctor_app_flow.yaml

echo "=== 7) iOS Hekim Paneli E2E ==="
maestro --platform ios test \
  -e DERMAIZ_DOCTOR_EMAIL="maestro.hekim@dermaiz.test" \
  -e DERMAIZ_DOCTOR_PASSWORD="DermaIz2026!" \
  maestro/ios/doctor_app_flow.yaml

echo "=== TUM TESTLER TAMAMLANDI ==="
