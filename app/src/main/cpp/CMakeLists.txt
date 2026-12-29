cmake_minimum_required(VERSION 3.22.1)
project(lastwave_audio LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

# Support 16 KB page sizes on Android 15+ (e.g. Galaxy S25 series)
# Applied strictly via target_link_options on shared library targets so clang++
# never emits "linker input unused" warnings during compilation.

if(ANDROID_ABI STREQUAL "arm64-v8a")
    add_compile_options("-mbranch-protection=standard")
endif()

find_package(oboe REQUIRED CONFIG)

# libsoxr 0.1.3 is pinned for reproducible HQ sinc resampling. It is built as
# a separate LGPL shared library rather than statically folded into the app.
include(FetchContent)
FetchContent_Declare(
    soxr_source
    URL https://github.com/chirlu/soxr/archive/refs/tags/0.1.3.tar.gz
    URL_HASH SHA256=db6ca1b1e8405c6ef92f8294fc123d910abf0a114003b3f0f13fa57a95fd62d0
    DOWNLOAD_EXTRACT_TIMESTAMP TRUE
)
FetchContent_GetProperties(soxr_source)
if(NOT soxr_source_POPULATED)
    FetchContent_Populate(soxr_source)
    list(APPEND CMAKE_MODULE_PATH "${soxr_source_SOURCE_DIR}/cmake/Modules")
    set(BUILD_TESTS OFF CACHE BOOL "" FORCE)
    set(BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
    set(BUILD_LSR_TESTS OFF CACHE BOOL "" FORCE)
    set(WITH_LSR_BINDINGS OFF CACHE BOOL "" FORCE)
    set(WITH_OPENMP OFF CACHE BOOL "" FORCE)
    set(WITH_CR32S OFF CACHE BOOL "" FORCE)
    set(WITH_CR64S OFF CACHE BOOL "" FORCE)
    set(WITH_PFFFT OFF CACHE BOOL "" FORCE)
    set(BUILD_SHARED_LIBS ON CACHE BOOL "" FORCE)
    add_subdirectory("${soxr_source_SOURCE_DIR}" "${soxr_source_BINARY_DIR}" EXCLUDE_FROM_ALL)
    # Android APKs need an unversioned DT_SONAME/file name for reliable
    # packaging and namespace loading of transitive native dependencies.
    set_target_properties(soxr PROPERTIES VERSION "" SOVERSION "")
    target_link_options(soxr PRIVATE "-Wl,-z,max-page-size=16384")
endif()

find_package(ZLIB REQUIRED)

FetchContent_Declare(
    utfcpp_source
    URL https://github.com/nemtrif/utfcpp/archive/refs/tags/v4.0.6.tar.gz
    URL_HASH SHA256=6920a6a5d6a04b9a89b2a89af7132f8acefd46e0c2a7b190350539e9213816c0
    DOWNLOAD_EXTRACT_TIMESTAMP TRUE
)
FetchContent_GetProperties(utfcpp_source)
if(NOT utfcpp_source_POPULATED)
    FetchContent_Populate(utfcpp_source)
endif()
set(utf8cpp_INCLUDE_DIR "${utfcpp_source_SOURCE_DIR}/source" CACHE PATH "" FORCE)
set(UTF8CPP_INCLUDE_DIR "${utfcpp_source_SOURCE_DIR}/source" CACHE PATH "" FORCE)
include_directories("${utfcpp_source_SOURCE_DIR}/source")

FetchContent_Declare(
    taglib_source
    URL https://github.com/taglib/taglib/archive/refs/tags/v2.3.2.tar.gz
    URL_HASH SHA256=cda2d6dac7f12a84e46fbb0907bb1a1ec0679e4722b5237576be5563e295244e
    DOWNLOAD_EXTRACT_TIMESTAMP TRUE
)
FetchContent_GetProperties(taglib_source)
if(NOT taglib_source_POPULATED)
    FetchContent_Populate(taglib_source)
    set(BUILD_TESTING OFF CACHE BOOL "" FORCE)
    set(BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
    set(BUILD_BINDINGS OFF CACHE BOOL "" FORCE)
    set(WITH_ZLIB ON CACHE BOOL "" FORCE)
    set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
    add_subdirectory("${taglib_source_SOURCE_DIR}" "${taglib_source_BINARY_DIR}" EXCLUDE_FROM_ALL)
endif()

FetchContent_Declare(
    flac_source
    URL https://github.com/xiph/flac/archive/refs/tags/1.5.0.tar.gz
    URL_HASH SHA256=aea54ed186ad07a34750399cb27fc216a2b62d0ffcd6dc2e3064a3518c3146f8
    DOWNLOAD_EXTRACT_TIMESTAMP TRUE
)
FetchContent_GetProperties(flac_source)
if(NOT flac_source_POPULATED)
    FetchContent_Populate(flac_source)
    set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
    set(BUILD_CXXLIBS OFF CACHE BOOL "" FORCE)
    set(BUILD_PROGRAMS OFF CACHE BOOL "" FORCE)
    set(BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
    set(BUILD_TESTING OFF CACHE BOOL "" FORCE)
    set(BUILD_DOCS OFF CACHE BOOL "" FORCE)
    set(INSTALL_MANPAGES OFF CACHE BOOL "" FORCE)
    set(WITH_OGG OFF CACHE BOOL "" FORCE)
    add_subdirectory("${flac_source_SOURCE_DIR}" "${flac_source_BINARY_DIR}" EXCLUDE_FROM_ALL)
endif()

add_library(
    lastwave_audio
    SHARED
    AudioEngine.cpp
    DspProcessor.cpp
    NativeBridge.cpp
    TagLibBridge.cpp
    flac_ringtone_encoder.cpp
)

target_include_directories(
    lastwave_audio
    PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}"
    "${soxr_source_SOURCE_DIR}/src"
    "${utfcpp_source_SOURCE_DIR}/source"
    "${taglib_source_SOURCE_DIR}"
    "${taglib_source_SOURCE_DIR}/taglib"
    "${taglib_source_SOURCE_DIR}/taglib/toolkit"
    "${flac_source_SOURCE_DIR}/include"
)

target_compile_options(
    lastwave_audio
    PRIVATE
    -Wall
    -Wextra
    -Wpedantic
    -Wconversion
    -Wshadow
)

target_link_options(
    lastwave_audio
    PRIVATE
    "-Wl,-z,max-page-size=16384"
)

target_link_libraries(
    lastwave_audio
    PRIVATE
    oboe::oboe
    soxr
    tag
    FLAC
    ZLIB::ZLIB
    android
    log
)
