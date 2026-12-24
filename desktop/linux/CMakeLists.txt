# Jolpai for Linux: the IBus keyboard, the Fcitx5 add-on and the Jolpai window.
# build.sh builds the engine and the packages; see desktop/README.md.
cmake_minimum_required(VERSION 3.18)
project(Jolpai VERSION 0.1.0 LANGUAGES CXX)

if(NOT CMAKE_BUILD_TYPE)
    set(CMAKE_BUILD_TYPE Release)
endif()
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)
set(CMAKE_CXX_VISIBILITY_PRESET hidden)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)
if(CMAKE_INSTALL_PREFIX_INITIALIZED_TO_DEFAULT)
    set(CMAKE_INSTALL_PREFIX /usr CACHE PATH "" FORCE) # where IBus and Fcitx5 look
endif()

set(JOLPAI_DATE "2026-12-24")
get_filename_component(ROOT "${CMAKE_CURRENT_SOURCE_DIR}/../.." ABSOLUTE)
if(CMAKE_SYSTEM_PROCESSOR MATCHES "aarch64|arm64")
    set(KOTLIN_TARGET linuxArm64)
else()
    set(KOTLIN_TARGET linuxX64)
endif()
set(JOLPAI_ENGINE "${ROOT}/desktop/engine/build/bin/${KOTLIN_TARGET}/releaseShared/libJolpaiEngine.so" CACHE FILEPATH "The built engine")
if(NOT EXISTS "${JOLPAI_ENGINE}")
    message(FATAL_ERROR "The engine is not built: ${JOLPAI_ENGINE}. Run desktop/linux/build.sh.")
endif()

set(JOLPAI_LIBDIR "${CMAKE_INSTALL_PREFIX}/lib/jolpai")
set(JOLPAI_SHARE "${CMAKE_INSTALL_PREFIX}/share/jolpai")

find_package(PkgConfig REQUIRED)
find_package(Threads REQUIRED)
pkg_check_modules(IBUS REQUIRED IMPORTED_TARGET ibus-1.0)
pkg_check_modules(GTK REQUIRED IMPORTED_TARGET gtk4)
find_package(Fcitx5Core REQUIRED)
# Debian and Fedora keep Fcitx5's add-ons in different places.
pkg_get_variable(FCITX5_LIBDIR Fcitx5Core libdir)
set(JOLPAI_FCITX5_DIR "${FCITX5_LIBDIR}/fcitx5" CACHE PATH "Where Fcitx5 looks for add-ons")

add_library(engine SHARED IMPORTED)
set_target_properties(engine PROPERTIES IMPORTED_LOCATION "${JOLPAI_ENGINE}" IMPORTED_SONAME libJolpaiEngine.so)

add_library(core STATIC core/Engine.cpp core/Typist.cpp)
target_link_libraries(core PUBLIC engine Threads::Threads)
target_compile_definitions(core PUBLIC JOLPAI_VERSION="${PROJECT_VERSION}" JOLPAI_ENGINE_DATA="${JOLPAI_SHARE}/engine")
target_compile_options(core PUBLIC -Wall -Wextra)

add_executable(jolpai-ibus ibus/main.cpp)
target_link_libraries(jolpai-ibus PRIVATE core PkgConfig::IBUS)

add_library(jolpai-fcitx5 MODULE fcitx5/Jolpai.cpp)
target_link_libraries(jolpai-fcitx5 PRIVATE core Fcitx5::Core)
set_target_properties(jolpai-fcitx5 PROPERTIES OUTPUT_NAME jolpai)

add_executable(jolpai app/main.cpp app/Keyboards.cpp)
target_link_libraries(jolpai PRIVATE core PkgConfig::GTK)

set_target_properties(jolpai-ibus jolpai-fcitx5 jolpai PROPERTIES INSTALL_RPATH "${JOLPAI_LIBDIR}")

# ---------------------------------------------------------------- Files

set(SHARE "${CMAKE_INSTALL_PREFIX}/share")
install(TARGETS jolpai RUNTIME DESTINATION bin)
install(TARGETS jolpai-ibus RUNTIME DESTINATION "${JOLPAI_LIBDIR}")
install(TARGETS jolpai-fcitx5 LIBRARY DESTINATION "${JOLPAI_FCITX5_DIR}")
install(PROGRAMS "${JOLPAI_ENGINE}" DESTINATION "${JOLPAI_LIBDIR}")

configure_file(data/jolpai.xml.in jolpai.xml @ONLY)
configure_file(data/fcitx5-addon.conf.in fcitx5-addon.conf @ONLY)
configure_file(data/com.yeamin.jolpai.metainfo.xml.in com.yeamin.jolpai.metainfo.xml @ONLY)
install(FILES "${CMAKE_BINARY_DIR}/jolpai.xml" DESTINATION "${SHARE}/ibus/component")
install(FILES "${CMAKE_BINARY_DIR}/fcitx5-addon.conf" DESTINATION "${SHARE}/fcitx5/addon" RENAME jolpai.conf)
install(FILES data/fcitx5-avro.conf DESTINATION "${SHARE}/fcitx5/inputmethod" RENAME jolpai-avro.conf)
install(FILES data/fcitx5-bijoy.conf DESTINATION "${SHARE}/fcitx5/inputmethod" RENAME jolpai-bijoy.conf)
install(FILES data/com.yeamin.jolpai.desktop DESTINATION "${SHARE}/applications")
install(FILES "${CMAKE_BINARY_DIR}/com.yeamin.jolpai.metainfo.xml" DESTINATION "${SHARE}/metainfo")
install(FILES "${ROOT}/website/images/logo.svg" DESTINATION "${SHARE}/icons/hicolor/scalable/apps" RENAME jolpai.svg)
install(FILES data/jolpai-avro.svg data/jolpai-bijoy.svg DESTINATION "${SHARE}/icons/hicolor/scalable/apps")

# Bangla only, the same files as Jolpai for Mac (desktop/macos/build.sh), with their licence notices.
install(DIRECTORY "${ROOT}/bangla-engine/src/main/resources/avro/" DESTINATION "${JOLPAI_SHARE}/engine/avro" FILES_MATCHING PATTERN "*" PATTERN ".*" EXCLUDE)
set(BN "${ROOT}/suggestion-engine/src/main/resources/bn")
file(GLOB BN_LICENCES "${BN}/LICENSE-*")
install(FILES "${BN}/bangla-words.txt" "${BN}/bangla-frequency.tsv" "${BN}/bangla-nextwords.tsv" "${BN}/bangla-trigrams.tsv"
    "${BN}/avro-patterns.tsv" "${BN}/common-suffix-patterns.txt" "${BN}/riti-autocorrect.json" "${BN}/riti-suffix.json"
    "${BN}/NOTICE.txt" ${BN_LICENCES} DESTINATION "${JOLPAI_SHARE}/engine/bn")
set(LM "${ROOT}/suggestion-engine/src/main/resources/lm")
file(GLOB LM_NOTICES "${LM}/NOTICE*")
install(FILES "${LM}/bn.nwp.bin" "${LM}/CC-BY-SA-4.0.txt" ${LM_NOTICES} DESTINATION "${JOLPAI_SHARE}/engine/lm")
install(FILES "${ROOT}/LICENSE" "${ROOT}/NOTICE" DESTINATION "${SHARE}/doc/jolpai")

# ---------------------------------------------------------------- Packages

set(CPACK_PACKAGE_NAME jolpai)
set(CPACK_PACKAGE_VENDOR "Md Yeamin Talukder")
set(CPACK_PACKAGE_CONTACT "Md Yeamin Talukder <https://github.com/Yeamin-Talukder/jolpai-keyboard/issues>")
set(CPACK_PACKAGE_HOMEPAGE_URL "https://yeamin-talukder.github.io/jolpai-keyboard/")
set(CPACK_PACKAGE_DESCRIPTION_SUMMARY "Bangla keyboard with Avro phonetic and Bijoy-style typing")
set(CPACK_PACKAGE_DESCRIPTION "Type Bangla in every app through IBus or Fcitx5. Words are ranked by a Bangla AI model that runs on your computer.")
set(CPACK_PACKAGING_INSTALL_PREFIX "${CMAKE_INSTALL_PREFIX}")
set(CPACK_STRIP_FILES ON)
set(CPACK_GENERATOR DEB CACHE STRING "DEB or RPM")

set(CPACK_DEBIAN_FILE_NAME DEB-DEFAULT)
set(CPACK_DEBIAN_PACKAGE_SECTION utils)
# By hand: the package holds both keyboards, but a computer needs only IBus or Fcitx5.
set(CPACK_DEBIAN_PACKAGE_DEPENDS "libc6 (>= 2.35), libstdc++6 (>= 11), libgtk-4-1 (>= 4.6), libgles2, libibus-1.0-5 (>= 1.5.22)")
set(CPACK_DEBIAN_PACKAGE_RECOMMENDS "ibus | fcitx5, fonts-noto-core | fonts-beng")

set(CPACK_RPM_FILE_NAME RPM-DEFAULT)
set(CPACK_RPM_PACKAGE_LICENSE "Apache-2.0 AND MPL-2.0 AND CC-BY-SA-4.0")
set(CPACK_RPM_PACKAGE_AUTOREQPROV OFF)
# GTK stops the window without libGLESv2, and its own package doesn't ask for it
set(CPACK_RPM_PACKAGE_REQUIRES "gtk4 >= 4.6, libGLESv2.so.2()(64bit), ibus-libs >= 1.5.22, libstdc++ >= 11")
set(CPACK_RPM_PACKAGE_RELOCATABLE OFF)
set(CPACK_RPM_SPEC_MORE_DEFINE "%define _build_id_links none")
set(CPACK_RPM_EXCLUDE_FROM_AUTO_FILELIST_ADDITION
    /usr/share/applications /usr/share/metainfo /usr/share/doc /usr/share/ibus /usr/share/ibus/component
    /usr/share/fcitx5 /usr/share/fcitx5/addon /usr/share/fcitx5/inputmethod /usr/lib64/fcitx5
    /usr/share/icons /usr/share/icons/hicolor /usr/share/icons/hicolor/scalable /usr/share/icons/hicolor/scalable/apps)
include(CPack)
