package br.ufrn.imd.massosync.di

import br.ufrn.imd.massosync.data.remote.MassoRemoteDataSource
import br.ufrn.imd.massosync.domain.repository.MassoRepository
import br.ufrn.imd.massosync.fakes.FakeMassoLocalDataSource
import br.ufrn.imd.massosync.presentation.viewmodel.DetalheClienteViewModel
import br.ufrn.imd.massosync.presentation.viewmodel.MassoViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.context.stopKoin
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertNotNull

@OptIn(ExperimentalCoroutinesApi::class)
class AppModuleTest {

    @AfterTest
    fun tearDown() {
        stopKoin()
        Dispatchers.resetMain()
    }

    @Test
    fun `deve montar o modulo Koin e resolver repositorio e viewmodels com sucesso`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val koinApp = koinApplication {
            modules(
                criarModuloApp(
                    usarApiMemoria = true,
                    localDataSourceOverride = FakeMassoLocalDataSource()
                )
            )
        }

        val remote = koinApp.koin.get<MassoRemoteDataSource>()
        val repository = koinApp.koin.get<MassoRepository>()
        val massoViewModel = koinApp.koin.get<MassoViewModel>()
        val detalheViewModel = koinApp.koin.get<DetalheClienteViewModel> { parametersOf("1") }

        assertNotNull(remote)
        assertNotNull(repository)
        assertNotNull(massoViewModel)
        assertNotNull(detalheViewModel)
    }
}
