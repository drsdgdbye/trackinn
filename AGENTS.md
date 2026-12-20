# TrackInn

Автономное Android-приложение: задачи, питание, медитация и вес. Один модуль `:app`, исходники в `app/src/main/java/pro/drsdgdbye/trackinn/`. Версии SDK и параметры сборки смотри в `app/build.gradle.kts`, зависимости — в `gradle/libs.versions.toml`.

## CodeGraph

Каждую задачу по анализу или изменению кода начинай с CodeGraph, до текстового поиска и чтения исходников. При наличии `.codegraph/` используй MCP `codegraph_explore` с корнем проекта в `projectPath` или `codegraph explore "запрос"` из корня. Если индекса нет, для его создания выполни `codegraph init` с разрешения пользователя.

## Как выбрать навыки

До изменения кода прочитай [mobile-core](.agents/skills/mobile-core/SKILL.md) и все применимые навыки целиком, один раз за задачу:

- [mobile-domain](.agents/skills/mobile-domain/SKILL.md) — обязательные Use Cases, правила, модели и контракты репозиториев.
- [mobile-data](.agents/skills/mobile-data/SKILL.md) — Room, миграции, DataStore, JSON и реализации репозиториев.
- [mobile-presentation](.agents/skills/mobile-presentation/SKILL.md) — Compose, ViewModel, формы, темы и локализация.
- [mobile-navigation](.agents/skills/mobile-navigation/SKILL.md) — переходы, аргументы, возврат и вкладки.
- [mobile-device-debug](.agents/skills/mobile-device-debug/SKILL.md) — запуск и диагностика на Android.
- [mobile-code-quality](.agents/skills/mobile-code-quality/SKILL.md) — тесты, ревью и завершение любой кодовой задачи.

## Обязательные границы

Clean Architecture + MVVM: `ui → domain ← data`, сборка зависимостей в `di`. ViewModel обращается к предметным данным только через Use Cases. Каждый сценарий имеет единственную публичную операцию `operator fun invoke`. Простота операции не отменяет эту границу.

Сохраняй работу без сети, совместимость с установленными версиями и резервными копиями. Не очищай данные пользователя без явного подтверждения. Не публикуй персональные данные, ключи подписи и локальные настройки. Для commit, push и релиза нужно прямое поручение.

Пиши инструкции и комментарии по-русски, идентификаторы — по-английски. Меняй только необходимое. Известный предел упрощения отмечай `// shortcut: ограничение, когда и как устранить`. Перед сдачей проверь diff и укажи фактические проверки и ограничения.
