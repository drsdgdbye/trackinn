package pro.drsdgdbye.trackinn.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.settings.usecase.ObserveSettingsUseCase

class RootViewModel(
    observeSettings: ObserveSettingsUseCase
) : ViewModel() {
    val settings = observeSettings()

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                RootViewModel(
                    container.observeSettings
                )
            }
        }
    }
}
