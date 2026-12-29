cmake_minimum_required(VERSION 4.5.0)
project(sugarandsalt C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(sugarandsalt SHARED NnapiProbe.cpp LogRedirect.cpp)

target_link_libraries(
    sugarandsalt
    PRIVATE
    android
    dl
    log
)
