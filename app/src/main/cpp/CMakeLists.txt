cmake_minimum_required(VERSION 3.22)
project("animetail_discord")

find_package(discord_partner_sdk REQUIRED CONFIG)

add_library(
        animetail_discord
        SHARED
        discord_bridge.cpp
)

target_include_directories(
        animetail_discord
        PRIVATE
        ${CMAKE_CURRENT_SOURCE_DIR}/include
)

target_link_libraries(
        animetail_discord
        discord_partner_sdk::discord_partner_sdk
        jnigraphics
        log
)

target_compile_features(
        animetail_discord
        PUBLIC
        cxx_std_17
)

add_library(animetail_lua SHARED custom_button_lua.cpp)
target_link_libraries(animetail_lua dl)
target_compile_features(animetail_lua PRIVATE cxx_std_17)
