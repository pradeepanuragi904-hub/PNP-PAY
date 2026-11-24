package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CurrencyType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pnpDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "pnp_pay_prefs")

data class FrontendPreferences(
  val preferredCurrency: CurrencyType = CurrencyType.INR,
  val preferredScoreTier: String = "Preview Tier A (1 pt = ₹1.00 Preview)",
)

class PnpPreferencesRepository(private val context: Context) {

  private object Keys {
    val PREFERRED_CURRENCY = stringPreferencesKey("preferred_currency")
    val PREFERRED_SCORE_TIER = stringPreferencesKey("preferred_score_tier")
  }

  val preferencesFlow: Flow<FrontendPreferences> =
    context.pnpDataStore.data.map { prefs ->
      val currencyStr = prefs[Keys.PREFERRED_CURRENCY] ?: CurrencyType.INR.name
      val currency =
        runCatching { CurrencyType.valueOf(currencyStr) }.getOrDefault(CurrencyType.INR)
      val tier =
        prefs[Keys.PREFERRED_SCORE_TIER] ?: "Preview Tier A (1 pt = ₹1.00 Preview)"
      FrontendPreferences(preferredCurrency = currency, preferredScoreTier = tier)
    }

  suspend fun savePreferredCurrency(currency: CurrencyType) {
    context.pnpDataStore.edit { prefs -> prefs[Keys.PREFERRED_CURRENCY] = currency.name }
  }

  suspend fun savePreferredScoreTier(tier: String) {
    context.pnpDataStore.edit { prefs -> prefs[Keys.PREFERRED_SCORE_TIER] = tier }
  }
}
