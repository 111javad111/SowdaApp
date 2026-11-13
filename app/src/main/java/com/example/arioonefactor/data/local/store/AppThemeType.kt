package com.example.arioonefactor.data.local.store

enum class AppThemeType {
//    CARAMEL,
//    PURPLE,
//    GREEN,

    BLUE,
    GRAY,
    DARK
}


val AppThemeType.displayNameFa: String
    get() = when (this) {
//        AppThemeType.CARAMEL -> "پوسته کارامل"
//        AppThemeType.PURPLE -> "پوسته بنفش"
//        AppThemeType.GREEN -> "پوسته سبز"
        AppThemeType.BLUE -> "پوسته آبی"
        AppThemeType.GRAY -> "پوسته خاکستری"
        AppThemeType.DARK -> "پوسته دارک"
    }
