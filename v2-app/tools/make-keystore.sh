#!/usr/bin/env bash
# Creates a signing keystore for the test APKs and prints the four values to store as GitHub repository secrets
# (Settings > Secrets and variables > Actions). Keep the .jks file somewhere safe: with the same key every release installs over the previous one.
set -euo pipefail
OUT="${1:-$HOME/hitandfut-release.jks}"; ALIAS="${ALIAS:-hitandfut}"
if [ -e "$OUT" ]; then echo "$OUT already exists; refusing to overwrite"; exit 1; fi
PASS="$(LC_ALL=C tr -dc 'A-Za-z0-9' </dev/urandom | head -c 24)"
keytool -genkeypair -v -keystore "$OUT" -storetype PKCS12 -alias "$ALIAS" -keyalg RSA -keysize 2048 -validity 36500 -storepass "$PASS" -keypass "$PASS" -dname "CN=HitandFut Test, O=HitandFut, C=IN" >/dev/null 2>&1
echo "Keystore written to $OUT"
echo
echo "Add these four repository secrets:"
echo "  ANDROID_KEYSTORE_BASE64   = (the long text below)"
echo "  ANDROID_KEYSTORE_PASSWORD = $PASS"
echo "  ANDROID_KEY_ALIAS         = $ALIAS"
echo "  ANDROID_KEY_PASSWORD      = $PASS"
echo
echo "ANDROID_KEYSTORE_BASE64:"; base64 < "$OUT" | tr -d '\n'; echo
