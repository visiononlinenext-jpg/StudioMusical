cmake_minimum_required(VERSION 3.22.1)
project("studiomusical")

find_package(oboe REQUIRED CONFIG)

add_library(studiomusical SHARED
    AudioEngine.cpp
    jni_bridge.cpp
)

target_link_libraries(studiomusical
    oboe::oboe
    log
    android
)
