cmake_minimum_required(VERSION 3.22.1)
project("lightgen_native" LANGUAGES CXX)

add_library(
    lightgen_native
    SHARED
    lightgen_jni.cpp
    native_probe.cpp
    frame_engine.cpp
)

target_compile_features(lightgen_native PRIVATE cxx_std_17)

find_library(log-lib log)
find_library(android-lib android)
find_library(egl-lib EGL)
find_library(glesv3-lib GLESv3)

target_link_libraries(
    lightgen_native
    ${log-lib}
    ${android-lib}
    ${egl-lib}
    ${glesv3-lib}
    dl
)
