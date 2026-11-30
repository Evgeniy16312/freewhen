# Выбранное направление: E — Ink & Olive

Сдержанный editorial. Меньше «аппности». Olive — только CTA и свободные слоты.

## Токены

| Роль | Hex | Использование |
| --- | --- | --- |
| Primary / Olive | `#556B2F` | CTA, free-слоты, акценты |
| Olive muted | `#E7EBD9` | фон free-блока |
| Background | `#F3F1EC` | фон экрана |
| Surface / Paper | `#FFFDF8` | листы контента |
| Ink | `#1F1C17` | основной текст |
| Busy | `#D6D2C8` | занятые слоты |
| Line | `#C9C3B5` | разделители / бордеры |
| Danger | `#B42318` | ошибки |

## UI-принципы

- Крупное имя FreeWhen на онбординге
- Друзья — простой список, без соцкарточек
- Календарь: колонка интервалов; free = olive wash
- Комментарии компактно под слотом
- Без неонового glow / dark-first / purple gradients

## Код

Токены: `android/ui/design-system/.../FreeWhenColors.kt`  
Тема: `android/ui/design-system/.../Theme.kt`

Превью палитры: [preview.html](preview.html)  
Образцы экранов MVP: [screens.html](screens.html)  
Календарь v2 (месяц → день → комменты): [calendar-screens.html](calendar-screens.html)  
Сценарии: [../CALENDAR_UX.md](../CALENDAR_UX.md)
