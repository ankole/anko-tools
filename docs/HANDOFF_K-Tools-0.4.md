# Handoff: K-Tools 0.4 (30.12.2026)

> Работа была сделана в другом чате по ошибке. Здесь — всё, что сделано и проверено, чтобы продолжить в чате приложения.
> Репозиторий: `C:\srv\koleboshin\android`, ветка `main`, коммит **`800efeb`** («0.4: K-Tools — WHOIS и Почта домена (MX/SPF/DMARC/DKIM), скрипт RuStore API»), рабочее дерево чистое.

## Итог

- Версия **0.4** (versionCode **4**), приложение переименовано из `anko-tools` в **K-Tools**.
- Добавлены 2 сетевых инструмента: **WHOIS домена** и **Почта домена**. Всего 10 инструментов: 4 офлайн + 6 с сетью.
- Юнит-тесты и сборка release APK прошли. APK установлен и проверен на эмуляторе (AVD Pixel8, Android 15).
- APK: `app/build/outputs/apk/release/app-release.apk` (7 688 735 байт), копия `C:\Users\andre\Downloads\K-Tools-0.4.apk`.
- RuStore: публикация по API-ключу возможна, но сначала нужна активная версия в консоли; **Key ID отсутствует** — исследование и заготовка скрипта, ничего не публиковали.

## Что сделано

### Переименование в K-Tools

- `app/src/main/res/values/strings.xml` — `app_name` = `K-Tools` (название на лаунчере).
- `ui/Components.kt` — `EuTopBar`: `K` + `-Tools`.
- `settings.gradle.kts` — `rootProject.name = "K-Tools"`.
- `ui/HomeScreen.kt` — текст «О приложении», счётчики иконок, две новые плитки.
- `README.md`, `CHANGELOG.md` — обновлены под 0.4.
- **Не менялись:** `applicationId` / `namespace` = `ru.koleboshin.tools`, подпись (`keystore/`), ключ подписи.

### WHOIS домена

- `net/WhoisTool.kt` — WHOIS (RFC 3912, порт 43) напрямую с телефона: `whois.iana.org` по TLD → `whois:` → сервер зоны → referral регистратора (`refer:` / `Registrar WHOIS Server:`), до 3 переходов, таймаут 8 с. Нормализация домена через `DnsTool.normalizeDomain` (кириллица → punycode).
- Разбор полей в подписи: Домен, Регистратор, Сайт регистратора, WHOIS регистратора, Создан, Оплачен до, Обновлён, Статус, NS, DNSSEC, Организация, Владелец, Админ-контакт, Страна, Abuse-email. Плюс полный текст ответа и кнопка «Копировать ответ».
- `ui/tools/WhoisScreen.kt` — экран: поле «Домен», кнопка «Проверить WHOIS», результат/ошибка, предупреждение, что порт 43 иногда закрыт у мобильного оператора.
- `WhoisTool.referralServer()`, `registrarReferral()`, `parseFields()` — чистые функции, покрыты тестами.

### Почта домена

- `net/MailTool.kt` — проверки по DNS через `DnsTool.lookup()` (системные DNS, fallback 1.1.1.1 / 8.8.8.8):
  - **MX** — приоритет + хост, предположение о провайдере (Яндекс 360, VK WorkSpace/Mail, Mail.ru, Google Workspace, Timeweb, Beget, REG.RU);
  - **SPF** — TXT домена, начинающиеся с `v=spf1`; предупреждение, если записей несколько;
  - **DMARC** — TXT `_dmarc.<домен>`, `v=DMARC1`, расшифровка политики `p=none|quarantine|reject`;
  - **DKIM** — `<селектор>._domainkey.<домен>`; селектор из поля, если пусто — перебор частых: `mail, default, dkim, google, selector1, selector2, s1, s2, k1, mailru, yandex`.
- `ui/tools/MailScreen.kt` — поля «Домен» и «Селектор DKIM» (необязательно), кнопка «Проверить почту домена», панели MX/SPF/DMARC/DKIM со статусом ЕСТЬ/НЕТ, записями (можно выделить и скопировать) и примечанием.
- `MailTool.parseMx()`, `providerOf()`, `dmarcPolicy()`, `dkimDomainName()` — покрыты тестами.

### Подключение и прочее

- `MainActivity.kt` — маршруты `"whois" -> WhoisScreen`, `"mail" -> MailScreen`.
- `HomeScreen.kt` — `APP_TOOLS`: `ToolInfo("whois", "WHOIS домена", "WHO", "Регистратор, даты, статус, NS", "WHOIS", online = true)` и `ToolInfo("mail", "Почта домена", "MAIL", "MX, SPF, DMARC, DKIM", "MAIL", online = true)`; текст «Дальше: изображения, валидаторы, история проверок.»
- `app/build.gradle.kts` — `versionCode = 4`, `versionName = "0.4"`.
- `app/src/test/.../net/WhoisMailTest.kt` — новые тесты (referral, поля WHOIS, MX, провайдер, политика DMARC, имя DKIM).
- `docs/screenshots/home.png` обновлён, добавлены `whois.png`, `mail.png`; ссылки на них в README.
- `docs/RuStore-публикация.md`, `tools/rustore-api.mjs` — см. ниже.

## Проверка

- `gradlew.bat :app:testDebugUnitTest` — **BUILD SUCCESSFUL** (все тесты, включая новые).
- `build-apk.cmd` (assembleRelease + lintVitalRelease) — **BUILD SUCCESSFUL**; APK подписан release-ключом, установился на эмулятор.
- На эмуляторе:
  - шапка `K-Tools`, `v0.4`, строка `v0.4 · 4 офлайн · 6 с сетью`, плитки WHOIS и Почта домена на месте;
  - **WHOIS example.com**: сервер `whois.verisign-grs.com`, 935 мс; EXAMPLE.COM, регистратор RESERVED-Internet Assigned Numbers Authority, создан 1995-08-14, оплачен до 2027-08-13, обновлён 2026-08-14, NS и полный ответ отобразились;
  - **Почта домена yandex.ru**: 1043 мс; MX `10 mx.yandex.ru.` («Похоже на Яндекс 360»), SPF `v=spf1 redirect=_spf.yandex.ru`, DMARC `v=DMARC1; p=none; …`, DKIM по селектору `mail` (v=DKIM1; …).
- Замечание по эмулятору: при возврате с экрана Open Graph один раз поймали ANR «Input dispatching timed out» — по трейсу главный поток стоит в `HardwareRenderer.nSyncAndDrawFrame` (тормоза рендера эмулятора), после «Подождать» всё работает. К новым инструментам отношения не имеет.
- Скриншоты/логи: `docs/screenshots/*.png`, `C:\srv\koleboshin\logs\app-v04-*.png`.

## RuStore

- **По API-ключу публиковать можно** (RuStore Console API), но:
  - API требует **хотя бы одну активную версию приложения в RuStore Консоли**; черновик версии без активной версии создать нельзя. Первую версию/карточку заводят через веб-консоль, дальше — API.
  - В каталоге `https://www.rustore.ru/catalog/app/ru.koleboshin.tools` — 404, приложение ещё не заведено.
  - Ключ привязан к приложениям и методам, выбранным при создании (методы можно добавить, отредактировав ключ; значение ключа при этом не меняется).
- В `keystore/` уже лежат `rustore-api-key.pem` и `rustore-api-key.txt` (RSA 2048, PKCS#8, создан 30.12.2026 11:36). **Key ID в файлах отсутствует** — его нужно взять в консоли (Компания/Разработчик → API RuStore). Без `keyId` токен не получить; реальный запрос токена не выполняли.
- Авторизация: `POST https://public-api-m.rustore.ru/public/auth/` с `{keyId, timestamp, signature}`; `signature` = RSA PKCS#1 v1.5 SHA-512 (`SHA512withRSA`) от строки `keyId + timestamp` в Base64, `timestamp` ISO 8601 (±60 с от сервера). В ответ `body.jwe` (живёт 900 с); далее заголовок `Public-Token: <jwe>`.
- Методы: список приложений `GET /public/v1/application`; черновик версии `POST /public/v1/application/{packageName}/version` (body: appName, appType MAIN, categories, ageLegal, shortDescription ≤80, fullDescription ≤4000, whatsNew ≤5000, publishType INSTANTLY/MANUAL/DELAYED; ответ — versionId); загрузка APK `POST /public/v1/application/{packageName}/version/{versionId}/apk?isMainApk=true&servicesType=Unknown` (multipart, поле `file`, до 5 ГБ, versionCode выше активного); отправка на модерацию `POST /public/v1/application/{packageName}/version/{versionId}/commit?priorityUpdate=0`; ещё есть иконка, скриншоты, статус версий, ручная/отложенная публикация — см. документацию.
- Сделано: `tools/rustore-api.mjs` — `node tools/rustore-api.mjs token <keyId>` и `apps <keyId>` (без зависимостей; keyId из аргумента, `RUSTORE_KEY_ID` или `keystore/rustore-key-id.txt`; ключ берёт из `keystore/rustore-api-key.pem|txt`; подпись проверена локально через `crypto.verify` — OK). Сам ничего не публикует.
- `docs/RuStore-публикация.md` — подробный разбор, ссылки на документацию, порядок первой публикации.

## Что дальше (для чата приложения)

1. В RuStore Консоли завести приложение K-Tools (`ru.koleboshin.tools`), загрузить иконку/скриншоты и опубликовать первую версию 0.4 через веб-консоль.
2. Взять **Key ID** ключа (или создать ключ заново с нужными методами и приложением), положить в `keystore/rustore-key-id.txt` (не в git).
3. Проверить `node tools/rustore-api.mjs apps <keyId>`, затем автоматизировать обновления: черновик → APK → `whatsNew` → commit на модерацию.
4. По дорожной карте README: 0.5 — изображения (размер/обрезка/сжатие офлайн), валидаторы; 0.6 — настройки DNS-резолвера, история проверок.

Документация RuStore:
- https://www.rustore.ru/help/work-with-rustore-api/api-authorization-process
- https://www.rustore.ru/help/work-with-rustore-api/api-authorization-token
- https://www.rustore.ru/help/work-with-rustore-api/api-upload-publication-app
- https://www.rustore.ru/help/work-with-rustore-api/api-upload-publication-app/create-draft-version
- https://www.rustore.ru/help/work-with-rustore-api/api-upload-publication-app/apk-file-upload/file-upload-apk
- https://www.rustore.ru/help/work-with-rustore-api/api-upload-publication-app/send-draft-app-for-moderation
