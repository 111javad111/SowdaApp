package com.example.arioonefactor.data.local.store


import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.map
import javax.inject.Inject

val Context.themeDataStore by preferencesDataStore(name = "theme_prefs")

class ThemePreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {


    private val themeKey = stringPreferencesKey("app_theme")

    val themeFlow = context.themeDataStore.data.map { preferences ->
        AppThemeType.valueOf(
            preferences[themeKey] ?: AppThemeType.BLUE.name
        )
    }

    suspend fun setTheme(theme: AppThemeType) {
        context.themeDataStore.edit { prefs ->
            prefs[themeKey] = theme.name
        }
    }
}
