package westgerani.kestgmrany.sugarandsalt.utils

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList

fun applyAppLanguage(context: Context, language: Int) {
    val manager = context.getSystemService(LocaleManager::class.java) ?: return
    val locales = when (language) {
        1 -> LocaleList.forLanguageTags("zh-CN")
        2 -> LocaleList.forLanguageTags("en")
        else -> LocaleList.getEmptyLocaleList()
    }
    if (manager.applicationLocales.toLanguageTags() != locales.toLanguageTags()) {
        manager.applicationLocales = locales
    }
}
