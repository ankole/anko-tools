#!/usr/bin/env node
// RuStore Console API: получение JWE-токена по приватному ключу и список приложений.
//
// Ключ создаётся в RuStore Консоли: Компания (или Разработчик) → API RuStore → Создать ключ.
// Нужны: keyId (число из консоли) и приватный ключ (Base64 или PEM) — лежат в keystore/.
// keyId можно передать аргументом, переменной RUSTORE_KEY_ID или файлом keystore/rustore-key-id.txt
//
//   node tools/rustore-api.mjs token [keyId]
//   node tools/rustore-api.mjs apps [keyId]
//
// Документация:
//   https://www.rustore.ru/help/work-with-rustore-api/api-authorization-token
//   https://www.rustore.ru/help/work-with-rustore-api/api-upload-publication-app/get-app-list

import crypto from 'node:crypto'
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const BASE = 'https://public-api-m.rustore.ru'
const KEY_FILES = ['keystore/rustore-api-key.pem', 'keystore/rustore-api-key.txt']

function loadPrivateKey() {
  for (const rel of KEY_FILES) {
    const p = path.join(ROOT, rel)
    if (!fs.existsSync(p)) continue
    let text = fs.readFileSync(p, 'utf8').trim()
    if (!text.includes('BEGIN')) {
      // В консоли ключ показывают строкой Base64 без PEM-заголовков
      const body = text.replace(/\s+/g, '').match(/.{1,64}/g).join('\n')
      text = `-----BEGIN PRIVATE KEY-----\n${body}\n-----END PRIVATE KEY-----\n`
    }
    return crypto.createPrivateKey(text)
  }
  throw new Error('Не найден приватный ключ: keystore/rustore-api-key.pem или .txt')
}

function loadKeyId(arg) {
  const id = arg || process.env.RUSTORE_KEY_ID ||
    (fs.existsSync(path.join(ROOT, 'keystore/rustore-key-id.txt'))
      ? fs.readFileSync(path.join(ROOT, 'keystore/rustore-key-id.txt'), 'utf8').trim()
      : '')
  if (!id) throw new Error('Нужен keyId: аргумент, переменная RUSTORE_KEY_ID или keystore/rustore-key-id.txt (ID ключа из RuStore Консоли)')
  return String(id)
}

/** Подпись: SHA512withRSA (PKCS#1 v1.5) от строки keyId + timestamp. */
export function makeAuthBody(keyId, privateKey, now = new Date()) {
  const timestamp = now.toISOString().replace('Z', '+00:00')
  const message = `${keyId}${timestamp}`
  const signature = crypto.sign('sha512', Buffer.from(message, 'utf8'), privateKey).toString('base64')
  return { keyId, timestamp, signature }
}

async function getToken(keyId, privateKey) {
  const body = makeAuthBody(keyId, privateKey)
  const res = await fetch(`${BASE}/public/auth/`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
    body: JSON.stringify(body)
  })
  const json = await res.json().catch(() => ({}))
  if (!res.ok || json.code !== 'OK' || !json.body?.jwe) {
    throw new Error(`Авторизация не удалась (HTTP ${res.status}): ${json.message || JSON.stringify(json)}`)
  }
  return json.body
}

async function main() {
  const [cmd, arg] = process.argv.slice(2)
  const keyId = loadKeyId(arg)
  const privateKey = loadPrivateKey()

  if (cmd === 'token') {
    const { jwe, ttl } = await getToken(keyId, privateKey)
    console.log(JSON.stringify({ code: 'OK', ttl, jwe }))
    return
  }
  if (cmd === 'apps') {
    const { jwe, ttl } = await getToken(keyId, privateKey)
    const res = await fetch(`${BASE}/public/v1/application`, {
      headers: { 'Accept': 'application/json', 'Public-Token': jwe }
    })
    const json = await res.json().catch(() => ({}))
    if (!res.ok || json.code !== 'OK') {
      throw new Error(`Список приложений не получен (HTTP ${res.status}): ${json.message || JSON.stringify(json)}`)
    }
    const apps = (json.body?.content || []).map(a => ({
      appId: a.appId, packageName: a.packageName, appName: a.appName,
      appStatus: a.appStatus, versionName: a.versionName, versionCode: a.versionCode
    }))
    console.log(JSON.stringify({ tokenTtl: ttl, apps }, null, 2))
    return
  }
  console.log('Команды: token [keyId] | apps [keyId]')
}

if (process.argv[1] && path.resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  main().catch(e => { console.error(e.message); process.exit(1) })
}
