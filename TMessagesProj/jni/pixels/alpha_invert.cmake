# One no_std object per ABI. The NDK still links the JNI library; no Cargo downloads or extra .so.
find_program(CG_RUSTC rustc REQUIRED)
set(cg_target_arm64-v8a aarch64-linux-android)
set(cg_target_armeabi-v7a armv7-linux-androideabi)
set(cg_target_x86 i686-linux-android)
set(cg_target_x86_64 x86_64-linux-android)
set(cg_target "${cg_target_${ANDROID_ABI}}")
if (NOT cg_target)
    message(FATAL_ERROR "No Rust pixel kernel target for ${ANDROID_ABI}")
endif()
set(cg_source "${CMAKE_CURRENT_LIST_DIR}/alpha_invert.rs")
set(cg_object "${CMAKE_CURRENT_BINARY_DIR}/cg_alpha_invert.o")
add_custom_command(OUTPUT "${cg_object}"
    COMMAND "${CG_RUSTC}" --edition=2021 --crate-type=lib --emit=obj --target "${cg_target}"
            -Copt-level=3 -Cpanic=abort -Crelocation-model=pic "${cg_source}" -o "${cg_object}"
    DEPENDS "${cg_source}" "${CG_RUSTC}"
    COMMENT "Building Rust pixel kernel for ${ANDROID_ABI}" VERBATIM)
set_source_files_properties("${cg_object}" PROPERTIES EXTERNAL_OBJECT TRUE GENERATED TRUE)
target_sources(${NATIVE_LIB} PRIVATE "${cg_object}")
target_compile_definitions(${NATIVE_LIB} PRIVATE CG_RUST_PIXELS)
