# Jolpai for Windows. Build with build.ps1, which also builds the engine and collects the files.
#   -A x64    Jolpai.exe, JolpaiTip.dll and the typing test
#   -A Win32  JolpaiTip32.dll (for 32-bit apps) and the typing test
cmake_minimum_required(VERSION 3.21)
project(JolpaiWindows LANGUAGES CXX RC)

set(JOLPAI_VERSION "0.1.0")
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)
# The C++ library inside the files: nothing else to install, and nothing to clash with in other apps.
set(CMAKE_MSVC_RUNTIME_LIBRARY "MultiThreaded$<$<CONFIG:Debug>:Debug>")

string(REPLACE "." "," JOLPAI_VERSION_COMMAS "${JOLPAI_VERSION}")
add_compile_definitions(UNICODE _UNICODE NOMINMAX WINVER=0x0A00 _WIN32_WINNT=0x0A00)
if(MSVC)
    add_compile_options($<$<COMPILE_LANGUAGE:CXX>:/W4> $<$<COMPILE_LANGUAGE:CXX>:/utf-8> $<$<COMPILE_LANGUAGE:CXX>:/permissive->
                        $<$<COMPILE_LANGUAGE:CXX>:/guard:cf> $<$<COMPILE_LANGUAGE:CXX>:/wd4100>)
    add_link_options(/guard:cf /DYNAMICBASE /NXCOMPAT)
endif()

add_library(JolpaiTip SHARED
    tip/CandidateList.cpp tip/DisplayAttributes.cpp tip/EngineClient.cpp tip/Keys.cpp tip/Module.cpp
    tip/TextService.cpp tip/JolpaiTip.def tip/JolpaiTip.rc)
target_link_libraries(JolpaiTip PRIVATE uuid ole32 oleaut32 advapi32 user32 gdi32 dwmapi)
if(CMAKE_SIZEOF_VOID_P EQUAL 4)
    set_target_properties(JolpaiTip PROPERTIES OUTPUT_NAME JolpaiTip32)
endif()

add_executable(TypingTest tests/TypingTest.cpp)
target_link_libraries(TypingTest PRIVATE uuid ole32 oleaut32 advapi32 user32 gdi32 normaliz)

if(CMAKE_SIZEOF_VOID_P EQUAL 8)
    add_executable(Jolpai WIN32
        app/Engine.cpp app/Keyboards.cpp app/main.cpp app/Server.cpp app/Settings.cpp app/Window.cpp
        app/Jolpai.rc app/Jolpai.manifest)
    target_link_libraries(Jolpai PRIVATE uuid ole32 advapi32 user32 gdi32 shell32 d2d1 dwrite dwmapi windowscodecs)
    target_compile_definitions(Jolpai PRIVATE JOLPAI_VERSION=L"${JOLPAI_VERSION}")
endif()

foreach(target JolpaiTip Jolpai)
    if(TARGET ${target})
        target_compile_definitions(${target} PRIVATE
            $<$<COMPILE_LANGUAGE:RC>:VERSION_COMMAS=${JOLPAI_VERSION_COMMAS}>
            $<$<COMPILE_LANGUAGE:RC>:VERSION_TEXT="${JOLPAI_VERSION}">)
    endif()
endforeach()
