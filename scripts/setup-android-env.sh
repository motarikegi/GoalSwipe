#!/usr/bin/env bash
set -euo pipefail

if [[ -n "${ANDROID_SDK_ROOT:-}" ]]; then
  SDK_DIR="$ANDROID_SDK_ROOT"
elif [[ -n "${ANDROID_HOME:-}" ]]; then
  SDK_DIR="$ANDROID_HOME"
else
  for candidate in "$HOME/Android/Sdk" "/opt/android-sdk" "/usr/lib/android-sdk"; do
    if [[ -d "$candidate" ]]; then
      SDK_DIR="$candidate"
      break
    fi
  done
fi

if [[ -z "${SDK_DIR:-}" ]]; then
  echo "Android SDK not found. Set ANDROID_SDK_ROOT or ANDROID_HOME." >&2
  exit 1
fi

if [[ ! -d "$SDK_DIR/platform-tools" ]]; then
  echo "platform-tools not found under: $SDK_DIR" >&2
  exit 1
fi

SDKMANAGER=""
for path in "$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" "$SDK_DIR/cmdline-tools/bin/sdkmanager"; do
  if [[ -x "$path" ]]; then
    SDKMANAGER="$path"
    break
  fi
done

if [[ -z "$SDKMANAGER" ]]; then
  echo "sdkmanager not found under: $SDK_DIR/cmdline-tools" >&2
  exit 1
fi

mkdir -p "$HOME/.config/goalswipe"
cat > "$HOME/.config/goalswipe/android-env.sh" <<ENV
export ANDROID_SDK_ROOT="$SDK_DIR"
export ANDROID_HOME="$SDK_DIR"
export PATH="\$ANDROID_SDK_ROOT/platform-tools:\$ANDROID_SDK_ROOT/cmdline-tools/latest/bin:\$PATH"
ENV

if ! grep -q "goalswipe/android-env.sh" "$HOME/.bashrc" 2>/dev/null; then
  echo "source \"$HOME/.config/goalswipe/android-env.sh\"" >> "$HOME/.bashrc"
fi

echo "Configured Android SDK env at: $SDK_DIR"
echo "Run: source $HOME/.config/goalswipe/android-env.sh"
