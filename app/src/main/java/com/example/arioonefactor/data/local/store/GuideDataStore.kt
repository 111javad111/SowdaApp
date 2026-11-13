package com.example.arioonefactor.utils

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.example.arioonefactor.ui.screans.dataStore
import com.example.arioonefactor.utils.guide.AppGuide
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GuideDataStore(private val context: Context) {

    companion object {
        // ⭐ همان کلیدهای AppGuide — تکرار نکن، ارجاع بده
        const val GUIDE_DASHBOARD = AppGuide.DASHBOARD
        const val GUIDE_INVOICE   = AppGuide.INVOICE
        const val GUIDE_CUSTOMERS = AppGuide.CUSTOMERS
        const val GUIDE_PRODUCTS  = AppGuide.PRODUCTS
        const val GUIDE_LEDGER    = AppGuide.LEDGER
        const val GUIDE_RECEIPTS  = AppGuide.RECEIPTS
        const val GUIDE_PRINT     = AppGuide.PRINT
        const val GUIDE_CHART     = AppGuide.CHART
        const val GUIDE_SETTING   = AppGuide.SETTING
    }

    /** true یعنی «هنوز نشان داده نشده» → باید نمایش بدهیم */
    fun getGuideState(key: String): Flow<Boolean> =
        context.dataStore.data.map { prefs ->
            !(prefs[booleanPreferencesKey(key)] ?: false)
        }

    suspend fun setGuideShown(key: String) {
        context.dataStore.edit { it[booleanPreferencesKey(key)] = true }
    }

    /** ⭐ برای دکمهٔ «نمایش دوباره» در صفحهٔ راهنما */
    suspend fun resetAllGuides() {
        context.dataStore.edit { prefs ->
            AppGuide.topics.forEach { prefs.remove(booleanPreferencesKey(it.key)) }
        }
    }
}