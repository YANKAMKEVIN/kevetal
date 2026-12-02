package dev.kevin.kevetal.di

import dev.kevin.kevetal.data.repository.ProgressRepositoryImpl
import dev.kevin.kevetal.data.time.SystemCalendar
import dev.kevin.kevetal.domain.repository.Calendar
import dev.kevin.kevetal.domain.repository.ProgressRepository
import dev.kevin.kevetal.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevetal.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevetal.domain.usecase.RecordWinUseCase
import dev.kevin.kevetal.domain.usecase.ResetProgressUseCase
import dev.kevin.kevetal.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevetal.domain.usecase.SaveRunUseCase
import dev.kevin.kevetal.domain.usecase.TodayUseCase
import dev.kevin.kevetal.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevetal.game.GameDeps
import dev.kevin.kevetal.game.GameMode
import dev.kevin.kevetal.presentation.AppConfig
import dev.kevin.kevetal.presentation.AppController
import dev.kevin.kevetal.presentation.GameClock
import dev.kevin.kevetal.presentation.album.AlbumViewModel
import dev.kevin.kevetal.presentation.feedback.GameFeedback
import dev.kevin.kevetal.presentation.game.GameViewModel
import dev.kevin.kevetal.presentation.home.HomeViewModel
import dev.kevin.kevetal.presentation.navigation.AppNavigator
import dev.kevin.kevetal.presentation.settings.SettingsViewModel
import dev.kevin.kevetal.scene.Timing
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.ui.PlatformServices
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/** Services du système fournis par la plateforme (stockage, vibrations, sons) et réglages de lancement. */
fun platformModule(
    services: PlatformServices,
    config: AppConfig,
): Module =
    module {
        single { services }
        single { services.store }
        single { LanguagePreference(services.store) }
        single { services.haptics }
        single { services.sounds }
        single { config }
    }

val dataModule: Module =
    module {
        single<ProgressRepository> { ProgressRepositoryImpl(get()) }
        single<Calendar> { SystemCalendar() }
    }

val domainModule: Module =
    module {
        factory { ObserveProgressUseCase(get()) }
        factory { SaveRunUseCase(get()) }
        factory { SaveDailyRunUseCase(get()) }
        factory { RecordWinUseCase(get()) }
        factory { RecordDailyWinUseCase(get()) }
        factory { UpdateSettingsUseCase(get()) }
        factory { ResetProgressUseCase(get()) }
        factory { TodayUseCase(get()) }
    }

val presentationModule: Module =
    module {
        single { AppNavigator() }
        single { GameClock() }
        single {
            val progress = get<ObserveProgressUseCase>()
            GameFeedback(get(), get()) { progress().value.settings }
        }
        single { AppController(get(), get(), get()) }
        factory {
            val clock = get<GameClock>()
            GameDeps(
                observeProgress = get(),
                saveRun = get(),
                saveDailyRun = get(),
                recordWin = get(),
                recordDailyWin = get(),
                feedback = get<GameFeedback>(),
                timing = if (get<AppConfig>().fast) Timing.INSTANT else Timing(),
                clock = clock::now,
                solver = Dispatchers.Default,
            )
        }
        viewModel { HomeViewModel(get(), get(), get(), get()) }
        viewModel { SettingsViewModel(get(), get(), get(), get(), get()) }
        viewModel { AlbumViewModel(get(), get()) }
        viewModel { (mode: GameMode) -> GameViewModel(mode, get(), get(), get(), get()) }
    }

/** Tous les modules de l'appli. */
fun appModules(
    services: PlatformServices,
    config: AppConfig,
): List<Module> = listOf(platformModule(services, config), dataModule, domainModule, presentationModule)
