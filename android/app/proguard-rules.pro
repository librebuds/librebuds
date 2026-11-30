# LibreBuds release rules.
#
# The app reads preferences by enum name (DesignSystem, PopupStyle), so keep the enum constants
# reachable through values()/valueOf() even when R8 would otherwise prune an unused one.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# kotlinx.serialization generates a serializer for each @Serializable class. Keep those entry points
# and the generated members that the runtime resolves.
-keepclassmembers class **$$serializer {
    *;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}

# Readable release stack traces; the mapping file still lets us deobfuscate.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
