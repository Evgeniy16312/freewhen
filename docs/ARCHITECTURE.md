# Архитектура FreeWhen (по стандарту MyAuchanAndroid)

Источник правил: менторский гайд `архитектура MyAuchanAndroid.md` (Auchan MVI / multimodule).  
Весь Android-клиент FreeWhen строится **по этой же ленте слоёв и конвенций**, с заменой пакета `ru.auchan.droid` → `com.freewhen.app` и своих feature-областей.

Полная копия гайда (адаптированная под FreeWhen): [MYAUCHAN_STYLE_GUIDE.md](MYAUCHAN_STYLE_GUIDE.md).

## Одна фраза

**Сеть отдаёт DTO → data мапит в domain → use case отдаёт `Either` → delegate мапит в UI-модель и шлёт Action → reducer обновляет State → Compose тупо рисует → навигация только через Effect.**

## Карта модулей

```
:app
  → :feature:*
       → :domain:*
            ← :data
                 ← :core:network
            ← :core:either
  → :ui:mvi / :ui:components / :ui:design-system
  → :navigation
  → :core:common / :core:uikit / :core:navigation-api
```

| Тип | Назначение |
|-----|------------|
| `:app` | DI-корень, AppNavGraph, тема, склейка |
| `:feature:<area>` | Только presentation: MVI + Compose + nav-вход. **Не знает** Retrofit/DTO/Room |
| `:domain:<area>` | Модели, Repository interface, UseCase. **Не знает** Compose/Retrofit |
| `:data` | Один модуль: RepositoryImpl + mapper DTO→domain |
| `:core:network` | Retrofit, OkHttp, Moshi DTO, safeApiCall |
| `:core:either` | `Either`, `FlowBaseErrorWrapper`, `BaseError` |
| `:ui:mvi` | MviViewModel, IntentDelegate, StatusState, launchRequest |
| `:ui:*` | design-system / components — **не знают** domain |
| `:navigation` | Routes / NavRoutes |

### Правило зависимостей (наизусть)

```
feature  →  domain  ←  data  ←  core:network
                ↑
           core:either
```

- `feature` **не** зависит от `:data`
- `domain` **не** зависит от `:data` и Compose
- DTO только в `:core:network`
- DTO→domain только в `:data` (`mapper` / handler)
- Domain→UI только в `feature/.../mapper`

В `feature:*` почти всё `internal`. Публичное API — nav-вход (`XxxScreen()`, `buildXxxGraph()`).

## Стек (не изобретать заново)

- Kotlin 2.x, Jetpack Compose, Hilt
- Сеть: Retrofit + OkHttp + **Moshi** (не kotlinx.serialization)
- Ошибки: `Either<BaseError, T>` + `FlowBaseErrorWrapper<T>`
- Состояние: MVI (`:ui:mvi`)
- Навигация: `Navigator` / `LocalNavigator`, не сырой `NavController` в UI-колбэках
- Версии: только `gradle/libs.versions.toml`
- Строки UI: `strings.xml`
- Отступы: `Size.dp16`, не `16.dp`

## MVI-лента

```
User tap → EventHandlers → ViewModel.onIntent(Intent)
  → IntentDelegate (use case, mapping)
       ├── Action → Reducer (private on*) → State → Compose
       └── Effect → ObserveAsEvents → navigation / sheet / snackbar
```

| Контракт | Вопрос |
|----------|--------|
| Intent | Что хочет пользователь? (`OnRetryClick`) |
| Action | Как изменить State? (`SetLoading`) |
| State | Что на экране? + отдельные флаги алертов |
| Effect | Одноразовое действие |
| Reducer | Чистая `(Action, State) → State` |
| Delegate | Оркестратор; `launchRequest`, не `scope.launch` |
| ViewModel | Только фасад `when (intent) → delegate.*` |
| UI | Dumb render готового State |

Алерт **не** вешать на `status is Error` — отдельный `isErrorAlertVisible`.

## Порядок реализации фичи

```
1. DTO + API          (:core:network)
2. Domain model + Repository interface
3. UseCase + params
4. RepositoryImpl + mapper (:data)
5. DI binds
6. MVI contract (State/Intent/Action/Effect/Reducer)
7. Delegate + UiMapper + ErrorUiMapper
8. ViewModel
9. Compose Screen + Content + EventHandlers
10. Navigation + strings
11. Чеклист pre-ship / MR: [`MR_REVIEW_CHECKLIST.md`](MR_REVIEW_CHECKLIST.md)
```

## Области FreeWhen (планируемые пары domain/feature)

| Area | Зачем |
|------|--------|
| `auth` | Google/Gmail Sign-In (позже VK), сессия; без телефона |
| `contacts` | синк хешей, матчи |
| `calendar` | свои события |
| `friends` | список друзей / видимость |
| `thread` | комментарии к слоту |
| `notifications` | лента пушей |
| `settings` | приватность, удаление аккаунта |

Эталон пары при старте scaffold: `:domain:calendar` + `:feature:calendar` (или `auth` как первая вертикаль).

## Продуктовый контур

- Платформа: Android only
- Стор: RuStore, бесплатно
- applicationId: `com.freewhen.app`
- См. также: [PRODUCT.md](PRODUCT.md), [PRIVACY_MODEL.md](PRIVACY_MODEL.md), [RUSTORE_RELEASE.md](RUSTORE_RELEASE.md)
