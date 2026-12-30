# Публикация K-Tools в RuStore по API-ключу

Проверено 30.12.2026 по документации RuStore (ссылки ниже).

## Коротко

**Да, RuStore Console API позволяет публиковать версии приложения по API-ключу** — без захода в веб-консоль:
создать черновик версии, загрузить APK (или AAB), иконку, скриншоты, отправить на модерацию,
включить ручную/отложенную/частичную публикацию, посмотреть статус, удалить черновик.

Два ограничения, из-за которых «в один запрос с нуля» не получится:

1. **Нужна хотя бы одна активная версия приложения в RuStore Консоли** (это прямо написано в
   [обзоре API](https://www.rustore.ru/help/work-with-rustore-api/api-upload-publication-app)
   и в [создании черновика](https://www.rustore.ru/help/work-with-rustore-api/api-upload-publication-app/create-draft-version):
   «создание черновика возможно только при наличии активной версии приложения»).
   Первую версию/карточку заводят через веб-консоль, дальше — API.
2. **Ключ привязан к приложениям и методам.** При создании ключа в консоли
   (Компания/Разработчик → API RuStore → Создать ключ) выбирают приложения и методы API.
   Если ключ создан «на все приложения», позже созданное приложение в него не попадает автоматически;
   методы можно добавить, отредактировав ключ (значение ключа при этом не меняется).

Публичный каталог: `https://www.rustore.ru/catalog/app/ru.koleboshin.tools` сейчас отдаёт 404 —
приложение в RuStore ещё не заведено.

## Что уже есть на машине

| Файл | Что это |
|---|---|
| `keystore/rustore-api-key.pem` | приватный ключ RSA 2048 (PKCS#8), создан 30.12.2026 11:36 |
| `keystore/rustore-api-key.txt` | тот же ключ одной строкой Base64 (как показывает консоль) |
| `keystore/koleboshin-tools.jks` | ключ подписи APK (не путать с API-ключом) |

**Key ID получен:** `2351039029`, сохранён в `keystore/rustore-key-id.txt` (не в git).
Проверено 30.12.2026: токен выдаётся (`code: OK`, TTL 900 с), список приложений читается:

```json
{ "appId": 2063819523, "packageName": "ru.koleboshin.tools", "appName": "anko-tools",
  "appStatus": "NOT_PUBLISHED", "versionCode": 0 }
```

Пока у приложения нет активной версии (`NOT_PUBLISHED`), API не даст создать черновик —
первую версию публикуют через мастер в RuStore Консоли. После её выхода можно автоматизировать обновления.

Убедиться, что у ключа включены нужные методы: список приложений, создание черновика версии,
загрузка APK, загрузка иконки, загрузка скриншотов, отправка на модерацию (и, если нужна ручная
публикация — «Ручная публикация»).

## Авторизация

1. `POST https://public-api-m.rustore.ru/public/auth/` с JSON:

   ```json
   { "keyId": "123456", "timestamp": "2026-12-30T13:00:00.000+00:00", "signature": "…base64…" }
   ```

   `signature` — RSA-подпись SHA-512 (PKCS#1 v1.5, `SHA512withRSA`) от строки `keyId + timestamp`
   (без разделителя!) приватным ключом; в Base64. `timestamp` — ISO 8601, отклонение от серверного
   времени не больше 60 секунд.
2. Ответ: `{"code":"OK","body":{"jwe":"…","ttl":900}}` — токен живёт 15 минут.
3. Дальше токен передаётся в заголовке `Public-Token: <jwe>`.

## Что умеет API (эндпоинты)

База: `https://public-api-m.rustore.ru`.

| Действие | Метод и путь |
|---|---|
| Токен | `POST /public/auth/` |
| Список приложений | `GET /public/v1/application` |
| Создать черновик версии | `POST /public/v1/application/{packageName}/version` (тело: `appName`, `appType`: `MAIN`, `categories`, `ageLegal`, `shortDescription` ≤80, `fullDescription` ≤4000, `whatsNew` ≤5000, `publishType`: `INSTANTLY`/`MANUAL`/`DELAYED`, …; ответ — `versionId`) |
| Загрузить APK | `POST /public/v1/application/{packageName}/version/{versionId}/apk?isMainApk=true&servicesType=Unknown` (multipart, поле `file`, ≤5 ГБ; версия APK должна быть выше текущей активной) |
| Загрузить иконку / скриншоты | отдельные методы из раздела «Загрузка иконки приложения», «Загрузка скриншотов» (точные параметры — в документации) |
| Отправить на модерацию | `POST /public/v1/application/{packageName}/version/{versionId}/commit?priorityUpdate=0` (priorityUpdate 0–5, необязателен) |
| Статус версий, ручная публикация | отдельные методы из раздела API (см. документацию) |

Полный список методов: [Загрузка и публикация приложений с помощью API RuStore](https://www.rustore.ru/help/work-with-rustore-api/api-upload-publication-app).

Ограничения загрузки APK: только `.apk`, до 5 ГБ, код версии строго выше текущего активного,
один основной APK (`isMainApk=true`), максимум 10 файлов (основной + HMS и др. подписи).

## Скрипт

`tools/rustore-api.mjs` — генерация токена и список приложений (Node 18+, без зависимостей).
Key ID берётся из `keystore/rustore-key-id.txt` (или аргументом / `RUSTORE_KEY_ID`).

**Важно:** RuStore API отдаёт цепочку сертификатов, которую встроенное хранилище Node не знает
(на Windows — «SELF_SIGNED_CERT_IN_CHAIN»). Нужно запускать Node с системным хранилищем
сертификатов: ключ `--use-system-ca` (Node 22.15+ / 24, проверено на Node v24.22.3).

```bash
node --use-system-ca tools/rustore-api.mjs token  # {"code":"OK","ttl":900,"jwe":"…"}
node --use-system-ca tools/rustore-api.mjs apps   # приложения аккаунта: appId, packageName, статус, версия
```

Приватный ключ скрипт берёт из `keystore/rustore-api-key.pem` или `.txt` (сам добавит PEM-заголовки).
Скрипт **не** публикует ничего сам — только авторизация и чтение списка приложений.

## Порядок первой публикации K-Tools

1. В RuStore Консоли создать приложение: название **K-Tools**, пакет `ru.koleboshin.tools`
   (не менять — от него зависит обновление установленной версии), категория «Инструменты»,
   описание, иконка 512×512, скриншоты (в `docs/screenshots/`), возрастной рейтинг, контакты
   разработчика, политика конфиденциальности (приложение не собирает данные; сетевые запросы идут
   напрямую с телефона).
2. В разделе API RuStore создать/отредактировать ключ: выбрать это приложение и методы публикации,
   скопировать **Key ID**.
3. Первую версию (0.4, versionCode 4, APK — `app/build/outputs/apk/release/app-release.apk`,
   он же `K-Tools-0.4.apk`) опубликовать через консоль.
4. Следующие версии — по API: черновик версии → APK → иконка/скриншоты → модерация → публикация.
   Для обновления хватит загрузки APK и `whatsNew` (остальные поля подтянутся из активной версии).

Документация:
- [Авторизация](https://www.rustore.ru/help/work-with-rustore-api/api-authorization-process)
- [Получение токена](https://www.rustore.ru/help/work-with-rustore-api/api-authorization-token)
- [Обзор публикации через API](https://www.rustore.ru/help/work-with-rustore-api/api-upload-publication-app)
- [Создание черновика версии](https://www.rustore.ru/help/work-with-rustore-api/api-upload-publication-app/create-draft-version)
- [Загрузка APK](https://www.rustore.ru/help/work-with-rustore-api/api-upload-publication-app/apk-file-upload/file-upload-apk)
