# Preserve DriveDeck entry points, services, and metadata
-keep class com.example.media.HeadUnitNotificationListenerService { *; }
-keep class com.example.system.BootCompletedReceiver { *; }
-keep class com.example.MainActivity { *; }
-keep class com.example.BuildConfig { *; }

# Preserve Poweramp API constants and helper contract
-keep class com.example.media.PowerampApiHelper { *; }

# Preserve Android DataStore & Coroutines reflection metadata
-keepclassmembers class * extends java.lang.Enum {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve line numbers for readable crash reports without retaining file paths
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
