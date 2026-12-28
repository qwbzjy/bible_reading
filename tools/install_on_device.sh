#!/bin/zsh
# 等待真机连接后自动安装并启动「每日读经」。
# 用法：./tools/install_on_device.sh [版本]
set -e

DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$DIR"

VARIANT="${1:-debug}"
APK="app/build/outputs/apk/$VARIANT/app-$VARIANT.apk"
export JAVA_HOME="${JAVA_HOME_JDK:-/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home}"

if ! adb get-state >/dev/null 2>&1; then
  if [[ -n "$ANDROID_SERIAL" ]]; then
    echo "未检测到设备 $ANDROID_SERIAL，请连接手机并开启 USB 调试。"
    exit 1
  fi
  echo "等待设备连接（请连接手机并允许 USB 调试）…  Ctrl-C 退出"
  adb wait-for-device
fi

if [[ ! -f "$APK" ]]; then
  echo "未找到 $APK，开始构建…"
  ./gradlew ":app:assemble${VARIANT:u}" --console=plain
fi

echo "安装 $APK"
adb install -r "$APK"
echo "启动应用"
adb shell am start -n com.wenbo.biblereading/.MainActivity
