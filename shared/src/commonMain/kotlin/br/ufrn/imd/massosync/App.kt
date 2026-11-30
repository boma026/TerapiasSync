package br.ufrn.imd.massosync

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import br.ufrn.imd.massosync.di.criarModuloApp
import br.ufrn.imd.massosync.presentation.screens.AdaptiveAppScreen
import br.ufrn.imd.massosync.presentation.theme.MassoSyncTheme
import br.ufrn.imd.massosync.presentation.viewmodel.MassoViewModel
import org.koin.compose.KoinApplication
import org.koin.compose.viewmodel.koinViewModel

@Composable
@Preview
fun App(
    viewModel: MassoViewModel? = null
) {
    if (viewModel != null) {
        AppContent(viewModel = viewModel)
    } else {
        KoinApplication(application = {
            modules(criarModuloApp())
        }) {
            val koinVm: MassoViewModel = koinViewModel()
            AppContent(viewModel = koinVm)
        }
    }
}

@Composable
private fun AppContent(
    viewModel: MassoViewModel
) {
    MassoSyncTheme {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            color = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground
        ) {
            AdaptiveAppScreen(viewModel = viewModel)
        }
    }
}
