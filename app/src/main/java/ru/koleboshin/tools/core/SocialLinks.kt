package ru.koleboshin.tools.core

object SocialLinks {
    data class Link(val platform: String, val kind: String, val url: String)
    data class Note(val name: String, val text: String)
    data class Result(
        val links: List<Link>,
        val notes: List<Note>,
        val nick: String,
        val phone: String
    )

    fun normalizeNick(raw: String): String {
        var value = raw.trim()
        if (value.isEmpty()) return ""
        value = value.replace(Regex("^https?://", RegexOption.IGNORE_CASE), "")
        value = value.replace(Regex("^www\\.", RegexOption.IGNORE_CASE), "")
        if (value.contains('/')) {
            value = value.split('/').filter { it.isNotEmpty() }.lastOrNull() ?: ""
        }
        value = value.substringBefore('?').substringBefore('#')
        value = value.removePrefix("@").replace(Regex("\\s+"), "")
        return value.trim()
    }

    fun normalizePhone(raw: String): String {
        var digits = raw.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        if (digits.length == 11 && digits.startsWith("8")) digits = "7" + digits.substring(1)
        else if (digits.length == 10) digits = "7" + digits
        if (digits.length != 11 || !digits.startsWith("7")) return ""
        return digits
    }

    fun build(rawNick: String, rawPhone: String): Result {
        val nick = normalizeNick(rawNick)
        val phone = normalizePhone(rawPhone)
        val links = mutableListOf<Link>()

        if (nick.isNotEmpty()) {
            links += Link("Telegram", "по нику", "https://t.me/$nick")
            links += Link("Skype", "по нику", "skype:$nick?chat")
        }
        if (phone.isNotEmpty()) {
            links += Link("Telegram", "по номеру", "https://t.me/+$phone")
            links += Link("WhatsApp", "по номеру", "https://wa.me/$phone")
            links += Link("Viber", "по номеру", "viber://chat?number=%2B$phone")
        }
        if (nick.isNotEmpty()) {
            links += listOf(
                Link("ВКонтакте", "по нику", "https://vk.com/$nick"),
                Link("Одноклассники", "по нику", "https://ok.ru/$nick"),
                Link("YouTube", "по нику", "https://youtube.com/@$nick"),
                Link("TikTok", "по нику", "https://tiktok.com/@$nick"),
                Link("X (Twitter)", "по нику", "https://x.com/$nick"),
                Link("Instagram", "по нику", "https://instagram.com/$nick"),
                Link("Facebook", "по нику", "https://facebook.com/$nick"),
                Link("Threads", "по нику", "https://threads.net/@$nick"),
                Link("Bluesky", "по нику", "https://bsky.app/profile/$nick"),
                Link("Pinterest", "по нику", "https://pinterest.com/$nick"),
                Link("Twitch", "по нику", "https://twitch.tv/$nick"),
                Link("GitHub", "по нику", "https://github.com/$nick"),
                Link("LinkedIn", "по нику", "https://linkedin.com/in/$nick"),
                Link("Дзен", "по нику", "https://dzen.ru/$nick")
            )
        }

        val notes = listOf(
            Note(
                "Signal",
                "Публичной ссылки по нику нет: профиль определяется номером телефона и в поиске не публикуется. Ссылку-приглашение можно получить в приложении: «Настройки» → «Профиль» → QR-код."
            ),
            Note(
                "Discord",
                "Ссылка на профиль строится по числовому ID, а не по нику: включите «Настройки» → «Дополнительно» → «Режим разработчика», затем ПКМ по пользователю → «Копировать ID» и подставьте в discord.com/users/ID."
            ),
            Note(
                "Rutube",
                "Канал имеет числовой адрес: откройте свой канал, скопируйте ссылку из адресной строки — она выглядит как rutube.ru/channel/НОМЕР/. По нику канала ссылка не строится."
            ),
            Note(
                "MAX",
                "Публичной ссылки по нику нет: max.ru/ник и max.ru/u/ник отдают 404. Ссылка на личный профиль — вида max.ru/u/… — выдаётся приложением: откройте профиль → QR-код / «Пригласить по ссылке»."
            ),
            Note(
                "ВКонтакте по номеру",
                "Ссылки по номеру телефона ВКонтакте не даёт. Найдите человека по номеру в поиске приложения или попросите короткое имя."
            )
        )

        return Result(links, notes, nick, phone)
    }
}
