# Build nativo do ModuBoard: dicionários nativos do HeliBoard + whisper.cpp (CPU)
cmake_minimum_required(VERSION 3.22.1)
project(moduboard C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(JNI_DIR ${CMAKE_CURRENT_SOURCE_DIR}/../jni)
set(WHISPER_DIR ${CMAKE_CURRENT_SOURCE_DIR}/whisper.cpp)

# ---------------------------------------------------------------- LatinIME JNI
file(GLOB_RECURSE LATINIME_CORE_SOURCES ${JNI_DIR}/src/*.cpp)

add_library(jni_latinime SHARED
    ${LATINIME_CORE_SOURCES}
    ${JNI_DIR}/com_android_inputmethod_keyboard_ProximityInfo.cpp
    ${JNI_DIR}/com_android_inputmethod_latin_BinaryDictionary.cpp
    ${JNI_DIR}/com_android_inputmethod_latin_BinaryDictionaryUtils.cpp
    ${JNI_DIR}/com_android_inputmethod_latin_DicTraverseSession.cpp
    ${JNI_DIR}/jni_common.cpp
)
target_include_directories(jni_latinime PRIVATE ${JNI_DIR}/src)
target_link_libraries(jni_latinime log dl)

# ------------------------------------------------------- whisper.cpp (só CPU)
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(GGML_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)

add_subdirectory(${WHISPER_DIR}/ggml ${CMAKE_CURRENT_BINARY_DIR}/ggml EXCLUDE_FROM_ALL)

add_library(moduwhisper SHARED
    ${WHISPER_DIR}/src/whisper.cpp
    ${WHISPER_DIR}/src/aneforge/whisper-aneforge.cpp
    ${CMAKE_CURRENT_SOURCE_DIR}/modu_whisper.cpp
)
target_compile_definitions(moduwhisper PUBLIC GGML_USE_CPU)
target_compile_definitions(moduwhisper PRIVATE WHISPER_VERSION="1.9.6")
target_compile_options(moduwhisper PRIVATE
    -O3 -fvisibility=hidden -fvisibility-inlines-hidden
    -ffunction-sections -fdata-sections
)
target_include_directories(moduwhisper PRIVATE
    ${WHISPER_DIR}/include
    ${WHISPER_DIR}/src
    ${WHISPER_DIR}/ggml/include
    ${WHISPER_DIR}/ggml/src
)
target_link_libraries(moduwhisper log android ggml)
