-keep class com.doom.android.** { *; }
-keepclassmembers class com.doom.android.DoomEngine {
    native <methods>;
    public static <methods>;
}
