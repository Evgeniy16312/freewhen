# Менторский гайд: архитектура MyAuchanAndroid и полный цикл фичи «Профиль»

Документ для человека, который только входит в проект. Читай сверху вниз: сначала карта мира, потом правила, потом руками собираем фичу «получить профиль с сети и показать на экране».

В репозитории профиль **уже существует**. Этот гайд специально написан так, будто фичи ещё нет: так проще понять, *в каком порядке* ты должен думать и писать код. В конце каждого шага есть ссылки на живые файлы.

Официальные источники правды (открывай, когда захочешь углубиться):

- Модули: `docs/module/MODULE_CREATION_GUIDE.md`
- MVI: `docs/mvi/MVI_ARCHITECTURE.md`, `docs/mvi/MVI_QUICK_GUIDE.md`
- Either: `docs/either/README_EITHER.md`, `docs/either/EITHER_QUICK_REFERENCE.md`
- Навигация: `docs/navigation/NAVIGATION.md`
- UI state: `docs/rules_project/UI_STATE_RULE.md`
- Чеклист MR: `docs/rules_project/MR_REVIEW_CHECKLIST.md`
- Стандарты: `docs/rules_project/AGENTS.md`

Эталон пары модулей: `:domain:product-details` + `:feature:product-details`.

---

## 1. Как устроен проект: карта мира

Это **мультимодульное** Android-приложение. Корневой пакет: `ru.auchan.droid`.

Слои не «папки внутри одного модуля». Это **отдельные Gradle-модули** с жёстким правилом зависимостей:

```
┌─────────────────────────────────────────────────────────────┐
│  :app                                                       │
│  DI-корень, AppNavGraph, тема, сборка фич в одно приложение │
└───────────────────────────┬─────────────────────────────────┘
                            │ зависит от feature:*
                            ▼
┌─────────────────────────────────────────────────────────────┐
│  :feature:*                                                 │
│  Только presentation: MVI, Compose, навигационный вход      │
│  НЕ знает Retrofit, DTO, Room. Знает только domain          │
└───────────────────────────┬─────────────────────────────────┘
                            │ зависит от domain:*
                            ▼
┌─────────────────────────────────────────────────────────────┐
│  :domain:*                                                  │
│  Модели бизнеса, интерфейс репозитория, UseCase             │
│  НЕ знает Android UI, Retrofit, Moshi-DTO                   │
└──────────────▲──────────────────────────────────────────────┘
               │ реализует интерфейсы domain
┌──────────────┴──────────────────────────────────────────────┐
│  :data                                                      │
│  Один центральный модуль. RepositoryImpl, mapper DTO→domain │
└──────────────▲──────────────────────────────────────────────┘
               │ ходит в сеть
┌──────────────┴──────────────────────────────────────────────┐
│  :core:network                                              │
│  Retrofit API, DTO, safeApiCall, OkHttp                     │
└─────────────────────────────────────────────────────────────┘
```

### Типы модулей

| Тип | Примеры | Зачем |
|-----|---------|--------|
| `:app` | приложение | Склеивает всё, граф навигации |
| `:core:*` | `common`, `either`, `network`, `uikit`, `navigation-api` | Инфраструктура, без бизнес-фич |
| `:ui:*` | `mvi`, `components`, `design-system` | UI-киты. **Не знают domain-модели** |
| `:domain:<area>` | `profile`, `product-details`, `cart` | Контракт бизнеса |
| `:feature:<area>` | `profile`, `product-details` | Экран и MVI |
| `:data` | один модуль | Реализации всех репозиториев |
| `:navigation` | маршруты | `ProfileRoutes`, `NavRoutes` |

### Правило зависимостей (выучи наизусть)

```
feature  →  domain  ←  data  ←  core:network
                ↑
           core:either
```

- `feature` **не** зависит от `:data`.
- `domain` **не** зависит от `:data` и **не** зависит от Compose.
- DTO живут в `:core:network`, domain-модели — в `:domain:*`.
- Маппинг `DTO → domain` живёт в `:data` (`data/mapper`), не в репозитории «на коленке» и не в UI.

Если завтра второй экран тоже захочет профиль (корзина, лояльность, чекаут) — он берёт `:domain:profile`. Сеть и DTO не протекают в фичи.

### visiblity

В `feature:*` почти всё `internal`: ViewModel, Reducer, Delegate, State, Intent, Action, Effect, EventHandlers.

Публичное API фичи — навигационный вход (`MyDataScreen()`, `buildProfileGraph()`).

---

## 2. Стек, который нельзя «изобретать заново»

- Kotlin 2.x, Compose, Hilt
- Сеть: Retrofit + OkHttp + **Moshi** (не kotlinx.serialization)
- Ошибки: `Either<BaseError, T>` + `FlowBaseErrorWrapper<T>`
- Состояние экрана: Auchan MVI (`:ui:mvi`)
- Навигация: `Navigator` / `LocalNavigator`, не сырой `NavController`
- Версии только из `gradle/libs.versions.toml`
- Строки UI — в `strings.xml`
- Отступы — `Size.dp16`, не `16.dp`

---

## 3. MVI: как думает экран

Это не «ViewModel с кучей LiveData». Поток строго односторонний:

```
Пользователь тапнул
        │
        ▼
EventHandlers  →  viewModel.onIntent(Intent)
        │
        ▼
ViewModel.handleIntent()     ← только маршрутизатор, без бизнес-логики
        │
        ▼
IntentDelegate               ← use case, mapping, onAction / onEffect
        │
        ├── Action  →  Reducer (чистая функция)  →  новый State  →  Compose
        └── Effect  →  ObserveAsEvents            →  навигация / bottom sheet / snackbar
```

Запомни роли:

| Контракт | Вопрос, на который отвечает | Пример |
|----------|-----------------------------|--------|
| **Intent** | Что *хочет* пользователь? | `OnRetryClick`, `OnBackClick` |
| **Action** | Как *изменить* State? | `SetLoading`, `SetSuccess(uiModel)` |
| **State** | Что *сейчас* на экране? | `status`, `profile`, флаги алертов |
| **Effect** | Что сделать *один раз*? | `NavigateBack`, `ShowErrorBottomSheet` |
| **Reducer** | `(Action, State) → State` без сайд-эффектов | `state.copy(...)` в private `on*` |
| **Delegate** | Оркестратор: сеть, маппинг, решение «куда идти» | `load()`, `onBackClick()` |
| **ViewModel** | Фасад: `when (intent) → delegate.*` | не вызывает use case сам |
| **UI** | Тупой рендер готового State + колбэки | без маппинга domain → UI |

### StatusState

Для асинхронной загрузки почти всегда:

```kotlin
StatusState.Idle
StatusState.Loading
StatusState.Success(data)
StatusState.Error(message)
```

Алерт **не** вешается на `state.status is StatusState.Error`. Для снекбара/баннера нужен **отдельный boolean** в State (`isErrorAlertVisible`). Иначе алерт будет жить, пока живёт Error-статус, и ты не сможешь его закрыть независимо от экрана.

### launchRequest, не scope.launch

В Delegate запрещён голый `scope.launch`. Используй:

- `launchRequest(key, CANCEL_PREVIOUS)` — загрузка, refresh, поиск (важен последний ответ)
- `launchRequest(key, IGNORE_IF_RUNNING)` — save / logout / submit (нельзя тыкать дважды)
- `launchTracked { }` — таймер, polling, слушатели

Ключи выноси в `companion object`, не пиши `"load"` магической строкой.

### Reducer: каждая ветка — private `on*`

```kotlin
override fun invoke(action: ProfileAction, state: ProfileState): ProfileState =
    when (action) {
        is ProfileAction.SetLoading -> onSetLoading(state)
        is ProfileAction.SetSuccess -> onSetSuccess(action, state)
        is ProfileAction.SetError -> onSetError(action, state)
    }
```

Писать `state.copy(...)` прямо в `when` — нарушение. Reducer не вызывает use case, mapper, ресурсы, корутины.

### EventHandlers

Все колбэки экрана собираются в один `@Immutable data class`. Holder шлёт **только Intent**. Навигация и BottomSheet — только из `ObserveAsEvents`.

Дочерним composable передавай **отдельные лямбды**, не весь holder (если так принято на конкретном экране — смотри соседей; на MyData holder иногда прокидывают целиком, это исторический экран).

### Dumb UI

Composable:

- рисует уже готовые UI-модели и флаги;
- не мапит `Profile` → «Иван Иванов»;
- не решает, можно ли жать Save;
- не ходит в сеть;
- не вызывает `navigator` в колбэке кнопки (кроме редких легаси-исключений — новые экраны так не делают).

Маппинг domain → UI: `feature/.../mapper/`.

---

## 4. Either: как мы работаем с ошибками

Репозиторий и use case возвращают не «голый объект» и не `try/catch` в UI.

```kotlin
typealias FlowBaseErrorWrapper<T> = Flow<Either<BaseError, T>>
```

- `Either.Right(profile)` — успех
- `Either.Left(error)` — ошибка

В Delegate:

```kotlin
fetchProfileUseCase(params).collectEither(
    onStart = { onAction(ProfileAction.SetLoading) },
    onLeft = { error ->
        val message = errorUiMapper(error)
        onAction(ProfileAction.SetError(message))
    },
    onRight = { profile ->
        val uiModel = profileUiMapper.map(profile)
        onAction(ProfileAction.SetSuccess(uiModel))
    },
)
```

Правила:

1. Не игнорируй `onLeft`.
2. Не делай `error.toString()` в UI, если есть `ErrorUiMapper`.
3. Не читай Either блокирующе (`runBlocking`, `.toRightOrNull()` в UI).
4. `try/catch` допустим в data/network (`safeApiCall`), не в Compose и не в Reducer.

---

## 5. На что смотреть в первую очередь (чеклист ментора)

Если запомнить только это — уже будешь писать «по-аушановски»:

1. **Правильный модуль.** Новая бизнес-сущность → `domain:<area>`, не в чужой репозиторий «потому что рядом».
2. **Широкое имя.** `profile`, не `get-profile-once`.
3. **ViewModel — фасад.** `handleIntent` только зовёт `delegate.*`. Не `onAction`/`onEffect` для бизнес-потоков (исключение: совсем тупые UI-интенты вроде смены текста поля — в MyData часть полей идёт через `onAction` из VM; для *новой* фичи лучше и это класть в delegate).
4. **Маппинг не в Compose.** Domain-модель не должна протекать в Text, если можно отдать `ProfileUiModel`.
5. **DTO → domain в `data/mapper`.** Repository вызывает mapper/handler, не содержит 40 полей копипасты.
6. **Строки и отступы.** `stringResource`, `Size.dp*`.
7. **Алерты.** Отдельный флаг + `AuchanAlertsHolder`.
8. **Навигация.** Intent → Effect → `ObserveAsEvents` → `navigator` / `bottomSheetNavigator`.
9. **Трейлинг-запятые и named args** в многострочных вызовах.
10. **Нет `@Volatile`**, нет `scope.launch` в Delegate, нет `collectAsState` у `viewState` (берёшь `viewModel.viewState` напрямую).
11. **Helper**, если Delegate раздувается (> ~300 строк) или смешивает независимые флоу.
12. **Feature не тащит `:data`.**

---

## 6. Учебная задача

**ТЗ (упрощённое):** сделать экран профиля пользователя.

1. Создать модули области `profile`.
2. Сходить в сеть `GET ecom/cmd/profile`.
3. Получить имя, фамилию, телефон, email.
4. Показать их на экране: loading / success / error + retry.
5. Кнопка «назад».

В реальном приложении этот сценарий живёт как экран **«Мои данные»** (`MyData`), плюс меню профиля. Мы намеренно упростим форму, logout и подписки — чтобы увидеть **скелет**. Потом откроешь живой код и увидишь, как скелет обрастает деталями.

---

## 7. Порядок работы: как думать, прежде чем писать

Не начинай с Compose. Порядок такой:

```
1. Контракт API / DTO          (:core:network)
2. Domain-модель + Repository  (:domain:profile)
3. UseCase                     (:domain:profile)
4. RepositoryImpl + mapper     (:data)
5. DI binds                    (network, data, domain)
6. MVI-контракт                (:feature:profile)
7. Delegate + mapper + reducer
8. ViewModel
9. Compose screen
10. Navigation + strings
11. Чеклист / lint
```

Почему сеть и domain раньше UI: экран должен получать **уже понятные** данные. Если начать с UI, ты начнёшь тащить DTO в Compose.

---

## 8. Шаг за шагом: собираем фичу

### Шаг 0. Модули и settings

Создаём пару по гайду:

- `:domain:profile`
- `:feature:profile`

В `settings.gradle.kts`:

```kotlin
include(":domain:profile")
include(":feature:profile")
```

Data и network **не** плодим: профильный API кладётся в существующие `:core:network` и `:data`.

`domain/profile/build.gradle.kts` — как у product-details: `:core:either`, coroutines, Hilt.

`feature/profile/build.gradle.kts` — `:domain:profile`, `:ui:mvi`, `:ui:components`, `:ui:design-system`, `:core:common`, `:core:uikit`, navigation, Compose, Hilt.

Живые файлы:

- `domain/profile/build.gradle.kts`
- `feature/profile/build.gradle.kts`
- `settings.gradle.kts`

---

### Шаг 1. Сеть: DTO + Retrofit

Файл: `core/network/.../api/ProfileApiService.kt`

```kotlin
interface ProfileApiService : ApiService {
    @GET
    suspend fun getProfile(
        @Url url: String,
        @Header(NetworkConstants.HEADER_ACCESS_TOKEN) accessToken: String,
    ): ProfileResponseSnakeCaseDto
}
```

DTO: `core/network/.../model/profile/ProfileResponseDto.kt`

- Moshi: `@JsonClass(generateAdapter = true)`
- Имена JSON через `@param:Json(name = "given_name")`
- Это **транспорт**. Здесь нет бизнес-смысла «телефон подтверждён / не подтверждён» в терминах UI.

Регистрация в `NetworkModule`:

```kotlin
@Provides
@Singleton
fun provideProfileApiService(createNetworkApi: CreateNetworkApi): ProfileApiService {
    return createNetworkApi(ProfileApiService::class.java)
}
```

Endpoint в константах репозитория: `"ecom/cmd/profile"`. URL собирается как `authBaseUrl + endpoint` (`BaseRepository.buildUrl`).

Живые файлы:

- `core/network/src/main/java/ru/auchan/droid/core/network/api/ProfileApiService.kt`
- `core/network/src/main/java/ru/auchan/droid/core/network/model/profile/ProfileResponseDto.kt`
- `core/network/src/main/java/ru/auchan/droid/core/network/di/NetworkModule.kt`
- `data/src/main/java/ru/auchan/droid/data/repository/profile/ProfileRepositoryConstants.kt`

---

### Шаг 2. Domain: модель, репозиторий, use case

Domain не знает `ProfileDto`. Он знает `Profile`.

`domain/profile/.../model/Profile.kt` — чистый data class: имя, фамилия, email, телефон, флаги. Без `@Json`, без Compose.

`domain/profile/.../repository/ProfileRepository.kt`:

```kotlin
interface ProfileRepository {
    fun fetchProfile(
        accessToken: String,
    ): FlowBaseErrorWrapper<Profile>
}
```

Use case — тонкая операция над репозиторием.

`FetchProfileUseCase` (api) + `FetchProfileUseCaseImpl` (impl) + `FetchProfileParams`.

```kotlin
interface FetchProfileUseCase {
    operator fun invoke(params: FetchProfileParams): FlowBaseErrorWrapper<Profile>
}

internal class FetchProfileUseCaseImpl @Inject constructor(
    private val repository: ProfileRepository,
) : FetchProfileUseCase {
    override fun invoke(params: FetchProfileParams): FlowBaseErrorWrapper<Profile> =
        repository.fetchProfile(params.accessToken)
}
```

Почему params-объект, а не голая строка: завтра появятся `forceRefresh`, `includeSubscriptions` — сигнатура use case не разъедется.

Hilt binds в `ProfileDomainModule`:

```kotlin
@Binds
@Singleton
abstract fun bindFetchProfileUseCase(
    fetchProfileUseCaseImpl: FetchProfileUseCaseImpl,
): FetchProfileUseCase
```

Impl — `internal`. Снаружи фича видит только интерфейс use case.

Живые файлы:

- `domain/profile/.../model/Profile.kt`
- `domain/profile/.../repository/ProfileRepository.kt`
- `domain/profile/.../layers/domain/api/FetchProfileUseCase.kt`
- `domain/profile/.../layers/domain/impl/FetchProfileUseCaseImpl.kt`
- `domain/profile/.../layers/domain/impl/params/FetchProfileParams.kt`
- `domain/profile/.../di/modules/ProfileDomainModule.kt`

---

### Шаг 3. Data: реализация репозитория

`data` зависит и от `domain.profile`, и от `core.network`. Это единственное место, где встречаются DTO и `Profile`.

Типичный каркас (как `ProfileRepositoryImpl` + `ProductDetailsRepositoryImpl`):

1. `safeApiCall { api.getProfile(...) }` — IO + catch → `Result`
2. `ResultHandler.handleResult` — переводит в `Either`
3. Handler/mapper: `ProfileDto` → `Profile`

```kotlin
class ProfileRepositoryImpl @Inject constructor(
    private val apiService: ProfileApiService,
    @AuthBaseUrl authBaseUrl: String,
) : BaseRepository(authBaseUrl), ProfileRepository {

    override fun fetchProfile(accessToken: String): FlowBaseErrorWrapper<Profile> = flow {
        val result = safeApiCall {
            apiService.getProfile(
                url = buildUrl(PROFILE_ENDPOINT),
                accessToken = accessToken,
            )
        }
        ResultHandler.handleResult(
            result = result,
            onSuccess = ProfileResponseHandler::handleResponse,
        ).collect { emit(it) }
    }
}
```

Handler:

```kotlin
internal object ProfileResponseHandler {
    fun handleResponse(dto: ProfileResponseSnakeCaseDto): Either<ThrowableError, Profile> {
        val profile = dto.profile
        return if (profile == null) {
            Either.Left(ThrowableError(IllegalStateException("Profile is null")))
        } else {
            Either.Right(AuthMapper.toProfile(profile))
        }
    }
}
```

`AuthMapper.toProfile` — вот он, **единственный** перевод полей JSON в домен (`given_name` → `givenName`, `sn` → `lastName`, `"1"` → boolean).

Binds в `data/.../di/DataModule.kt`:

```kotlin
@Binds
@Singleton
abstract fun bindProfileRepository(
    profileRepositoryImpl: ProfileRepositoryImpl,
): ProfileRepository
```

Hilt теперь знает: когда `FetchProfileUseCaseImpl` просит `ProfileRepository`, дать `ProfileRepositoryImpl`.

Живые файлы:

- `data/src/main/java/ru/auchan/droid/data/repository/profile/ProfileRepositoryImpl.kt`
- `data/src/main/java/ru/auchan/droid/data/repository/profile/handler/ProfileResponseHandler.kt`
- `data/src/main/java/ru/auchan/droid/data/mapper/AuthMapper.kt`
- `data/src/main/java/ru/auchan/droid/data/di/DataModule.kt`

---

### Шаг 4. Feature: UI-модель и ErrorUiMapper

Domain `Profile` может быть огромным (у нас так и есть: лояльность, подписки, CRM). Экран «показать ФИО и контакты» не должен тащить всё это в Text.

```kotlin
@Immutable
internal data class ProfileUiModel(
    val fullName: String,
    val phone: String,
    val email: String,
)
```

Маппер в `feature/profile/presentation/mapper/`:

```kotlin
@Singleton
internal class ProfileUiMapper @Inject constructor() {
    fun map(profile: Profile): ProfileUiModel = ProfileUiModel(
        fullName = listOfNotNull(profile.givenName, profile.lastName)
            .joinToString(separator = " ")
            .ifBlank { "" },
        phone = profile.phone.orEmpty(),
        email = profile.defaultEmail.orEmpty(),
    )
}
```

Ошибки — в человеческую строку из `strings.xml`:

```kotlin
@Singleton
internal class ErrorUiMapper @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    operator fun invoke(error: BaseError): String = when (error) {
        is ThrowableError ->
            error.throwable.message
                ?: context.getString(R.string.profile_load_error)
        else -> context.getString(R.string.profile_load_error)
    }
}
```

Эталон: `feature/product-details/.../mapper/ErrorUiMapper.kt`.

В живом MyData маппер другой: `MyDataStateMapper` кладёт данные в **форму** (`MyDataFormSnapshot`), потому что экран редактируемый. Для «просто показать» хватает `ProfileUiModel`.

---

### Шаг 5. MVI-контракт

Пакет: `feature/profile/presentation/mvi/{intent,action,state,effect,reducer}`

**State**

```kotlin
@Immutable
internal data class ProfileState(
    val status: StatusState<ProfileUiModel> = StatusState.Idle,
    val profile: ProfileUiModel? = null,
    val isErrorAlertVisible: Boolean = false,
    val errorMessage: String = "",
) : MviState
```

**Intent** — язык пользователя, префикс `On*`:

```kotlin
@Stable
internal sealed interface ProfileIntent : MviIntent {
    data object OnRetryClick : ProfileIntent
    data object OnBackClick : ProfileIntent
    data object OnHideErrorAlert : ProfileIntent
}
```

Загрузка при старте **не обязана** быть Intent: её можно вызвать из `init` ViewModel (`delegate.load()`), как в MyData и ProductDetails.

**Action**

```kotlin
@Stable
internal sealed interface ProfileAction : MviAction {
    data object SetLoading : ProfileAction
    data class SetSuccess(val profile: ProfileUiModel) : ProfileAction
    data class SetError(val message: String) : ProfileAction
    data object HideErrorAlert : ProfileAction
}
```

**Effect**

```kotlin
@Stable
internal sealed interface ProfileEffect : MviEffect {
    data object NavigateBack : ProfileEffect
}
```

Не плоди Effect, который никто не эмитит. Не используй сырой `MviEffect` — только feature-тип.

**Reducer**

```kotlin
@Singleton
internal class ProfileReducer @Inject constructor() : Reducer<ProfileAction, ProfileState> {

    override fun invoke(action: ProfileAction, state: ProfileState): ProfileState =
        when (action) {
            is ProfileAction.SetLoading -> onSetLoading(state)
            is ProfileAction.SetSuccess -> onSetSuccess(action, state)
            is ProfileAction.SetError -> onSetError(action, state)
            is ProfileAction.HideErrorAlert -> onHideErrorAlert(state)
        }

    private fun onSetLoading(state: ProfileState): ProfileState =
        state.copy(
            status = StatusState.Loading,
            isErrorAlertVisible = false,
        )

    private fun onSetSuccess(
        action: ProfileAction.SetSuccess,
        state: ProfileState,
    ): ProfileState = state.copy(
        status = StatusState.Success(action.profile),
        profile = action.profile,
        isErrorAlertVisible = false,
        errorMessage = "",
    )

    private fun onSetError(
        action: ProfileAction.SetError,
        state: ProfileState,
    ): ProfileState = state.copy(
        status = StatusState.Error(action.message),
        isErrorAlertVisible = true,
        errorMessage = action.message,
    )

    private fun onHideErrorAlert(state: ProfileState): ProfileState =
        state.copy(isErrorAlertVisible = false)
}
```

Живые файлы (сложнее, но та же схема):

- `feature/profile/.../mvi/state/MyDataState.kt`
- `feature/profile/.../mvi/intent/MyDataIntent.kt`
- `feature/profile/.../mvi/action/MyDataAction.kt`
- `feature/profile/.../mvi/effect/MyDataEffect.kt`
- `feature/profile/.../mvi/reducer/MyDataReducer.kt`

---

### Шаг 6. IntentDelegate

```kotlin
internal class ProfileIntentDelegate @Inject constructor(
    private val getAuthTokenUseCase: GetAuthTokenUseCase,
    private val fetchProfileUseCase: FetchProfileUseCase,
    private val profileUiMapper: ProfileUiMapper,
    private val errorUiMapper: ErrorUiMapper,
) : IntentDelegate<ProfileAction, ProfileEffect>() {

    fun load() {
        launchRequest(
            key = REQUEST_KEY_LOAD,
            strategy = RequestStrategy.CANCEL_PREVIOUS,
        ) {
            val accessToken = getAuthTokenUseCase().orEmpty()
            if (accessToken.isBlank()) {
                onAction(
                    ProfileAction.SetError(
                        message = errorUiMapper(ThrowableError(IllegalStateException("Missing access token"))),
                    ),
                )
                return@launchRequest
            }

            fetchProfileUseCase(FetchProfileParams(accessToken = accessToken))
                .collectEither(
                    onStart = { onAction(ProfileAction.SetLoading) },
                    onLeft = { error ->
                        val message = errorUiMapper(error)
                        onAction(ProfileAction.SetError(message = message))
                    },
                    onRight = { profile ->
                        val uiModel = profileUiMapper.map(profile)
                        onAction(ProfileAction.SetSuccess(profile = uiModel))
                    },
                )
        }
    }

    fun onBackClick() {
        onEffect(ProfileEffect.NavigateBack)
    }

    fun hideErrorAlert() {
        onAction(ProfileAction.HideErrorAlert)
    }

    private companion object {
        const val REQUEST_KEY_LOAD = "load_profile"
    }
}
```

Обратить внимание:

- Маппинг **до** `onAction`, в локальный `val uiModel`. Не пиши `onAction(SetSuccess(mapper.map(profile)))` многострочным комбайном без `val`.
- Токен берётся через use case (`GetAuthTokenUseCase`), а не из SharedPreferences в фиче.
- Retry — это снова `load()` с `CANCEL_PREVIOUS`.

Живой код: `feature/profile/.../my_data/delegates/MyDataIntentDelegate.kt`  
Там `load()` → `fetchProfile()` → `FetchProfileUseCase` → `collectEither`. Плюс logout, update, info page — поэтому логика уже расползлась; для большого экрана выноси хелперы в `delegates/helpers/`.

---

### Шаг 7. ViewModel

```kotlin
@HiltViewModel
internal class ProfileViewModel @Inject constructor(
    delegate: ProfileIntentDelegate,
    reducer: ProfileReducer,
) : MviViewModel<
    ProfileState,
    ProfileAction,
    ProfileIntent,
    ProfileEffect,
    ProfileIntentDelegate,
>(
    initState = ProfileState(),
    reducer = reducer,
    delegate = delegate,
) {
    init {
        delegate.load()
    }

    override fun handleIntent(intent: ProfileIntent) {
        when (intent) {
            is ProfileIntent.OnRetryClick -> delegate.load()
            is ProfileIntent.OnBackClick -> delegate.onBackClick()
            is ProfileIntent.OnHideErrorAlert -> delegate.hideErrorAlert()
        }
    }
}
```

Всегда `MviViewModel`, не ручной `init/onCleared` у delegate.

Живые файлы:

- `feature/profile/.../my_data/MyDataViewModel.kt`
- `feature/product-details/.../ProductDetailsViewModel.kt` (аргументы роута через `SavedStateHandle`)

---

### Шаг 8. Compose: Screen + Content + EventHandlers

Два слоя:

1. **Stateful Screen** — `hiltViewModel()`, `viewState`, `ObserveAsEvents`, holder.
2. **Stateless Content** — `state` + колбэки, без ViewModel.

```kotlin
@Composable
internal fun ProfileScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state = viewModel.viewState
    val navigator = LocalNavigator.current

    ObserveAsEvents(viewModel.effect) { effect ->
        when (effect) {
            is ProfileEffect.NavigateBack -> navigator.navigateUp()
        }
    }

    val eventHandlers = remember(viewModel) {
        ProfileEventHandlers(
            onRetryClick = { viewModel.onIntent(ProfileIntent.OnRetryClick) },
            onBackClick = { viewModel.onIntent(ProfileIntent.OnBackClick) },
            onHideErrorAlert = { viewModel.onIntent(ProfileIntent.OnHideErrorAlert) },
        )
    }

    ProfileContent(
        state = state,
        onRetryClick = eventHandlers.onRetryClick,
        onBackClick = eventHandlers.onBackClick,
        onHideErrorAlert = eventHandlers.onHideErrorAlert,
    )
}

@Immutable
private data class ProfileEventHandlers(
    val onRetryClick: () -> Unit,
    val onBackClick: () -> Unit,
    val onHideErrorAlert: () -> Unit,
)

@Composable
private fun ProfileContent(
    state: ProfileState,
    onRetryClick: () -> Unit,
    onBackClick: () -> Unit,
    onHideErrorAlert: () -> Unit,
) {
    AuchanScaffold(
        topBar = {
            AuchanSimpleToolbar(
                title = stringResource(R.string.profile_title),
                onBackClick = onBackClick,
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            when (val status = state.status) {
                is StatusState.Loading, StatusState.Idle -> AuchanLoaderFullScreen()
                is StatusState.Success -> ProfileSuccessBody(profile = state.profile)
                is StatusState.Error -> ProfileErrorBody(
                    message = status.message,
                    onRetryClick = onRetryClick,
                )
            }

            AuchanAlertsHolder(
                modifier = Modifier.padding(top = Size.dp16),
            ) {
                alert(
                    id = "profile_load_error",
                    type = AuchanAlertType.BAN,
                    visible = state.isErrorAlertVisible,
                    message = state.errorMessage,
                    onHide = onHideErrorAlert,
                )
            }
        }
    }
}
```

Важные детали UI:

- `viewModel.viewState`, **не** `collectAsState()`.
- Алерт — sibling контента, не отдельный root-Box «только ради Dialog».
- Не `.align(Alignment.TopCenter)` на `AuchanAlertsHolder`.
- Тексты — `stringResource`. Preview-строки в `@Preview` можно оставить хардкодом.
- Компоненты — из `:ui:design-system` / `:ui:components`, не изобретай свой Scaffold.

Живые файлы:

- `feature/profile/.../my_data/compose/Content.kt`
- `feature/profile/.../compose/Content.kt` (меню профиля + навигация через Effect)
- `feature/profile/.../my_data/compose/components/MyDataScreenContent.kt`

---

### Шаг 9. Навигация

Три места:

1. Константа пути: `navigation/.../NavRoutes.kt` → `const val MY_DATA = "myData"`
2. Типизированный роут: `ProfileRoutes.MyData = StaticRoute(NavRoutes.MY_DATA)`
3. Граф фичи: `feature/profile/navigation/ProfileNavGraph.kt`

```kotlin
fun NavGraphBuilder.buildProfileGraph() {
    navigation(
        startDestination = ScreenRoutes.Profile.route,
        route = TabRoutes.Profile.route,
    ) {
        composable(ScreenRoutes.Profile.route) { ProfileScreen() }
        composable(ProfileRoutes.MyData.route) { MyDataScreen() }
    }
}
```

Граф подключается в `app/.../BottomNavigationGraphBuilder.kt`.

Переход с меню:

- UI → `OnNavigateToMyData`
- Delegate → `onEffect(ProfileEffect.NavigateToMyData)`
- `ObserveAsEvents` → `navigator.navigate(ProfileRoutes.MyData.route)`

**Не** пиши `navigator.navigate` внутри EventHandlers.

Публичный вход экрана часто тонкий:

```kotlin
@Composable
fun MyDataScreen() {
    InternalMyDataScreen()
}
```

Живые файлы:

- `navigation/src/main/java/ru/auchan/droid/navigation/routes/ProfileRoutes.kt`
- `navigation/src/main/java/ru/auchan/droid/navigation/routes/NavRoutes.kt`
- `feature/profile/navigation/ProfileNavGraph.kt`
- `app/src/main/java/ru/auchan/droid/navigation/BottomNavigationGraphBuilder.kt`

---

### Шаг 10. Строки и ресурсы

В `feature/profile/src/main/res/values/strings.xml`:

```xml
<string name="profile_title">Профиль</string>
<string name="profile_load_error">Не удалось загрузить профиль</string>
<string name="profile_retry">Повторить</string>
```

Не клади user-facing текст в State/Effect/UiModel, если это не данные с бэка (имя пользователя — данные; «Ошибка загрузки» — ресурс).

---

## 9. Runtime: что происходит, когда пользователь открывает экран

Читай это как фильм. Каждый кадр — слой.

```
1. Пользователь на табе Профиль нажимает «Мои данные»
2. ProfileEventsHolder.onMyDataClick
3. viewModel.onIntent(ProfileIntent.OnNavigateToMyData)
4. ProfileIntentDelegate эмитит Effect.NavigateToMyData
5. ObserveAsEvents ловит Effect
6. navigator.navigate(ProfileRoutes.MyData.route)
7. Compose создаёт MyDataScreen → hiltViewModel<MyDataViewModel>()
8. Hilt собирает цепочку:
      MyDataViewModel
        → MyDataIntentDelegate (FetchProfileUseCase, GetAuthTokenUseCase, mapper)
        → MyDataReducer
9. init { delegate.load() }
10. launchRequest("load", CANCEL_PREVIOUS)
11. onAction(SetLoading) → Reducer → State.status = Loading → UI показывает лоадер
12. getAuthTokenUseCase()
13. fetchProfileUseCase(FetchProfileParams(token))
14. FetchProfileUseCaseImpl → ProfileRepository.fetchProfile
15. ProfileRepositoryImpl:
        buildUrl("ecom/cmd/profile")
        safeApiCall { ProfileApiService.getProfile(...) }
        ProfileResponseHandler + AuthMapper.toProfile
        emit(Either.Right(Profile))  или Left
16. collectEither в Delegate:
        Left  → ErrorUiMapper / сообщение → SetError → UI error/alert
        Right → mapper (форма или UiModel) → SetSuccess → UI рисует данные
```

Если пользователь быстро ушёл с экрана, `MviViewModel` отменит tracked jobs. Повторный `load()` с тем же key отменит предыдущий запрос.

Для **save** в живом MyData стратегия другая: `IGNORE_IF_RUNNING`, чтобы двойной тап не слал два PUT.

---

## 10. Карта файлов реального профиля

Открой в IDE в этом порядке — увидишь тот же цикл, не учебный:

| Слой | Путь |
|------|------|
| API | `core/network/.../api/ProfileApiService.kt` |
| DTO | `core/network/.../model/profile/ProfileResponseDto.kt` |
| Repository impl | `data/.../repository/profile/ProfileRepositoryImpl.kt` |
| DTO→domain | `data/.../mapper/AuthMapper.kt` |
| Domain model | `domain/profile/.../model/Profile.kt` |
| Repository API | `domain/profile/.../repository/ProfileRepository.kt` |
| Use case | `domain/profile/.../layers/domain/api/FetchProfileUseCase.kt` |
| Feature mapper | `feature/profile/.../mapper/MyDataStateMapper.kt` |
| Delegate | `feature/profile/.../my_data/delegates/MyDataIntentDelegate.kt` |
| ViewModel | `feature/profile/.../my_data/MyDataViewModel.kt` |
| Reducer | `feature/profile/.../mvi/reducer/MyDataReducer.kt` |
| UI | `feature/profile/.../my_data/compose/Content.kt` |
| Nav | `feature/profile/navigation/ProfileNavGraph.kt` |

Эталон «как заводить новую пару модулей»: `domain/product-details` + `feature/product-details`.  
Эталон загрузки с helper: `ProductDetailsLoadHelper`.

---

## 11. Частые ошибки ученика (и как ментор их ловит)

| Делаешь так | Почему плохо | Делай так |
|-------------|--------------|-----------|
| Retrofit в feature | Слой UI знает HTTP | Только domain use case |
| `ProfileDto` в State | UI зависит от JSON-контракта | `ProfileUiModel` |
| `Text(profile.givenName + " " + profile.lastName)` | Маппинг в Compose | Mapper до Action |
| `scope.launch` в Delegate | Утечки, нет дедупа | `launchRequest` |
| `visible = state.status is Error` | Алерт не закрывается отдельно | boolean-флаг |
| `navigator.navigate` в onClick | Навигация в обход MVI | Effect + ObserveAsEvents |
| `state.copy` в `when` Reducer | Нарушение конвенции | private `on*` |
| Хардкод `"Ошибка"` | MR сразу красный | `strings.xml` |
| `16.dp` | Разъедется дизайн-система | `Size.dp16` |
| Новый модуль `get-profile` | Имя-операция | `profile` |
| Use case в чужом `domain:auth` | Второй экран не переиспользует | свой `domain:profile` |
| `collectAsState()` | Двойная подписка, не наш API | `viewModel.viewState` |

---

## 12. Мини-чеклист перед тем, как сказать «готово»

- [ ] `:domain:profile` + `:feature:profile` в `settings.gradle.kts`
- [ ] API в `:core:network`, impl в `:data`, binds в `NetworkModule` / `DataModule` / `ProfileDomainModule`
- [ ] Use case возвращает `FlowBaseErrorWrapper`
- [ ] DTO→domain только в `data/mapper` (или handler, который зовёт mapper)
- [ ] Domain→UI только в `feature/.../mapper`
- [ ] `MviViewModel` + `IntentDelegate` + Reducer с `on*`
- [ ] `launchRequest` + named key
- [ ] `collectEither` с `onLeft` и `onRight`
- [ ] EventHandlers только шлют Intent
- [ ] Навигация через Effect
- [ ] Алерт — отдельный флаг + `AuchanAlertsHolder`
- [ ] Строки в xml, отступы `Size`
- [ ] Классы фичи `internal`, nav-вход публичный
- [ ] Нет unused imports / мёртвых Effect
- [ ] Сверка с `docs/rules_project/MR_REVIEW_CHECKLIST.md`

---

## 13. Что читать дальше, когда скелет понятен

1. Форма и submit из State, а не payload из UI — живой `MyDataIntentDelegate.saveProfile(state)`.
2. BottomSheet через Effect — `MyDataEffect.ShowInfoPageBottomSheet`.
3. Decomposition — `delegates/helpers/` в product-details и my-orders.
4. Пагинация — `docs/pagination/PAGING_GUIDE.md`.
5. Deep links — `docs/navigation/deeplinks/DEEPLINKS.md`.
6. Сессия пользователя — `docs/user-session/USER_SESSION.md`.

---

Если коротко одной фразой: **сеть отдаёт DTO, data превращает их в domain, use case отдаёт Either, delegate мапит в UI-модель и шлёт Action, reducer обновляет State, Compose тупо рисует, а навигация уезжает Effect’ом.** Всё остальное в этом проекте — вариации этой ленты.
