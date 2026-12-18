-keep class com.amangamer.auraglass.BuildConfig { *; }
-keep class com.amangamer.auraglass.extensions.** { *; }
-keep class com.amangamer.auraglass.updater.** { *; }
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
