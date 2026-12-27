# Nocturne Browser R8 / ProGuard Rules
# No JavaScript interfaces are used in this application.

# Keep Room database implementations
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Keep entity classes for Room
-keep @androidx.room.Entity class com.example.data.** { *; }

# Keep stack trace line numbers for easier local debugging
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
