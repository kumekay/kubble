cmake_minimum_required(VERSION 3.22)
project(gigaam CXX C)

set(TRANSCRIBE_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(TRANSCRIBE_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(GGML_CPU_ARM_ARCH ${CPU_ARCH} CACHE STRING "" FORCE)
add_compile_options(-march=${CPU_ARCH})
# transcribe.cpp finds its headers only when it is the top project.
include_directories(${TRANSCRIBE_SOURCE}/include)
add_subdirectory(${TRANSCRIBE_SOURCE} transcribe)

add_library(gigaam SHARED gigaam_jni.cpp)
target_link_libraries(gigaam transcribe)
# Support Android devices with 16KB memory pages
target_link_options(gigaam PRIVATE "-Wl,-z,max-page-size=16384")
