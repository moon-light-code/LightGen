-keep class com.lightgen.app.shell.** { *; }
-keep interface com.lightgen.app.shell.** { *; }
-keep class com.lightgen.app.engine.** { *; }
-keepclassmembers class com.lightgen.app.engine.NativeEngineBridge {
    *;
}
