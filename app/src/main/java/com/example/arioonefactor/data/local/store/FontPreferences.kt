package com.example.arioonefactor.data.local.store


import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

private val Context.dataStore by preferencesDataStore("user_settings")

class FontPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val FONT_SCALE = floatPreferencesKey("font_scale")

    private val notificationEnabled = booleanPreferencesKey("notification_enabled")

    private val discount = booleanPreferencesKey("discount_enabled")
    private val tax = booleanPreferencesKey("tax_enabled")

    private val wage = booleanPreferencesKey("wage_enabled")

    // بالای کلاس، کنار بقیهٔ کلیدها
    private val paperWidth = intPreferencesKey("paper_width_dots")


    suspend fun setPaperWidth(dots: Int) {
        context.dataStore.edit {
            it[paperWidth] = dots
        }
    }

    val paperWidthFlow: Flow<Int> = context.dataStore.data.map {
        it[paperWidth] ?: 384   // پیش‌فرض ۵۸mm
    }

    val fontScale: Flow<Float> =
        context.dataStore.data.map { preferences ->
            preferences[FONT_SCALE] ?: 1f
        }

    suspend fun setNotificationEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[notificationEnabled] = enabled
        }
    }

    val notificationFlow = context.dataStore.data.map {
        it[notificationEnabled] ?: true
    }

    suspend fun setDiscountEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[discount] = enabled
        }
    }

    val discountFlow = context.dataStore.data.map {
        it[discount] ?: true
    }

    suspend fun setTaxEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[tax] = enabled
        }
    }


    val taxFlow = context.dataStore.data.map {
        it[tax] ?: false
    }

    suspend fun setWageEnabled(enabled: Boolean) {
        context.dataStore.edit {
            it[wage] = enabled
        }
    }


    val wageFlow = context.dataStore.data.map {
        it[wage] ?: false
    }

    suspend fun setFontScale(scale: Float) {
        context.dataStore.edit { preferences ->
            preferences[FONT_SCALE] = scale
        }
    }
}
