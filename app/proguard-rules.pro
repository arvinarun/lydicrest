# Keep the Room entry point and generated implementation available by name.
-keep class com.lydicrest.app.data.AppDatabase { *; }
-keep class com.lydicrest.app.data.AppDatabase_Impl { *; }
# Retain readable crash reports for the private APK.
-dontobfuscate
