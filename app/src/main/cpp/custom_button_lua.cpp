#include <dlfcn.h>
#include <jni.h>
#include <memory>
#include <string>

struct lua_State;

extern "C" JNIEXPORT jbyteArray JNICALL
Java_animetail_feature_mpvfiles_CustomButtonLua_nativeSyntaxError(
        JNIEnv *env, jobject, jbyteArray source) {
    // Use the same Lua compiler as the player without running the script or loading any libraries.
    static void *const mpv = dlopen("libmpv.so", RTLD_NOW | RTLD_LOCAL);
    if (!mpv) return nullptr;

    static const auto newState = reinterpret_cast<lua_State *(*)()>(dlsym(mpv, "luaL_newstate"));
    static const auto close = reinterpret_cast<void (*)(lua_State *)>(dlsym(mpv, "lua_close"));
    static const auto load = reinterpret_cast<int (*)(lua_State *, const char *, size_t, const char *, const char *)>(
            dlsym(mpv, "luaL_loadbufferx"));
    static const auto toString = reinterpret_cast<const char *(*)(lua_State *, int, size_t *)>(
            dlsym(mpv, "lua_tolstring"));
    if (!newState || !close || !load || !toString) return nullptr;

    const std::unique_ptr<lua_State, decltype(close)> state(newState(), close);
    if (!state) return nullptr;

    const jsize size = env->GetArrayLength(source);
    std::string script(size, '\0');
    env->GetByteArrayRegion(source, 0, size, reinterpret_cast<jbyte *>(script.data()));
    if (env->ExceptionCheck()) return nullptr;

    if (load(state.get(), script.data(), script.size(), "=Lua", "t") == 0) return nullptr;

    size_t length = 0;
    const char *error = toString(state.get(), -1, &length);
    if (!error) return nullptr;
    const auto resultSize = static_cast<jsize>(length);
    auto result = env->NewByteArray(resultSize);
    if (result) env->SetByteArrayRegion(result, 0, resultSize, reinterpret_cast<const jbyte *>(error));
    return result;
}
