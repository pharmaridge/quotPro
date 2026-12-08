#!/usr/bin/env bash
# AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
set -euo pipefail

# ==============================================================================
# Quote Ridge Automated Team Setup & Multi-Variant Build Script
# ==============================================================================
# Usage:
#   ./scripts/setup_team.sh [all|debug|staging|release|test]
# Environment variables (optional, prompted or read from .env if present):
#   SUPABASE_URL, SUPABASE_ANON_KEY, STORE_PASSWORD, KEY_PASSWORD, KEYSTORE_PATH
# ==============================================================================

VARIANT="${1:-all}"
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

echo "==> [1/5] Checking toolchain..."
command -v java >/dev/null 2>&1 || { echo "ERROR: Java JDK 17+ is required."; exit 1; }
if command -v gradle >/dev/null 2>&1; then
  GRADLE_CMD="gradle"
elif [ -x "./gradlew" ]; then
  GRADLE_CMD="./gradlew"
else
  echo "ERROR: Neither 'gradle' nor './gradlew' found on PATH."
  exit 1
fi

echo "==> [2/5] Preparing .env configuration..."
if [ ! -f ".env" ]; then
  cp .env.example .env
  echo "Created .env from .env.example."
fi

if [ -n "${SUPABASE_URL:-}" ]; then
  grep -q "^SUPABASE_URL=" .env && sed -i.bak "s|^SUPABASE_URL=.*|SUPABASE_URL=${SUPABASE_URL}|" .env || echo "SUPABASE_URL=${SUPABASE_URL}" >> .env
fi
if [ -n "${SUPABASE_ANON_KEY:-}" ]; then
  grep -q "^SUPABASE_ANON_KEY=" .env && sed -i.bak "s|^SUPABASE_ANON_KEY=.*|SUPABASE_ANON_KEY=${SUPABASE_ANON_KEY}|" .env || echo "SUPABASE_ANON_KEY=${SUPABASE_ANON_KEY}" >> .env
fi
rm -f .env.bak

echo "==> [3/5] Verifying debug & release keystores..."
if [ ! -f "debug.keystore" ]; then
  keytool -genkey -v -keystore debug.keystore -storepass android -alias androiddebugkey \
    -keypass android -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US"
fi

if [ "$VARIANT" = "release" ] || [ "$VARIANT" = "all" ]; then
  KS_PATH="${KEYSTORE_PATH:-${ROOT_DIR}/my-upload-key.jks}"
  if [ ! -f "$KS_PATH" ]; then
    echo "Generating local upload keystore at $KS_PATH..."
    export STORE_PASSWORD="${STORE_PASSWORD:-QuoteRidgeUpload2026!}"
    export KEY_PASSWORD="${KEY_PASSWORD:-$STORE_PASSWORD}"
    keytool -genkey -v -keystore "$KS_PATH" -alias upload -keyalg RSA -keysize 2048 -validity 10000 \
      -storepass "$STORE_PASSWORD" -keypass "$KEY_PASSWORD" \
      -dname "CN=Quote Ridge Release,O=Quote Ridge,C=NG"
  fi
fi

echo "==> [4/5] Running unit tests..."
$GRADLE_CMD :app:testDebugUnitTest --tests "com.example.MaterialQuantityEstimatorTest" --tests "com.example.QuotationCalculatorTest" --tests "com.example.AdminDashboardLogicTest" --tests "com.example.SupabaseRpcSerializationTest" --tests "com.example.ExampleUnitTest"

echo "==> [5/5] Building Android APK/AAB variants ($VARIANT)..."
case "$VARIANT" in
  debug)
    $GRADLE_CMD :app:assembleDebug
    ;;
  staging)
    $GRADLE_CMD :app:assembleStaging
    ;;
  release)
    $GRADLE_CMD :app:assembleRelease :app:bundleRelease
    ;;
  test)
    echo "Tests completed."
    ;;
  all)
    $GRADLE_CMD :app:assembleDebug :app:assembleStaging :app:assembleRelease :app:bundleRelease
    ;;
  *)
    echo "Unknown variant: $VARIANT (use debug|staging|release|test|all)"
    exit 1
    ;;
esac

echo "==> Build complete! Outputs located in app/build/outputs/"
