package jp.hotdrop.hospim.repository.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.Reusable
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.flow.firstOrNull

@Reusable
class LocalDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

    suspend fun readLastDailyRecordSyncedAt(): Instant? {
        val preferences = context.dataStore.data.firstOrNull() ?: return null
        val stored = preferences[KEY_LAST_DAILY_RECORD_SYNCED_AT] ?: return null
        return runCatching { Instant.parse(stored) }.getOrNull()
    }

    suspend fun updateLastDailyRecordSyncedAt(updatedAt: Instant) {
        context.dataStore.edit { preferences ->
            preferences[KEY_LAST_DAILY_RECORD_SYNCED_AT] = updatedAt.toString()
        }
    }

    private companion object {
        val KEY_LAST_DAILY_RECORD_SYNCED_AT = stringPreferencesKey("last_daily_record_synced_at")
    }
}
