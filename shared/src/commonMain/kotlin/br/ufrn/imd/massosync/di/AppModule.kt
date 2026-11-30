package br.ufrn.imd.massosync.di

import br.ufrn.imd.massosync.data.local.DataStoreMassoLocalDataSource
import br.ufrn.imd.massosync.data.local.MassoLocalDataSource
import br.ufrn.imd.massosync.data.remote.InMemoryMassoRemoteDataSource
import br.ufrn.imd.massosync.data.remote.KtorMassoRemoteDataSource
import br.ufrn.imd.massosync.data.remote.MassoRemoteDataSource
import br.ufrn.imd.massosync.data.remote.criarHttpClientPadrao
import br.ufrn.imd.massosync.data.repository.MassoRepositoryImpl
import br.ufrn.imd.massosync.domain.repository.MassoRepository
import br.ufrn.imd.massosync.obterUrlBaseBackend
import br.ufrn.imd.massosync.presentation.viewmodel.DetalheClienteViewModel
import br.ufrn.imd.massosync.presentation.viewmodel.MassoViewModel
import kotlinx.coroutines.runBlocking
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

fun criarModuloApp(
    usarApiMemoria: Boolean = obterUrlBaseBackend().equals("memoria", ignoreCase = true),
    localDataSourceOverride: MassoLocalDataSource? = null
): Module = module {
    single { criarHttpClientPadrao() }

    single<MassoRemoteDataSource> {
        if (usarApiMemoria) {
            InMemoryMassoRemoteDataSource()
        } else {
            KtorMassoRemoteDataSource(httpClient = get())
        }
    }

    single<MassoLocalDataSource> {
        if (localDataSourceOverride != null) {
            localDataSourceOverride
        } else {
            val dataStore = DataStoreMassoLocalDataSource.criarDataStorePadrao()
            val local = DataStoreMassoLocalDataSource(dataStore)
            runBlocking {
                if (local.lerCache() == null) {
                    local.salvarCache(
                        clientes = InMemoryMassoRemoteDataSource.clientesPadrao(),
                        sessoes = InMemoryMassoRemoteDataSource.sessoesPadrao()
                    )
                }
            }
            local
        }
    }

    single<MassoRepository> {
        MassoRepositoryImpl(
            remoteDataSource = get(),
            localDataSource = get()
        )
    }

    viewModel { MassoViewModel(repository = get()) }
    viewModel { params ->
        DetalheClienteViewModel(
            repository = get(),
            clienteIdInicial = params.getOrNull() ?: ""
        )
    }
}
