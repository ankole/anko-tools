# koleboshin tools — Android

Офлайн-приложение с инструментами [koleboshin.ru](https://koleboshin.ru/) для Android.
Только инструменты: без блога, формы обратной связи, мониторинга и рекламы.
Нативный интерфейс на **Kotlin + Jetpack Compose** (не WebView).

<p>
  <img src="docs/screenshots/home.png" width="260" alt="Главная — сетка инструментов">
  <img src="docs/screenshots/json-select.png" width="260" alt="JSON-валидатор — выпадающий список">
  <img src="docs/screenshots/links.png" width="260" alt="Ссылки на соцсети">
</p>

## Возможности v0.1

| Инструмент | Что умеет | Сеть |
|---|---|---|
| **JSON-валидатор** | проверка с позицией ошибки (строка/столбец), форматирование (2/4 пробела, табуляция), сжатие, статистика (ключи, глубина, символы), копирование, очистка | нет |
| **Punycode** | домен в ASCII (`пример.рф` → `xn--e1afmkfd.xn--p1ai`) и обратно, копирование | нет |
| **Ссылки на соцсети** | ник или телефон → готовые ссылки (Telegram, WhatsApp, Viber, Skype, ВК, OK, YouTube, TikTok, X, Instagram, Facebook, Threads, Bluesky, Pinterest, Twitch, GitHub, LinkedIn, Дзен) + памятки, где ссылки по нику нет (Signal, Discord, MAX, Rutube) | нет |
| **SPF-генератор** | IP-адреса + Яндекс 360 / VK WorkSpace + финальный механизм → готовая TXT-запись, проверка IP | нет |

**В манифесте нет разрешения `android.permission.INTERNET`** — приложение не может делать
сетевых запросов и не обращается ни к koleboshin.ru, ни к чьему-либо ещё серверу.

Дизайн — в стиле сайта: тёмный фон, амбер `#f08724`, Oswald / Jura / JetBrains Mono (шрифты
вшиты в APK, SIL OFL), карточки со срезанными углами, свои чекбоксы и выпадающие списки.

## Стек

- Kotlin 2.0.21, Jetpack Compose (BOM 2024.12.01), Material 3, Activity Compose 1.9.3
- minSdk 26 (Android 8.0), targetSdk/compileSdk 35
- versionCode 1, versionName "0.1"
- Пакет: `ru.koleboshin.tools`
- Зависимостей с сетью/аналитикой нет

## Сборка

Нужны JDK 17+ (проверялось на JDK 21) и Android SDK с platform 35 и build-tools 35.0.0.

```bash
# Linux / macOS
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest

# Windows
gradlew.bat :app:assembleDebug
gradlew.bat :app:testDebugUnitTest
```

APK появится в `app/build/outputs/apk/debug/app-debug.apk`.

Быстрый скрипт для Windows (подписанный release, если настроен keystore): `build-apk.cmd`.

### Подпись release

Репозиторий **не содержит ключа подписи**. Без `keystore.properties` команда
`assembleRelease` соберёт неподписанный APK (`app-release-unsigned.apk`).

Для подписанных релизов создайте в корне `keystore.properties`:

```properties
storeFile=../keystore/my-release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

(путь `storeFile` — относительно каталога `app/`; `keystore/` и `keystore.properties`
перечислены в `.gitignore` и не должны попадать в git).

## Структура

```
app/src/main/java/ru/koleboshin/tools/
  MainActivity.kt          — навигация: главная ↔ экраны инструментов, BackHandler
  core/                    — чистая логика без Android (тестируется на JVM)
    JsonTool.kt            — JSON-парсер, форматирование, статистика
    IdnTool.kt             — Punycode через java.net.IDN
    SocialLinks.kt         — шаблоны ссылок и нормализация ника/телефона
    SpfGenerator.kt        — сборка SPF-записи
  ui/
    Theme.kt               — цвета и шрифты EVA-темы
    Components.kt          — EuButton, EuTextField, EuSelect, EuCheckbox, EuPanel, EuTopBar, ToolScaffold
    HomeScreen.kt          — сетка инструментов, список APP_TOOLS
    tools/                 — JsonToolScreen, PunycodeScreen, LinksScreen, SpfScreen
app/src/test/…             — JUnit-тесты core-логики (17 тестов)
app/src/main/res/font/     — Oswald, Jura, JetBrains Mono (TTF, SIL OFL)
```

### Как добавить инструмент

1. Логику — в `core/` (без Android API), тесты — в `app/src/test`.
2. Экран — в `ui/tools/`, используя `ToolScaffold` и компоненты из `Components.kt`.
3. Добавить `ToolInfo` в `APP_TOOLS` и ветку в `when (screen)` в `MainActivity.kt`.
4. Увеличить `versionCode` / `versionName` в `app/build.gradle.kts`.
5. Собрать APK и прогнать тесты.

## Дорожная карта

- **0.2** (офлайн): изображения (размер/обрезка/сжатие), валидаторы sitemap/robots/llms/YML/микроразметки по коду.
- **0.3** (+ разрешение INTERNET): DNS-запросы (`dig`), проверки редиректов, Open Graph — прямые запросы с телефона к проверяемым целям.
- **0.4**: SSL-сертификат, WHOIS, почта домена (MX/SPF/DMARC/DKIM), валидаторы по URL.

«Секреты по ссылке» не переносятся: без сервера одноразовые ссылки невозможны.

## Установка

Скопировать APK на телефон (USB, облако, мессенджер) и открыть; разрешить установку из
неизвестных источников. Либо `adb install -r koleboshin-tools-0.1.apk`.

## Лицензия

[MIT](LICENSE). Шрифты — под SIL Open Font License (см. их лицензии в исходных пакетах).
