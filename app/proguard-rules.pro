# Release builds are shrunk with R8 (see app/build.gradle.kts).
# Room, Coil, DataStore, Compose and Navigation ship their own consumer rules.

# Recipe cut-out pictures are looked up by name (Resources.getIdentifier), keep them all.
-keepclassmembers class **.R$drawable { public static <fields>; }
