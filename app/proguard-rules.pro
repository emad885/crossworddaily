# App-specific shrinker (R8) rules. Most libraries we use ship their own rules
# (Hilt, Room, WorkManager, Play Billing, Google Mobile Ads, kotlinx.serialization).

# Keep line numbers in crash reports (Play Console de-obfuscates them with the mapping file).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Puzzle JSON and the feed manifest are parsed with kotlinx.serialization; their
# generated serializers are kept by the library's rules, and the companion objects here
# keep them reachable for navigation routes (type-safe @Serializable routes).
-keepclassmembers @kotlinx.serialization.Serializable class com.emd.crossworddaily.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
