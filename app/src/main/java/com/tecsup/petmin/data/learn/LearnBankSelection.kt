package com.tecsup.petmin.data.learn

import android.content.Context
import com.tecsup.petmin.data.auth.AccountStorage

object LearnBankSelection {
    private const val SELECTION_KEY = "selected_question_bank_ids_v1"
    private const val KNOWN_KEY = "known_question_bank_ids_v1"

    private fun preferences(context: Context) = context.applicationContext.getSharedPreferences(
        "petmin_learn_banks_${AccountStorage.suffix(context)}",
        Context.MODE_PRIVATE
    )

    fun selectedPackageIds(context: Context): Set<Long>? {
        val prefs = preferences(context)
        if (!prefs.contains(SELECTION_KEY)) return null
        return prefs.getStringSet(SELECTION_KEY, emptySet()).orEmpty().mapNotNull(String::toLongOrNull)
            .filter { it > 0 }.toSet()
    }

    fun reconcile(context: Context, availablePackageIds: Set<Long>): Set<Long> {
        val prefs = preferences(context)
        val previouslyKnown = prefs.getStringSet(KNOWN_KEY, emptySet()).orEmpty()
            .mapNotNull(String::toLongOrNull).toSet()
        val savedSelection = prefs.getStringSet(SELECTION_KEY, null)?.mapNotNull(String::toLongOrNull)?.toSet()
        val selected = if (savedSelection == null) {
            availablePackageIds
        } else {
            (savedSelection intersect availablePackageIds) + (availablePackageIds - previouslyKnown)
        }
        prefs.edit()
            .putStringSet(SELECTION_KEY, selected.map(Long::toString).toSet())
            .putStringSet(KNOWN_KEY, availablePackageIds.map(Long::toString).toSet())
            .apply()
        return selected
    }

    fun save(context: Context, selectedPackageIds: Set<Long>, availablePackageIds: Set<Long>) {
        require(selectedPackageIds.all { it > 0 && it in availablePackageIds })
        val prefs = preferences(context)
        prefs.edit()
            .putStringSet(SELECTION_KEY, selectedPackageIds.map(Long::toString).toSet())
            .putStringSet(KNOWN_KEY, availablePackageIds.map(Long::toString).toSet())
            .apply()
    }
}
