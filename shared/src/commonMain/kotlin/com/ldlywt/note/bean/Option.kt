package com.ldlywt.note.bean

data class Option(
    /**
     * ID of the option. Will be used as the saved value in [SharedPreferences].
     */
    val id: Int,
    /**
     * The drawable resource ID of the icon of the option to show in the preferences screen.
     */
    val icon: Int,
    /**
     * The string resource ID of the human readable description of the option to show in the
     * preferences screen.
     */
    val description: Int
)