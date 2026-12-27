cmake_minimum_required(VERSION 3.22.1)
project(shouji_llama C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Debug APKs still want fast on-device inference, so keep native code optimized.
if(CMAKE_BUILD_TYPE STREQUAL "Debug")
    set(CMAKE_C_FLAGS_DEBUG "-g -O2 -DNDEBUG")
    set(CMAKE_CXX_FLAGS_DEBUG "-g -O2 -DNDEBUG")
endif()

# Only the llama + mtmd libraries are needed; skip tools, tests, server and common helpers.
set(LLAMA_BUILD_COMMON OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_APP OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_MTMD ON CACHE BOOL "" FORCE)
set(LLAMA_OPENSSL OFF CACHE BOOL "" FORCE)
set(LLAMA_SUBPROCESS OFF CACHE BOOL "" FORCE)
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)

# CPU-only inference on the device; no native tuning for the build host.
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_BACKEND_DL OFF CACHE BOOL "" FORCE)
set(GGML_CPU ON CACHE BOOL "" FORCE)
set(GGML_CPU_ALL_VARIANTS OFF CACHE BOOL "" FORCE)
set(GGML_CUDA OFF CACHE BOOL "" FORCE)
set(GGML_VULKAN OFF CACHE BOOL "" FORCE)
set(GGML_OPENCL OFF CACHE BOOL "" FORCE)
set(GGML_RPC OFF CACHE BOOL "" FORCE)
set(GGML_BLAS OFF CACHE BOOL "" FORCE)
set(GGML_METAL OFF CACHE BOOL "" FORCE)
set(GGML_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(GGML_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)

add_subdirectory(llama.cpp)

# llama.cpp forces CMake unity builds, whose generated #include lines use absolute paths.
# Non-ASCII project paths (for example a folder named "手记") break clang on Windows there.
set_target_properties(llama PROPERTIES UNITY_BUILD OFF)

add_library(shouji_llama SHARED llama_jni.cpp)
target_link_libraries(shouji_llama PRIVATE mtmd llama log android)
target_compile_options(shouji_llama PRIVATE -O2 -fvisibility=hidden -Wall -Wextra -Wno-unused-parameter)
target_link_options(shouji_llama PRIVATE -Wl,-z,max-page-size=16384)
