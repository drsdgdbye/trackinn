---
name: mobile-device-debug
description: Диагностика TrackInn на Android-устройстве и эмуляторе через ADB, Logcat и опциональный android-bridge.
---
# Проверка на Android

1. `adb devices -l` — выбери согласованное тестовое устройство. При нескольких целях указывай `adb -s SERIAL` в каждой команде.
2. `./gradlew :app:assembleDebug`, затем `adb -s SERIAL install -r app/build/outputs/apk/debug/app-debug.apk`. При конфликте подписей остановись. Не удаляй приложение и не очищай хранилище пользователя.
3. `adb -s SERIAL shell am start -W -n pro.drsdgdbye.trackinn/.MainActivity`. Для холодного старта на тестовом эмуляторе сначала выполни `adb -s SERIAL shell am force-stop pro.drsdgdbye.trackinn`.
4. Воспроизведи один сценарий, сверь результат с ожидаемым. Используй `adb -s SERIAL logcat -b crash -d`, для снимка — `adb -s SERIAL exec-out screencap -p > screen.png` во временной папке. Проверь отсутствие личных данных перед передачей.
5. Локальный `app/libs/app-embedded-bridge-debug.aar` опционален. При его отсутствии используй ADB и Compose-тесты. Не включай мост в release.
