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
    log
)

add_library(spatial_fill SHARED
    spatial_fill_jni.c
    patchmatch/pm_image.c
    patchmatch/pm_nnf.c
    patchmatch/pm_inpaint.c
    patchmatch/pm_par.c
)

target_include_directories(spatial_fill PRIVATE ${CMAKE_CURRENT_SOURCE_DIR})
target_compile_options(spatial_fill PRIVATE
    -O3 -ffp-contract=fast -funroll-loops
    -Wall -Wextra -Wno-unused-parameter
    -fvisibility=hidden)
target_link_libraries(spatial_fill PRIVATE log)
