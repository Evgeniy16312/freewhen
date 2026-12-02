# UX-флоу и экраны MVP

## Карта экранов

1. **Splash / Session check**
2. **Onboarding** — ценность в 2–3 слайда
3. **AuthGoogle** — вход через Gmail (Google Sign-In)
4. **Permissions** — контакты, уведомления (с объяснением зачем)
5. **HomeFriends** — список друзей + индикатор «свободен сегодня вечером»
6. **MyCalendar** — день/неделя, CRUD блоков
7. **FriendCalendar** — read-only + тап по слоту
8. **SlotThread** — комментарии / предложение встречи
9. **Notifications**
10. **Settings** — приватность, видимость по умолчанию, удаление аккаунта, политика

## Онбординг → первый день

```text
Splash → Onboarding → Google Sign-In → Permissions → MyCalendar (empty state)
```

Empty state MyCalendar: CTA «Отметить сегодня» → bottom sheet создания блока (Busy / Free + время + опциональный коммент).

## Предложение встречи

```text
HomeFriends → FriendCalendar → tap Free slot → SlotThread
  → compose "давай в 19:30" → Send
  → owner push → reply → status Confirmed
```

## Навигация (Compose)

Нижняя панель после онбординга:

- Друзья
- Мой календарь
- Уведомления
- Ещё (настройки)

## Тон UI

- Спокойный, читаемый календарь; акцент на свободных слотах.
- Не «соцсеть-лента», а утилита договорённостей.
- Без тёмной неоновой эстетики по умолчанию — светлая Material 3 тема, позже системная.
