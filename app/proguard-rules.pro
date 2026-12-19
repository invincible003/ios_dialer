-optimizationpasses 5
-allowaccessmodification
-repackageclasses 'l'
-overloadaggressively
-useuniqueclassmembernames

# Strip debug & verbose logging in release
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int i(...);
    public static int w(...);
    public static int d(...);
}

# Keep Android manifest components & Telecom entrypoints
-keep class com.invincible.liquidphone.DialerActivity { *; }
-keep class com.invincible.liquidphone.OnboardingActivity { *; }
-keep class com.invincible.liquidphone.InCallActivity { *; }
-keep class com.invincible.liquidphone.telecom.LiquidInCallService { *; }
-keep class com.invincible.liquidphone.telecom.CallActionReceiver { *; }

# Keep Kotlin coroutines volatile field updaters cleanly
-keepclassmembernames class kotlinx.coroutines.** {
    volatile <fields>;
}
