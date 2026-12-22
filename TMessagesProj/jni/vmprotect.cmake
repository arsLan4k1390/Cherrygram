if (NOT EXISTS "${VMP_CON}")
    message(WARNING "VMProtect: SKIPPED - console not found: ${VMP_CON}")
    return()
endif ()
if (NOT EXISTS "${VMP_PROJECT}")
    message(WARNING "VMProtect: SKIPPED - project file not found: ${VMP_PROJECT}")
    return()
endif ()

message(WARNING "VMProtect: protecting ${VMP_LIB}")

set(VMP_OUT "${VMP_LIB}.vmp.so")
file(REMOVE "${VMP_OUT}")

execute_process(
        COMMAND "${VMP_CON}" "${VMP_LIB}" "${VMP_OUT}" -pf "${VMP_PROJECT}"
        RESULT_VARIABLE VMP_RESULT
        OUTPUT_VARIABLE VMP_STDOUT
        ERROR_VARIABLE VMP_STDERR)

message(WARNING "VMProtect output (exit code ${VMP_RESULT}):\n${VMP_STDOUT}${VMP_STDERR}")

if (NOT VMP_RESULT EQUAL 0 OR NOT EXISTS "${VMP_OUT}")
    message(FATAL_ERROR "VMProtect: FAILED (exit code ${VMP_RESULT}), library left unprotected")
endif ()

file(RENAME "${VMP_OUT}" "${VMP_LIB}")
message(WARNING "VMProtect: DONE - ${VMP_LIB} protected")
