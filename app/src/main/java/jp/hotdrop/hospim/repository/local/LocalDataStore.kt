package jp.hotdrop.hospim.repository.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore

class LocalDataStore(
    private val context: Context
) {
    // TODO 最後に取得した日付を保持する
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")
}