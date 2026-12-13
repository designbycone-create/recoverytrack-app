# Release hardening. Domain types are plain Kotlin and are not reflected on.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
