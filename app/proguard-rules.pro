# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# ==========================================
# 1. Android & Compose Base Rules
# ==========================================
-keep class androidx.lifecycle.** { *; }
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# ==========================================
# 2. Kotlin Coroutines
# ==========================================
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}

# ==========================================
# 3. Hilt / Dagger (Dependency Injection)
# ==========================================
-keep class dagger.hilt.** { *; }
-keep @dagger.hilt.android.components.** class * { *; }
-keepclassmembers,allowobfuscation class * {
    @dagger.Provides *;
    @dagger.Binds *;
    @javax.inject.Inject *;
}

# ==========================================
# 4. Room Database
# ==========================================
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keepclassmembers class * {
    @androidx.room.Query *;
    @androidx.room.Insert *;
    @androidx.room.Update *;
    @androidx.room.Delete *;
}

# ==========================================
# 5. WorkManager
# ==========================================
-keep class * extends androidx.work.Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# ==========================================
# 6. Coil (Image Loading)
# ==========================================
-keep class coil.** { *; }
-dontwarn coil.**
-dontwarn okio.**

# ==========================================
# 7. Data Models (بسیار مهم)
# ==========================================
# اگر داده‌ها را از API دریافت می‌کنید یا در دیتابیس ذخیره می‌کنید، نام متغیرها نباید تغییر کند.
# پیشنهاد اول: استفاده از انوتیشن @Keep در بالای کلاس‌های دیتا (Data Classes)
# پیشنهاد دوم: خارج کردن کل پکیج مدل‌ها از فرآیند مبهم‌سازی (Obfuscation) مانند خط زیر:
-keep class com.example.arioonefactor.data.model.** { *; }



# ==========================================
# 8. Logback Rules (برای sohagroup/persiancalendar)
# ==========================================
# کتابخونه sohagroup/persiancalendar از logback استفاده می‌کنه
# که وابستگی‌هایی به javax.servlet, groovy, javax.management داره
# که در اندروید وجود ندارن. با dontwarn به R8 می‌گیم نادیده بگیره.

-keep class ch.qos.logback.** { *; }
-keep class org.slf4j.** { *; }

-dontwarn ch.qos.logback.**
-dontwarn org.slf4j.**
-dontwarn groovy.lang.**
-dontwarn javax.servlet.**
-dontwarn javax.management.**
-dontwarn javax.naming.**
-dontwarn org.codehaus.groovy.**
-dontwarn org.codehaus.janino.**
-dontwarn sun.reflect.**

# نگه‌داشتن کلاس‌های ICU (که persiancalendar ازش استفاده می‌کنه)
-keep class com.ibm.icu.** { *; }
-dontwarn com.ibm.icu.**

# نگه‌داشتن کلاس‌های خود persiancalendar
-keep class org.sohagroup.persiancalendar.** { *; }
-dontwarn org.sohagroup.persiancalendar.**