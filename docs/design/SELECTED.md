# Выбранное направление: H — Living Atmosphere (+ Night Olive)

Светлая основа — **Living Atmosphere**: живые soft-орбы на фоне, полупрозрачные glass-ряды, spring CTA.  
Тёмная тема — **Night Olive Glass**: ink-фон, olive glow, glass surfaces.  
Переключение — кнопка в тулбаре с circular reveal (как в Telegram).

Превью направлений: [ui-style-variants.html](ui-style-variants.html)

## Токены (светлая)

| Роль | Hex | Использование |
| --- | --- | --- |
| Primary / Olive | `#556B2F` | CTA, free-слоты, акценты |
| Olive muted | `#E7EBD9` | фон free / indicator |
| Background | `#EEF0E6` | база под орбами |
| Surface | `#F7F5EE` | плотные поверхности |
| Glass | `#FFFDF8` @ ~72% | строки списка, tabbar |
| Ink | `#1F1C17` | основной текст |
| Busy | `#D6D2C8` | занятые слоты |
| Line | `#C9C3B5` | бордеры glass |
| Danger | `#B42318` | ошибки |

## Токены (тёмная)

| Роль | Hex |
| --- | --- |
| Olive | `#8FA66A` |
| Background | `#17150F` |
| Surface | `#242018` |
| Glass | `#FFFDF8` @ ~8% |
| Ink | `#F5F2EA` |

## UI-принципы

- Крупный / заметный бренд FreeWhen в тулбаре
- Атмосфера (орбы) за контентом, не плоский fill
- Друзья — glass rows, не тяжёлые карточки
- Тема: мгновенный circular reveal от иконки
- Без purple neon / terracotta-serif / broadsheet

## Код

- Палитра + тема: `android/ui/design-system/.../FreeWhenColors.kt`, `Theme.kt`
- Орбы: `AtmosphereBackground.kt`
- Toggle + reveal: `ThemeToggleButton`, `CircularThemeReveal.kt`
- Persist: `ThemeSettingsStore`
