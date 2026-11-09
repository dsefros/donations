# Orthodox Charity Donations POS

Android POS-приложение на Jetpack Compose для приёма пожертвований с фиксированными и произвольной суммами.

## Требования

- JDK 17
- Android SDK Platform 34
- Локальная платежная библиотека `SmartSkyPosLib_v1.9.17.aar`
## Подготовка

1. Положите AAR вручную в:
   - `app/libs/SmartSkyPosLib_v1.9.17.aar`

## Сборка

Выберите `orthodoxDebug` или `redCrossDebug` в Android Studio → Build Variants.
Из командной строки с установленным Gradle используйте:

```bash
gradle assembleOrthodoxDebug
gradle assembleRedCrossDebug
```

APK находятся в `app/build/outputs/apk/orthodox/debug/` и
`app/build/outputs/apk/redCross/debug/`. Для релизных APK используйте
`assembleOrthodoxRelease` или `assembleRedCrossRelease`. Вариант `orthodox`
по умолчанию показывает все включённые карточки на одном экране; прежнюю карусель
можно включить в настройках переключателем «Карусель на главном экране» и сохранить.
Выбор сохраняется после перезапуска. Суммы и видимость карточек действуют в обоих режимах.
`redCross` содержит армянский дизайн из Figma.
Переключателя дизайна внутри приложения нет. Оба варианта используют один
`applicationId`, поэтому установка одного варианта заменяет другой на терминале.
Второй дизайн показывает суммы в драмах (֏). Платёжный SDK получает только
числовую сумму; перед использованием проверьте, что терминал настроен на AMD.

## Troubleshooting

### 1) `android.jar not found`
Проверьте, что установлен `platforms;android-34` и корректно настроены `ANDROID_HOME`/`ANDROID_SDK_ROOT`.

### 2) `Missing SmartSkyPosLib_v1.9.17.aar`
Положите файл `SmartSkyPosLib_v1.9.17.aar` в `app/libs/`.

### 3) `zxing_scanner_layout not found`
Убедитесь, что зависимость `com.journeyapps:zxing-android-embedded` не удалена из `app/build.gradle`.

## Технологии

- Jetpack Compose UI
- Интеграция с POS-платежным SDK через локальный AAR
- Встроенное аудио сопровождение для фонового и result-сценариев
