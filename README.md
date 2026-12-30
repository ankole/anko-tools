# K-Tools — Android

Инструменты [koleboshin.ru](https://koleboshin.ru/) для Android: офлайн- и сетевые.
Только инструменты: без блога, формы обратной связи, мониторинга и рекламы.
Нативный интерфейс на **Kotlin + Jetpack Compose** (не WebView).

**В v0.4:** приложение переименовано в **K-Tools**; добавлены **WHOIS домена** (регистратор, даты, статус, NS) и **Почта домена** (MX, SPF, DMARC, DKIM по селектору). Пакет `ru.koleboshin.tools` не менялся.

**В v0.3:** исправлено наложение шапки на системную строку состояния / вырез экрана на Android 15 — контент учитывает `WindowInsets.safeDrawing`, включая клавиатуру и навигационную полосу.

<p>
  <img src="docs/screenshots/home.png" width="240" alt="Главная — сетка инструментов">
  <img src="docs/screenshots/dns.png" width="240" alt="DNS-запросы">
  <img src="docs/screenshots/redirect.png" width="240" alt="Проверка редиректов">
  <img src="docs/screenshots/ssl.png" width="240" alt="SSL-сертификат">
  <img src="docs/screenshots/whois.png" width="240" alt="WHOIS домена">
  <img src="docs/screenshots/mail.png" width="240" alt="Почта домена">
</p>

## Возможности v0.4

| Инструмент | Что умеет | Нужна сеть |
|---|---|---|
| **JSON-валидатор** | проверка с позицией ошибки (строка/столбец), форматирование (2/4 пробела, табуляция), сжатие, статистика (ключи, глубина, символы), копирование, очистка | нет |
| **Punycode** | домен в ASCII (`пример.рф` → `xn--e1afmkfd.xn--p1ai`) и обратно, копирование | нет |
| **Ссылки на соцсети** | ник или телефон → готовые ссылки (Telegram, WhatsApp, Viber, Skype, ВК, OK, YouTube, TikTok, X, Instagram, Facebook, Threads, Bluesky, Pinterest, Twitch, GitHub, LinkedIn, Дзен) + памятки, где ссылки по нику нет (Signal, Discord, MAX, Rutube) | нет |
| **SPF-генератор** | IP-адреса + Яндекс 360 / VK WorkSpace + финальный механизм → готовая TXT-запись, проверка IP | нет |
| **DNS-запросы** | A, AAAA, CNAME, MX, TXT, NS, SOA, CAA, SRV; «Все основные»; TTL; системный DNS, свой сервер или резервный (1.1.1.1 / 8.8.8.8) | да |
| **Проверка редиректов** | цепочка 301/302/303/307/308, коды и Location, защита от циклов (до 10 переходов), итоговый адрес | да |
| **Open Graph** | `og:*`, `twitter:*`, `description`, `canonical`, `<title>`; размер и тип `og:image`; замечания по длине и отсутствующим тегам | да |
| **SSL-сертификат** | TLS-соединение, версия TLS и шифр, кому/кем выдан, срок действия, осталось дней, SAN, цепочка, предупреждения об истечении | да |
| **WHOIS домена** | whois.iana.org → WHOIS-сервер зоны (+ referral регистратора): регистратор, даты, статус, NS, DNSSEC, владелец; поля и ответ целиком, копирование | да (порт 43) |
| **Почта домена** | MX с приоритетами и догадка о провайдере, SPF, DMARC (политика p=), DKIM по селектору или по частым селекторам (mail, default, dkim, google, selector1…) | да |

### Сеть и приватность

- Офлайн-инструменты работают в авиарежиме и считают всё на устройстве.
- Сетевым нужен интернет. Запросы идут **напрямую с телефона** к DNS-серверу или проверяемому сайту;
  промежуточного сервера (и koleboshin.ru API) нет, аналитики и рекламы нет.
- Разрешения: `INTERNET` и `ACCESS_NETWORK_STATE` (последнее — только чтобы узнать адреса
  системных DNS-серверов). В v0.1 разрешения INTERNET не было вовсе.
- `usesCleartextTraffic=true` — чтобы проверка редиректов могла начинать с `http://`.
- DNS по умолчанию: системные серверы из текущего подключения, при их отсутствии/таймауте —
  1.1.1.1, 8.8.8.8. Можно указать свой DNS-сервер.
- SSL проверяет сертификат на порту 443; доверие цепочке и совпадение имени проверяет
  системное хранилище Android.

Дизайн — в стиле сайта: тёмный фон, амбер `#f08724`, Oswald / Jura / JetBrains Mono (шрифты
вшиты в APK, SIL OFL), карточки со срезанными углами, свои чекбоксы и выпадающие списки.
У каждой карточки бейдж «ОФЛАЙН» или «СЕТЬ».

## Стек

- Kotlin 2.0.21, Jetpack Compose (BOM 2024.12.01), Material 3, Activity Compose 1.9.3
- OkHttp 4.12.0 (HTTP), jsoup 1.18.3 (разбор HTML), dnsjava 3.6.5 (DNS)
- minSdk 26 (Android 8.0), targetSdk/compileSdk 35
- versionCode 4, versionName "0.4"
- Пакет: `ru.koleboshin.tools` (не менялся при переименовании)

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
  MainActivity.kt          — навигация: главная ↔ экраны инструментов, BackHandler, edge-to-edge и WindowInsets.safeDrawing
  core/                    — чистая логика офлайн-инструментов (тестируется на JVM)
    JsonTool.kt, IdnTool.kt, SocialLinks.kt, SpfGenerator.kt
  net/                     — сетевые инструменты
    NetCommon.kt           — OkHttp-клиент, User-Agent, нормализация URL
    DnsTool.kt             — DNS-запросы через dnsjava (системный/свой резолвер)
    RedirectTool.kt        — цепочка редиректов вручную (OkHttp без автоперехода)
    OgTool.kt              — Open Graph: jsoup + загрузка og:image, размеры через BitmapFactory
    SslTool.kt             — TLS handshake, X509-сертификат, SAN, срок, цепочка
    WhoisTool.kt           — WHOIS через порт 43: IANA → зона → referral регистратора, разбор полей
    MailTool.kt            — MX, SPF, DMARC, DKIM по DNS (TXT), провайдер почты по MX
  ui/
    Theme.kt               — цвета и шрифты EVA-темы
    Components.kt          — EuButton, EuTextField, EuSelect, EuCheckbox, EuPanel, EuTopBar, ToolScaffold
    HomeScreen.kt          — сетка инструментов, список APP_TOOLS
    tools/                 — JsonToolScreen, PunycodeScreen, LinksScreen, SpfScreen,
                             DnsScreen, RedirectScreen, OgScreen, SslScreen, WhoisScreen, MailScreen
app/src/test/…             — JUnit-тесты логики (24 теста)
app/src/main/res/font/     — Oswald, Jura, JetBrains Mono (TTF, SIL OFL)
```

### Как добавить инструмент

1. Логику — в `core/` или `net/`, тесты — в `app/src/test`.
2. Экран — в `ui/tools/`, используя `ToolScaffold` и компоненты из `Components.kt`.
3. Добавить `ToolInfo` в `APP_TOOLS` (флаг `online`) и ветку в `when (screen)` в `MainActivity.kt`.
4. Увеличить `versionCode` / `versionName` в `app/build.gradle.kts`.
5. Собрать APK и прогнать тесты.

## Дорожная карта

- ~~**0.4**~~: WHOIS, почта домена (MX/SPF/DMARC/DKIM) — сделано.
- **0.5**: изображения (размер/обрезка/сжатие, офлайн), валидаторы по вставленному коду.
- **0.6**: настройки DNS-резолвера по умолчанию, история проверок.

«Секреты по ссылке» не переносятся: без сервера одноразовые ссылки невозможны.

## Установка

Скопировать APK на телефон (USB, облако, мессенджер) и открыть; разрешить установку из
неизвестных источников. Либо `adb install -r K-Tools-0.4.apk`.

## Лицензия

[MIT](LICENSE). Шрифты — под SIL Open Font License (см. их лицензии в исходных пакетах).
