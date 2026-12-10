cmake_minimum_required(VERSION 4.5.0)
project(sugarandsalt C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(NCNN_ROOT "${CMAKE_CURRENT_SOURCE_DIR}/../../..")
set(NCNN_ABI_DIR "${NCNN_ROOT}/libs/ncnn/${ANDROID_ABI}")

add_library(ncnn SHARED IMPORTED)
set_target_properties(
    ncnn
    PROPERTIES
    IMPORTED_LOCATION "${CMAKE_CURRENT_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}/libncnn.so"
    INTERFACE_INCLUDE_DIRECTORIES "${NCNN_ABI_DIR}/include/ncnn"
)

add_library(sugarandsalt SHARED NcnnUpscaler.cpp)

target_link_libraries(
    sugarandsalt
    PRIVATE
    ncnn
    android
    dl
    log
)

add_executable(srscli SrsCli.cpp)

target_link_libraries(
    srscli
    PRIVATE
    ncnn
    android
    dl
    log
)

set_target_properties(
    srscli
    PROPERTIES
    OUTPUT_NAME "srscli"
    SUFFIX ".so"
    POSITION_INDEPENDENT_CODE ON
    RUNTIME_OUTPUT_DIRECTORY "${CMAKE_CURRENT_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}"
)

target_link_options(
    srscli
    PRIVATE
    "-Wl,-rpath,$ORIGIN"
)

add_custom_command(
    TARGET srscli
    POST_BUILD
    COMMAND ${CMAKE_COMMAND} -E copy $<TARGET_FILE:srscli> "${CMAKE_CURRENT_SOURCE_DIR}/../assets/srscli"
)
