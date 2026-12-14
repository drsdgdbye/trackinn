---
name: mobile-navigation
description: Переходы, вкладки, параметры маршрутов и возврат в Navigation Compose приложения TrackInn.
---
# Навигация

Объявляй маршрут и построение аргументов в `ui/navigation/Screen.kt`. В `TrackinnRoot.kt` регистрируй `composable`, разбирай `navArgument`, создавай ViewModel в области нужного back stack entry. Согласуй типы и значения по умолчанию с режимами создания и редактирования.

Экран сообщает `onTaskClick(id)` или `onBack`. Только навигационная граница читает маршрут и выбирает `navigate`, `popBackStack` и `popUpTo`. Не передавай `NavController` в ViewModel. Диалог сообщает результат владельцу состояния.

Для вкладок проверь `bottomNavItems`, `enabledItems`, `mainRoutes`, `startDestination` и `nav.tab.*`. При выключенных разделах доступны настройки. Проверь повторное нажатие, возврат из редактора и восстановление состояния при переключении (`launchSingleTop`, `saveState`, `restoreState`).
