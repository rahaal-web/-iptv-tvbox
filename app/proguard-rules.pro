# Keep Room entities & DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.paging.**

# Keep DataStore protobuf / reflection
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Keep OkHttp / Okio clean
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Keep Media3 / ExoPlayer classes used via reflection
-keep class androidx.media3.exoplayer.hls.** { *; }
-keep class androidx.media3.exoplayer.dash.** { *; }
-keep class androidx.media3.datasource.okhttp.** { *; }
-keep class androidx.media3.extractor.** { *; }
-dontwarn androidx.media3.**

# Keep Coil image decoders
-dontwarn coil.**

# Keep RecyclerView ViewHolders & attributes
-keep public class * extends androidx.recyclerview.widget.RecyclerView$ViewHolder { *; }

# Keep app data models and security crypto
-keep class com.example.data.model.** { *; }
-keep class com.example.data.local.** { *; }
-keep class com.example.core.security.** { *; }

# Strip verbose debug logging in release builds for weak CPUs
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
