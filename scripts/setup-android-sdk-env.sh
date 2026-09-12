#!/usr/bin/env bash
set -euo pipefail

SCRIPT_NAME="setup-android-sdk-env"
DEFAULT_SDK_DIR="$HOME/Android/Sdk"
LOCAL_PROPERTIES_PATH="${1:-local.properties}"

resolve_sdk_dir() {
  if [[ -n "${ANDROID_SDK_ROOT:-}" ]]; then
    printf '%s' "$ANDROID_SDK_ROOT"
    return
  fi
  if [[ -n "${ANDROID_HOME:-}" ]]; then
    printf '%s' "$ANDROID_HOME"
    return
  fi
  if [[ -f "$LOCAL_PROPERTIES_PATH" ]]; then
    local sdk_dir
    sdk_dir=$(awk -F= '/^sdk\.dir=/{print $2}' "$LOCAL_PROPERTIES_PATH" | tail -n 1 | sed 's#\\:#:#g' | tr -d '\r')
    if [[ -n "$sdk_dir" ]]; then
      printf '%s' "$sdk_dir"
      return
    fi
  fi
  printf '%s' "$DEFAULT_SDK_DIR"
}

persist_env_vars() {
  local sdk_dir="$1"
  local rc_file="$HOME/.bashrc"

  if ! grep -q 'ANDROID_SDK_ROOT' "$rc_file" 2>/dev/null; then
    {
      echo ''
      echo '# Added by setup-android-sdk-env.sh'
      echo "export ANDROID_SDK_ROOT=\"$sdk_dir\""
      echo 'export ANDROID_HOME="$ANDROID_SDK_ROOT"'
      echo 'export PATH="$ANDROID_SDK_ROOT/platform-tools:$ANDROID_SDK_ROOT/cmdline-tools/latest/bin:$PATH"'
    } >> "$rc_file"
    echo "[$SCRIPT_NAME] Persisted Android SDK env vars to $rc_file"
  else
    echo "[$SCRIPT_NAME] Android SDK env vars are already persisted in $rc_file"
  fi
}

main() {
  local sdk_dir
  sdk_dir=$(resolve_sdk_dir)

  export ANDROID_SDK_ROOT="$sdk_dir"
  export ANDROID_HOME="$sdk_dir"
  export PATH="$ANDROID_SDK_ROOT/platform-tools:$ANDROID_SDK_ROOT/cmdline-tools/latest/bin:$PATH"

  persist_env_vars "$sdk_dir"

  echo "[$SCRIPT_NAME] ANDROID_SDK_ROOT=$ANDROID_SDK_ROOT"
  if command -v sdkmanager >/dev/null 2>&1; then
    echo "[$SCRIPT_NAME] sdkmanager=$(command -v sdkmanager)"
  else
    echo "[$SCRIPT_NAME] sdkmanager not found. Install Android command line tools."
  fi

  if [[ -d "$ANDROID_SDK_ROOT/platform-tools" ]]; then
    echo "[$SCRIPT_NAME] platform-tools detected."
  else
    echo "[$SCRIPT_NAME] platform-tools not found at $ANDROID_SDK_ROOT/platform-tools"
  fi
}

main "$@"
