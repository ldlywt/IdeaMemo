package com.ldlywt.note.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.ldlywt.note.App
import java.util.Locale

object LanguageUtils {

    fun setLanguage(context: Context, locale: Locale) {
        // 同步 JVM 默认 Locale，让 Locale.getDefault() 的日期/星期格式化也跟随
        App.syncDefaultLocale(locale)
        val localeList = LocaleListCompat.create(locale)
        AppCompatDelegate.setApplicationLocales(localeList)
    }

    fun getAppLocale(context: Context): Locale {
        return AppCompatDelegate.getApplicationLocales()[0] ?: Locale.getDefault()
    }
}
