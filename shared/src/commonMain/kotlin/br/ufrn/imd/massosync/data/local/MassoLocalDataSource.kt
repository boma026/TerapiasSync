package br.ufrn.imd.massosync.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import br.ufrn.imd.massosync.data.dto.CachePayloadDto
import br.ufrn.imd.massosync.data.dto.ClienteDto
import br.ufrn.imd.massosync.data.dto.SessaoDto
import br.ufrn.imd.massosync.obterCaminhoPersistencia
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import okio.Path.Companion.toPath

interface MassoLocalDataSource {
    suspend fun lerCache(): CachePayloadDto?
    suspend fun salvarCache(clientes: List<ClienteDto>, sessoes: List<SessaoDto>)
}

class DataStoreMassoLocalDataSource(
    private val dataStore: DataStore<Preferences>,
    private val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
) : MassoLocalDataSource {

    override suspend fun lerCache(): CachePayloadDto? {
        return try {
            val prefs = dataStore.data.first()
            val raw = prefs[CHAVE_CACHE_JSON] ?: return null
            json.decodeFromString<CachePayloadDto>(raw)
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun salvarCache(clientes: List<ClienteDto>, sessoes: List<SessaoDto>) {
        val payload = CachePayloadDto(clientes = clientes, sessoes = sessoes)
        val raw = json.encodeToString(CachePayloadDto.serializer(), payload)
        dataStore.edit { prefs ->
            prefs[CHAVE_CACHE_JSON] = raw
        }
    }

    companion object {
        private val CHAVE_CACHE_JSON = stringPreferencesKey("massosync_cache_json")

        fun criarDataStorePadrao(caminhoArquivo: String = obterCaminhoPersistencia()): DataStore<Preferences> {
            return PreferenceDataStoreFactory.createWithPath(
                produceFile = { caminhoArquivo.toPath() }
            )
        }
    }
}
