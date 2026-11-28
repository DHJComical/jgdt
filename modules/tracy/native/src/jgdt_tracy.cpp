#include <cstdint>
#include <cstring>
#include <memory>
#include <mutex>
#include <string>
#include <unordered_set>
#include <vector>

#include "tracy/TracyC.h"
#include "net_morphismmc_jgdt_tracy_TracyNatives.h"

namespace {

std::mutex g_intern_mutex;
std::unordered_set<std::string> g_interned_strings;

const char* intern_cstr(const char* str) {
    if (str == nullptr) {
        return nullptr;
    }
    std::lock_guard<std::mutex> lock(g_intern_mutex);
    auto result = g_interned_strings.emplace(str);
    return result.first->c_str();
}

const char* as_interned_ptr(jlong namePtr) {
    if (namePtr == 0) {
        return nullptr;
    }
    return reinterpret_cast<const char*>(static_cast<uintptr_t>(namePtr));
}

struct OwnedSourceLocation {
    std::string name;
    std::string function;
    std::string file;
    ___tracy_source_location_data data;
};

std::mutex g_srcloc_mutex;
std::vector<std::unique_ptr<OwnedSourceLocation>> g_srclocs;

const ___tracy_source_location_data* as_srcloc(jlong ptr) {
    if (ptr == 0) {
        return nullptr;
    }
    return reinterpret_cast<const ___tracy_source_location_data*>(static_cast<uintptr_t>(ptr));
}

TracyCZoneCtx make_zone_ctx(jint id, jboolean active, jlong connectionId) {
    TracyCZoneCtx ctx{};
    ctx.id = static_cast<uint32_t>(id);
    ctx.active = active == JNI_TRUE ? 1 : 0;
#ifdef TRACY_ON_DEMAND
    ctx.connectionId = static_cast<uint64_t>(connectionId);
#else
    (void)connectionId;
#endif
    return ctx;
}

} // namespace

extern "C" {

// ---- Plain-C ABI entry points for Java 22+ Panama FFM fast path ----

JNIEXPORT uint64_t jgdt_tracy_zone_begin_raw(uint64_t srcLocPtr) {
    const ___tracy_source_location_data* srcloc =
        reinterpret_cast<const ___tracy_source_location_data*>(static_cast<uintptr_t>(srcLocPtr));
    if (srcloc == nullptr) {
        return 0ULL;
    }
    TracyCZoneCtx ctx = ___tracy_emit_zone_begin(srcloc, 1);
    if (ctx.active == 0) {
        return 0ULL;
    }
#ifdef TRACY_ON_DEMAND
    uint64_t conn = ctx.connectionId;
#else
    uint64_t conn = 0ULL;
#endif
    return (static_cast<uint64_t>(ctx.id) << 32) | ((conn & 0x7FFFFFFFULL) | 0x80000000ULL);
}

JNIEXPORT void jgdt_tracy_zone_end_raw(uint64_t token) {
    if (token == 0ULL) {
        return;
    }
    TracyCZoneCtx ctx{};
    ctx.id = static_cast<uint32_t>(token >> 32);
    ctx.active = 1;
#ifdef TRACY_ON_DEMAND
    ctx.connectionId = token & 0x7FFFFFFFULL;
#endif
    ___tracy_emit_zone_end(ctx);
}

JNIEXPORT void jgdt_tracy_plot_double_ptr(uint64_t namePtr, double value) {
    const char* name = reinterpret_cast<const char*>(static_cast<uintptr_t>(namePtr));
    if (name != nullptr) {
        ___tracy_emit_plot(name, value);
    }
}

JNIEXPORT void jgdt_tracy_plot_float_ptr(uint64_t namePtr, float value) {
    const char* name = reinterpret_cast<const char*>(static_cast<uintptr_t>(namePtr));
    if (name != nullptr) {
        ___tracy_emit_plot_float(name, value);
    }
}

JNIEXPORT void jgdt_tracy_plot_long_ptr(uint64_t namePtr, int64_t value) {
    const char* name = reinterpret_cast<const char*>(static_cast<uintptr_t>(namePtr));
    if (name != nullptr) {
        ___tracy_emit_plot_int(name, value);
    }
}

JNIEXPORT void jgdt_tracy_memory_alloc_named_ptr(uint64_t ptr, uint64_t size, uint64_t namePtr) {
    const char* name = reinterpret_cast<const char*>(static_cast<uintptr_t>(namePtr));
    if (ptr != 0ULL && name != nullptr) {
        ___tracy_emit_memory_alloc_named(
            reinterpret_cast<const void*>(static_cast<uintptr_t>(ptr)),
            static_cast<size_t>(size),
            name
        );
    }
}

JNIEXPORT void jgdt_tracy_memory_free_named_ptr(uint64_t ptr, uint64_t namePtr) {
    const char* name = reinterpret_cast<const char*>(static_cast<uintptr_t>(namePtr));
    if (ptr != 0ULL && name != nullptr) {
        ___tracy_emit_memory_free_named(
            reinterpret_cast<const void*>(static_cast<uintptr_t>(ptr)),
            name
        );
    }
}

JNIEXPORT void jgdt_tracy_frame_mark_ptr(uint64_t namePtr) {
    const char* name = reinterpret_cast<const char*>(static_cast<uintptr_t>(namePtr));
    ___tracy_emit_frame_mark(name);
}

JNIEXPORT int32_t jgdt_tracy_is_connected(void) {
    return ___tracy_connected();
}

JNIEXPORT int64_t jgdt_tracy_get_time(void) {
    return ___tracy_get_time();
}

JNIEXPORT uint64_t jgdt_tracy_intern_string_utf8(const char* value) {
    if (value == nullptr) {
        return 0ULL;
    }
    return static_cast<uint64_t>(reinterpret_cast<uintptr_t>(intern_cstr(value)));
}

JNIEXPORT uint64_t jgdt_tracy_alloc_source_location_utf8(
    const char* name, const char* function, const char* file, int32_t line, int32_t color) {
    auto owned = std::make_unique<OwnedSourceLocation>();
    if (name != nullptr) {
        owned->name = name;
    }
    if (function != nullptr) {
        owned->function = function;
    }
    if (file != nullptr) {
        owned->file = file;
    }
    owned->data.name = owned->name.empty() ? nullptr : owned->name.c_str();
    owned->data.function = owned->function.c_str();
    owned->data.file = owned->file.c_str();
    owned->data.line = static_cast<uint32_t>(line);
    owned->data.color = static_cast<uint32_t>(color);

    const ___tracy_source_location_data* ptr = &owned->data;
    {
        std::lock_guard<std::mutex> lock(g_srcloc_mutex);
        g_srclocs.push_back(std::move(owned));
    }
    return static_cast<uint64_t>(reinterpret_cast<uintptr_t>(ptr));
}

JNIEXPORT void jgdt_tracy_zone_begin(uint64_t srcLocPtr, int32_t active, uint64_t* outCtx2) {
    const ___tracy_source_location_data* srcloc =
        reinterpret_cast<const ___tracy_source_location_data*>(static_cast<uintptr_t>(srcLocPtr));
    if (srcloc == nullptr || outCtx2 == nullptr) {
        return;
    }
    TracyCZoneCtx ctx = ___tracy_emit_zone_begin(srcloc, active != 0 ? 1 : 0);
    outCtx2[0] = (static_cast<uint64_t>(ctx.id) << 32) | (ctx.active != 0 ? 1ULL : 0ULL);
#ifdef TRACY_ON_DEMAND
    outCtx2[1] = ctx.connectionId;
#else
    outCtx2[1] = 0ULL;
#endif
}

JNIEXPORT void jgdt_tracy_zone_end(int32_t id, int32_t active, uint64_t connectionId) {
    ___tracy_emit_zone_end(make_zone_ctx(id, active, static_cast<jlong>(connectionId)));
}

JNIEXPORT void jgdt_tracy_zone_text(int32_t id, int32_t active, uint64_t connectionId, const char* text) {
    if (text == nullptr) {
        return;
    }
    ___tracy_emit_zone_text(
        make_zone_ctx(id, active, static_cast<jlong>(connectionId)), text, std::strlen(text));
}

JNIEXPORT void jgdt_tracy_zone_name(int32_t id, int32_t active, uint64_t connectionId, const char* name) {
    if (name == nullptr) {
        return;
    }
    ___tracy_emit_zone_name(
        make_zone_ctx(id, active, static_cast<jlong>(connectionId)), name, std::strlen(name));
}

JNIEXPORT void jgdt_tracy_zone_color(int32_t id, int32_t active, uint64_t connectionId, int32_t color) {
    ___tracy_emit_zone_color(
        make_zone_ctx(id, active, static_cast<jlong>(connectionId)), static_cast<uint32_t>(color));
}

JNIEXPORT void jgdt_tracy_zone_value(int32_t id, int32_t active, uint64_t connectionId, uint64_t value) {
    ___tracy_emit_zone_value(make_zone_ctx(id, active, static_cast<jlong>(connectionId)), value);
}

JNIEXPORT void jgdt_tracy_frame_mark_utf8(const char* name) {
    ___tracy_emit_frame_mark(intern_cstr(name));
}

JNIEXPORT void jgdt_tracy_frame_mark_start_utf8(const char* name) {
    if (name == nullptr) {
        return;
    }
    ___tracy_emit_frame_mark_start(intern_cstr(name));
}

JNIEXPORT void jgdt_tracy_frame_mark_end_utf8(const char* name) {
    if (name == nullptr) {
        return;
    }
    ___tracy_emit_frame_mark_end(intern_cstr(name));
}

JNIEXPORT void jgdt_tracy_frame_mark_start_ptr(uint64_t namePtr) {
    const char* name = as_interned_ptr(static_cast<jlong>(namePtr));
    if (name != nullptr) {
        ___tracy_emit_frame_mark_start(name);
    }
}

JNIEXPORT void jgdt_tracy_frame_mark_end_ptr(uint64_t namePtr) {
    const char* name = as_interned_ptr(static_cast<jlong>(namePtr));
    if (name != nullptr) {
        ___tracy_emit_frame_mark_end(name);
    }
}

JNIEXPORT void jgdt_tracy_frame_image_ptr(
    uint64_t ptr, int32_t width, int32_t height, int32_t offset, int32_t flip) {
    if (ptr == 0ULL || width <= 0 || height <= 0) {
        return;
    }
    ___tracy_emit_frame_image(
        reinterpret_cast<const void*>(static_cast<uintptr_t>(ptr)),
        static_cast<uint16_t>(width),
        static_cast<uint16_t>(height),
        static_cast<uint8_t>(offset),
        flip != 0 ? 1 : 0
    );
}

JNIEXPORT void jgdt_tracy_plot_double_utf8(const char* name, double value) {
    if (name == nullptr) {
        return;
    }
    ___tracy_emit_plot(intern_cstr(name), value);
}

JNIEXPORT void jgdt_tracy_plot_float_utf8(const char* name, float value) {
    if (name == nullptr) {
        return;
    }
    ___tracy_emit_plot_float(intern_cstr(name), value);
}

JNIEXPORT void jgdt_tracy_plot_long_utf8(const char* name, int64_t value) {
    if (name == nullptr) {
        return;
    }
    ___tracy_emit_plot_int(intern_cstr(name), value);
}

JNIEXPORT void jgdt_tracy_plot_config_utf8(
    const char* name, int32_t format, int32_t step, int32_t fill, int32_t color) {
    if (name == nullptr) {
        return;
    }
    ___tracy_emit_plot_config(
        intern_cstr(name), format, step != 0 ? 1 : 0, fill != 0 ? 1 : 0, static_cast<uint32_t>(color));
}

JNIEXPORT void jgdt_tracy_plot_config_ptr(
    uint64_t namePtr, int32_t format, int32_t step, int32_t fill, int32_t color) {
    const char* name = as_interned_ptr(static_cast<jlong>(namePtr));
    if (name != nullptr) {
        ___tracy_emit_plot_config(
            name, format, step != 0 ? 1 : 0, fill != 0 ? 1 : 0, static_cast<uint32_t>(color));
    }
}

JNIEXPORT void jgdt_tracy_message_utf8(const char* text, int32_t color) {
    if (text == nullptr) {
        return;
    }
    ___tracy_emit_logString(TracyMessageSeverityInfo, color, 0, std::strlen(text), text);
}

JNIEXPORT void jgdt_tracy_message_severity_utf8(int32_t severity, const char* text, int32_t color) {
    if (text == nullptr) {
        return;
    }
    ___tracy_emit_logString(static_cast<int8_t>(severity), color, 0, std::strlen(text), text);
}

JNIEXPORT void jgdt_tracy_app_info_utf8(const char* text) {
    if (text == nullptr) {
        return;
    }
    ___tracy_emit_message_appinfo(text, std::strlen(text));
}

JNIEXPORT void jgdt_tracy_set_thread_name_utf8(const char* name) {
    if (name == nullptr) {
        return;
    }
    ___tracy_set_thread_name(name);
}

JNIEXPORT void jgdt_tracy_fiber_enter_utf8(const char* name) {
    if (name == nullptr) {
        return;
    }
    ___tracy_fiber_enter(intern_cstr(name));
}

JNIEXPORT void jgdt_tracy_fiber_leave(void) {
    ___tracy_fiber_leave();
}

JNIEXPORT void jgdt_tracy_memory_alloc(uint64_t ptr, int64_t size) {
    if (ptr != 0ULL && size >= 0) {
        ___tracy_emit_memory_alloc(
            reinterpret_cast<const void*>(static_cast<uintptr_t>(ptr)), static_cast<size_t>(size));
    }
}

JNIEXPORT void jgdt_tracy_memory_free(uint64_t ptr) {
    if (ptr != 0ULL) {
        ___tracy_emit_memory_free(reinterpret_cast<const void*>(static_cast<uintptr_t>(ptr)));
    }
}

JNIEXPORT void jgdt_tracy_memory_alloc_named_utf8(uint64_t ptr, int64_t size, const char* name) {
    if (ptr == 0ULL || size < 0 || name == nullptr) {
        return;
    }
    ___tracy_emit_memory_alloc_named(
        reinterpret_cast<const void*>(static_cast<uintptr_t>(ptr)),
        static_cast<size_t>(size),
        intern_cstr(name)
    );
}

JNIEXPORT void jgdt_tracy_memory_free_named_utf8(uint64_t ptr, const char* name) {
    if (ptr == 0ULL || name == nullptr) {
        return;
    }
    ___tracy_emit_memory_free_named(
        reinterpret_cast<const void*>(static_cast<uintptr_t>(ptr)), intern_cstr(name));
}

JNIEXPORT void jgdt_tracy_memory_discard_utf8(const char* name) {
    if (name == nullptr) {
        return;
    }
    ___tracy_emit_memory_discard(intern_cstr(name));
}

JNIEXPORT void jgdt_tracy_memory_discard_ptr(uint64_t namePtr) {
    const char* name = as_interned_ptr(static_cast<jlong>(namePtr));
    if (name != nullptr) {
        ___tracy_emit_memory_discard(name);
    }
}

JNIEXPORT uint64_t jgdt_tracy_lock_announce(uint64_t srcLocPtr) {
    const ___tracy_source_location_data* srcloc = as_srcloc(static_cast<jlong>(srcLocPtr));
    if (srcloc == nullptr) {
        return 0ULL;
    }
    return static_cast<uint64_t>(reinterpret_cast<uintptr_t>(___tracy_announce_lockable_ctx(srcloc)));
}

JNIEXPORT void jgdt_tracy_lock_terminate(uint64_t lockPtr) {
    if (lockPtr != 0ULL) {
        ___tracy_terminate_lockable_ctx(
            reinterpret_cast<TracyCLockCtx>(static_cast<uintptr_t>(lockPtr)));
    }
}

JNIEXPORT int32_t jgdt_tracy_lock_before_lock(uint64_t lockPtr) {
    if (lockPtr == 0ULL) {
        return 0;
    }
    return ___tracy_before_lock_lockable_ctx(
        reinterpret_cast<TracyCLockCtx>(static_cast<uintptr_t>(lockPtr))) != 0 ? 1 : 0;
}

JNIEXPORT void jgdt_tracy_lock_after_lock(uint64_t lockPtr) {
    if (lockPtr != 0ULL) {
        ___tracy_after_lock_lockable_ctx(reinterpret_cast<TracyCLockCtx>(static_cast<uintptr_t>(lockPtr)));
    }
}

JNIEXPORT void jgdt_tracy_lock_before_unlock(uint64_t lockPtr) {
    if (lockPtr != 0ULL) {
        ___tracy_before_unlock_lockable_ctx(
            reinterpret_cast<TracyCLockCtx>(static_cast<uintptr_t>(lockPtr)));
    }
}

JNIEXPORT void jgdt_tracy_lock_after_try_lock(uint64_t lockPtr, int32_t acquired) {
    if (lockPtr != 0ULL) {
        ___tracy_after_try_lock_lockable_ctx(
            reinterpret_cast<TracyCLockCtx>(static_cast<uintptr_t>(lockPtr)), acquired != 0 ? 1 : 0);
    }
}

JNIEXPORT void jgdt_tracy_lock_custom_name(uint64_t lockPtr, const char* name) {
    if (lockPtr == 0ULL || name == nullptr) {
        return;
    }
    ___tracy_custom_name_lockable_ctx(
        reinterpret_cast<TracyCLockCtx>(static_cast<uintptr_t>(lockPtr)), name, std::strlen(name));
}

JNIEXPORT uint64_t jgdt_tracy_shared_lock_announce(uint64_t srcLocPtr) {
    const ___tracy_source_location_data* srcloc = as_srcloc(static_cast<jlong>(srcLocPtr));
    if (srcloc == nullptr) {
        return 0ULL;
    }
    return static_cast<uint64_t>(reinterpret_cast<uintptr_t>(___tracy_announce_shared_lockable_ctx(srcloc)));
}

JNIEXPORT void jgdt_tracy_shared_lock_terminate(uint64_t lockPtr) {
    if (lockPtr != 0ULL) {
        ___tracy_terminate_shared_lockable_ctx(
            reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr)));
    }
}

JNIEXPORT int32_t jgdt_tracy_shared_lock_before_lock(uint64_t lockPtr) {
    if (lockPtr == 0ULL) {
        return 0;
    }
    return ___tracy_before_lock_shared_lockable_ctx(
        reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr))) != 0 ? 1 : 0;
}

JNIEXPORT void jgdt_tracy_shared_lock_after_lock(uint64_t lockPtr) {
    if (lockPtr != 0ULL) {
        ___tracy_after_lock_shared_lockable_ctx(
            reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr)));
    }
}

JNIEXPORT void jgdt_tracy_shared_lock_before_unlock(uint64_t lockPtr) {
    if (lockPtr != 0ULL) {
        ___tracy_before_unlock_shared_lockable_ctx(
            reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr)));
    }
}

JNIEXPORT void jgdt_tracy_shared_lock_after_try_lock(uint64_t lockPtr, int32_t acquired) {
    if (lockPtr != 0ULL) {
        ___tracy_after_try_lock_shared_lockable_ctx(
            reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr)), acquired != 0 ? 1 : 0);
    }
}

JNIEXPORT int32_t jgdt_tracy_shared_lock_before_shared_lock(uint64_t lockPtr) {
    if (lockPtr == 0ULL) {
        return 0;
    }
    return ___tracy_before_lock_shared_shared_lockable_ctx(
        reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr))) != 0 ? 1 : 0;
}

JNIEXPORT void jgdt_tracy_shared_lock_after_shared_lock(uint64_t lockPtr) {
    if (lockPtr != 0ULL) {
        ___tracy_after_lock_shared_shared_lockable_ctx(
            reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr)));
    }
}

JNIEXPORT void jgdt_tracy_shared_lock_before_shared_unlock(uint64_t lockPtr) {
    if (lockPtr != 0ULL) {
        ___tracy_before_unlock_shared_shared_lockable_ctx(
            reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr)));
    }
}

JNIEXPORT void jgdt_tracy_shared_lock_after_try_shared_lock(uint64_t lockPtr, int32_t acquired) {
    if (lockPtr != 0ULL) {
        ___tracy_after_try_lock_shared_shared_lockable_ctx(
            reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr)), acquired != 0 ? 1 : 0);
    }
}

JNIEXPORT void jgdt_tracy_shared_lock_custom_name(uint64_t lockPtr, const char* name) {
    if (lockPtr == 0ULL || name == nullptr) {
        return;
    }
    ___tracy_custom_name_shared_lockable_ctx(
        reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr)), name, std::strlen(name));
}

JNIEXPORT void jgdt_tracy_gpu_new_context(
    int64_t gpuTime, float period, int32_t contextId, int32_t flags, int32_t type) {
    struct ___tracy_gpu_new_context_data data{};
    data.gpuTime = gpuTime;
    data.period = period;
    data.context = static_cast<uint8_t>(contextId);
    data.flags = static_cast<uint8_t>(flags);
    data.type = static_cast<uint8_t>(type);
    ___tracy_emit_gpu_new_context(data);
}

JNIEXPORT void jgdt_tracy_gpu_context_name(int32_t contextId, const char* name) {
    if (name == nullptr) {
        return;
    }
    struct ___tracy_gpu_context_name_data data{};
    data.context = static_cast<uint8_t>(contextId);
    data.name = name;
    data.len = static_cast<uint16_t>(std::strlen(name));
    ___tracy_emit_gpu_context_name(data);
}

JNIEXPORT void jgdt_tracy_gpu_zone_begin(uint64_t srcLocPtr, int32_t queryId, int32_t contextId) {
    const ___tracy_source_location_data* srcloc = as_srcloc(static_cast<jlong>(srcLocPtr));
    if (srcloc == nullptr) {
        return;
    }
    struct ___tracy_gpu_zone_begin_data data{};
    data.srcloc = static_cast<uint64_t>(reinterpret_cast<uintptr_t>(srcloc));
    data.queryId = static_cast<uint16_t>(queryId);
    data.context = static_cast<uint8_t>(contextId);
    ___tracy_emit_gpu_zone_begin(data);
}

JNIEXPORT void jgdt_tracy_gpu_zone_end(int32_t queryId, int32_t contextId) {
    struct ___tracy_gpu_zone_end_data data{};
    data.queryId = static_cast<uint16_t>(queryId);
    data.context = static_cast<uint8_t>(contextId);
    ___tracy_emit_gpu_zone_end(data);
}

JNIEXPORT void jgdt_tracy_gpu_time(int64_t gpuTime, int32_t queryId, int32_t contextId) {
    struct ___tracy_gpu_time_data data{};
    data.gpuTime = gpuTime;
    data.queryId = static_cast<uint16_t>(queryId);
    data.context = static_cast<uint8_t>(contextId);
    ___tracy_emit_gpu_time(data);
}

JNIEXPORT void jgdt_tracy_gpu_calibration(int64_t gpuTime, int64_t cpuDelta, int32_t contextId) {
    struct ___tracy_gpu_calibration_data data{};
    data.gpuTime = gpuTime;
    data.cpuDelta = cpuDelta;
    data.context = static_cast<uint8_t>(contextId);
    ___tracy_emit_gpu_calibration(data);
}

JNIEXPORT void jgdt_tracy_gpu_time_sync(int64_t gpuTime, int32_t contextId) {
    struct ___tracy_gpu_time_sync_data data{};
    data.gpuTime = gpuTime;
    data.context = static_cast<uint8_t>(contextId);
    ___tracy_emit_gpu_time_sync(data);
}

// ---- Standard JNI entry points ----

JNIEXPORT jboolean JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeIsConnected
  (JNIEnv* env, jclass cls) {
    (void)env;
    (void)cls;
    return ___tracy_connected() != 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeGetTime
  (JNIEnv* env, jclass cls) {
    (void)env;
    (void)cls;
    return static_cast<jlong>(___tracy_get_time());
}

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeInternString
  (JNIEnv* env, jclass cls, jstring value) {
    (void)cls;
    if (value == nullptr) {
        return 0;
    }
    const char* utf = env->GetStringUTFChars(value, nullptr);
    if (utf == nullptr) {
        return 0;
    }
    const char* interned = intern_cstr(utf);
    env->ReleaseStringUTFChars(value, utf);
    return static_cast<jlong>(reinterpret_cast<uintptr_t>(interned));
}

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeAllocSourceLocation
  (JNIEnv* env, jclass cls, jstring name, jstring function, jstring file, jint line, jint color) {
    (void)cls;
    auto owned = std::make_unique<OwnedSourceLocation>();

    if (name != nullptr) {
        const char* utf = env->GetStringUTFChars(name, nullptr);
        if (utf != nullptr) {
            owned->name = utf;
            env->ReleaseStringUTFChars(name, utf);
        }
    }
    if (function != nullptr) {
        const char* utf = env->GetStringUTFChars(function, nullptr);
        if (utf != nullptr) {
            owned->function = utf;
            env->ReleaseStringUTFChars(function, utf);
        }
    }
    if (file != nullptr) {
        const char* utf = env->GetStringUTFChars(file, nullptr);
        if (utf != nullptr) {
            owned->file = utf;
            env->ReleaseStringUTFChars(file, utf);
        }
    }

    owned->data.name = owned->name.empty() ? nullptr : owned->name.c_str();
    owned->data.function = owned->function.c_str();
    owned->data.file = owned->file.c_str();
    owned->data.line = static_cast<uint32_t>(line);
    owned->data.color = static_cast<uint32_t>(color);

    const ___tracy_source_location_data* ptr = &owned->data;
    {
        std::lock_guard<std::mutex> lock(g_srcloc_mutex);
        g_srclocs.push_back(std::move(owned));
    }
    return static_cast<jlong>(reinterpret_cast<uintptr_t>(ptr));
}

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeZoneBeginRaw
  (JNIEnv* env, jclass cls, jlong srcLocPtr) {
    (void)env;
    (void)cls;
    return static_cast<jlong>(jgdt_tracy_zone_begin_raw(static_cast<uint64_t>(srcLocPtr)));
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeZoneEndRaw
  (JNIEnv* env, jclass cls, jlong token) {
    (void)env;
    (void)cls;
    jgdt_tracy_zone_end_raw(static_cast<uint64_t>(token));
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeZoneBegin
  (JNIEnv* env, jclass cls, jlong srcLocPtr, jboolean active, jlongArray outCtx2) {
    (void)cls;
    const ___tracy_source_location_data* srcloc = as_srcloc(srcLocPtr);
    if (srcloc == nullptr || outCtx2 == nullptr) {
        return;
    }
    TracyCZoneCtx ctx = ___tracy_emit_zone_begin(srcloc, active == JNI_TRUE ? 1 : 0);
    jlong buf[2];
    buf[0] = (static_cast<jlong>(static_cast<uint64_t>(ctx.id)) << 32)
        | static_cast<jlong>(ctx.active != 0 ? 1 : 0);
#ifdef TRACY_ON_DEMAND
    buf[1] = static_cast<jlong>(ctx.connectionId);
#else
    buf[1] = 0;
#endif
    env->SetLongArrayRegion(outCtx2, 0, 2, buf);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeZoneEnd
  (JNIEnv* env, jclass cls, jint id, jboolean active, jlong connectionId) {
    (void)env;
    (void)cls;
    ___tracy_emit_zone_end(make_zone_ctx(id, active, connectionId));
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeZoneText
  (JNIEnv* env, jclass cls, jint id, jboolean active, jlong connectionId, jstring text) {
    (void)cls;
    if (text == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(text, nullptr);
    if (utf != nullptr) {
        ___tracy_emit_zone_text(make_zone_ctx(id, active, connectionId), utf, std::strlen(utf));
        env->ReleaseStringUTFChars(text, utf);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeZoneName
  (JNIEnv* env, jclass cls, jint id, jboolean active, jlong connectionId, jstring name) {
    (void)cls;
    if (name == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    if (utf != nullptr) {
        ___tracy_emit_zone_name(make_zone_ctx(id, active, connectionId), utf, std::strlen(utf));
        env->ReleaseStringUTFChars(name, utf);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeZoneColor
  (JNIEnv* env, jclass cls, jint id, jboolean active, jlong connectionId, jint color) {
    (void)env;
    (void)cls;
    ___tracy_emit_zone_color(make_zone_ctx(id, active, connectionId), static_cast<uint32_t>(color));
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeZoneValue
  (JNIEnv* env, jclass cls, jint id, jboolean active, jlong connectionId, jlong value) {
    (void)env;
    (void)cls;
    ___tracy_emit_zone_value(make_zone_ctx(id, active, connectionId), static_cast<uint64_t>(value));
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeFrameMark
  (JNIEnv* env, jclass cls, jstring name) {
    (void)cls;
    if (name == nullptr) {
        ___tracy_emit_frame_mark(nullptr);
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    const char* interned = intern_cstr(utf);
    if (utf != nullptr) {
        env->ReleaseStringUTFChars(name, utf);
    }
    ___tracy_emit_frame_mark(interned);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeFrameMarkPtr
  (JNIEnv* env, jclass cls, jlong namePtr) {
    (void)env;
    (void)cls;
    ___tracy_emit_frame_mark(as_interned_ptr(namePtr));
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeFrameMarkStart
  (JNIEnv* env, jclass cls, jstring name) {
    (void)cls;
    if (name == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    const char* interned = intern_cstr(utf);
    if (utf != nullptr) {
        env->ReleaseStringUTFChars(name, utf);
    }
    ___tracy_emit_frame_mark_start(interned);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeFrameMarkStartPtr
  (JNIEnv* env, jclass cls, jlong namePtr) {
    (void)env;
    (void)cls;
    const char* name = as_interned_ptr(namePtr);
    if (name != nullptr) {
        ___tracy_emit_frame_mark_start(name);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeFrameMarkEnd
  (JNIEnv* env, jclass cls, jstring name) {
    (void)cls;
    if (name == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    const char* interned = intern_cstr(utf);
    if (utf != nullptr) {
        env->ReleaseStringUTFChars(name, utf);
    }
    ___tracy_emit_frame_mark_end(interned);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeFrameMarkEndPtr
  (JNIEnv* env, jclass cls, jlong namePtr) {
    (void)env;
    (void)cls;
    const char* name = as_interned_ptr(namePtr);
    if (name != nullptr) {
        ___tracy_emit_frame_mark_end(name);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeFrameImagePtr
  (JNIEnv* env, jclass cls, jlong ptr, jint width, jint height, jint offset, jboolean flip) {
    (void)env;
    (void)cls;
    if (ptr == 0 || width <= 0 || height <= 0) {
        return;
    }
    ___tracy_emit_frame_image(
        reinterpret_cast<const void*>(static_cast<uintptr_t>(ptr)),
        static_cast<uint16_t>(width),
        static_cast<uint16_t>(height),
        static_cast<uint8_t>(offset),
        flip == JNI_TRUE ? 1 : 0
    );
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeFrameImageBuffer
  (JNIEnv* env, jclass cls, jobject directBuf, jint width, jint height, jint offset, jboolean flip) {
    (void)cls;
    if (directBuf == nullptr || width <= 0 || height <= 0) {
        return;
    }
    void* addr = env->GetDirectBufferAddress(directBuf);
    jlong cap = env->GetDirectBufferCapacity(directBuf);
    jlong required = static_cast<jlong>(width) * static_cast<jlong>(height) * 4LL;
    if (addr == nullptr || cap < required) {
        return;
    }
    ___tracy_emit_frame_image(
        addr,
        static_cast<uint16_t>(width),
        static_cast<uint16_t>(height),
        static_cast<uint8_t>(offset),
        flip == JNI_TRUE ? 1 : 0
    );
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeFrameImageBytes
  (JNIEnv* env, jclass cls, jbyteArray rgbaBytes, jint width, jint height, jint offset, jboolean flip) {
    (void)cls;
    if (rgbaBytes == nullptr || width <= 0 || height <= 0) {
        return;
    }
    jsize len = env->GetArrayLength(rgbaBytes);
    jlong required = static_cast<jlong>(width) * static_cast<jlong>(height) * 4LL;
    if (static_cast<jlong>(len) < required) {
        return;
    }
    jbyte* ptr = env->GetByteArrayElements(rgbaBytes, nullptr);
    if (ptr != nullptr) {
        ___tracy_emit_frame_image(
            ptr,
            static_cast<uint16_t>(width),
            static_cast<uint16_t>(height),
            static_cast<uint8_t>(offset),
            flip == JNI_TRUE ? 1 : 0
        );
        env->ReleaseByteArrayElements(rgbaBytes, ptr, JNI_ABORT);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativePlotDouble
  (JNIEnv* env, jclass cls, jstring name, jdouble value) {
    (void)cls;
    if (name == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    const char* interned = intern_cstr(utf);
    if (utf != nullptr) {
        env->ReleaseStringUTFChars(name, utf);
    }
    ___tracy_emit_plot(interned, static_cast<double>(value));
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativePlotDoublePtr
  (JNIEnv* env, jclass cls, jlong namePtr, jdouble value) {
    (void)env;
    (void)cls;
    jgdt_tracy_plot_double_ptr(static_cast<uint64_t>(namePtr), static_cast<double>(value));
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativePlotFloat
  (JNIEnv* env, jclass cls, jstring name, jfloat value) {
    (void)cls;
    if (name == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    const char* interned = intern_cstr(utf);
    if (utf != nullptr) {
        env->ReleaseStringUTFChars(name, utf);
    }
    ___tracy_emit_plot_float(interned, static_cast<float>(value));
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativePlotFloatPtr
  (JNIEnv* env, jclass cls, jlong namePtr, jfloat value) {
    (void)env;
    (void)cls;
    jgdt_tracy_plot_float_ptr(static_cast<uint64_t>(namePtr), static_cast<float>(value));
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativePlotLong
  (JNIEnv* env, jclass cls, jstring name, jlong value) {
    (void)cls;
    if (name == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    const char* interned = intern_cstr(utf);
    if (utf != nullptr) {
        env->ReleaseStringUTFChars(name, utf);
    }
    ___tracy_emit_plot_int(interned, static_cast<int64_t>(value));
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativePlotLongPtr
  (JNIEnv* env, jclass cls, jlong namePtr, jlong value) {
    (void)env;
    (void)cls;
    jgdt_tracy_plot_long_ptr(static_cast<uint64_t>(namePtr), static_cast<int64_t>(value));
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativePlotConfig
  (JNIEnv* env, jclass cls, jstring name, jint format, jboolean step, jboolean fill, jint color) {
    (void)cls;
    if (name == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    const char* interned = intern_cstr(utf);
    if (utf != nullptr) {
        env->ReleaseStringUTFChars(name, utf);
    }
    ___tracy_emit_plot_config(
        interned,
        static_cast<int32_t>(format),
        step == JNI_TRUE ? 1 : 0,
        fill == JNI_TRUE ? 1 : 0,
        static_cast<uint32_t>(color)
    );
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativePlotConfigPtr
  (JNIEnv* env, jclass cls, jlong namePtr, jint format, jboolean step, jboolean fill, jint color) {
    (void)env;
    (void)cls;
    const char* name = as_interned_ptr(namePtr);
    if (name != nullptr) {
        ___tracy_emit_plot_config(
            name,
            static_cast<int32_t>(format),
            step == JNI_TRUE ? 1 : 0,
            fill == JNI_TRUE ? 1 : 0,
            static_cast<uint32_t>(color)
        );
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeMessage
  (JNIEnv* env, jclass cls, jstring text, jint color) {
    (void)cls;
    if (text == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(text, nullptr);
    if (utf != nullptr) {
        ___tracy_emit_logString(
            TracyMessageSeverityInfo,
            static_cast<int32_t>(color),
            0,
            std::strlen(utf),
            utf
        );
        env->ReleaseStringUTFChars(text, utf);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeMessageSeverity
  (JNIEnv* env, jclass cls, jint severity, jstring text, jint color) {
    (void)cls;
    if (text == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(text, nullptr);
    if (utf != nullptr) {
        ___tracy_emit_logString(
            static_cast<int8_t>(severity),
            static_cast<int32_t>(color),
            0,
            std::strlen(utf),
            utf
        );
        env->ReleaseStringUTFChars(text, utf);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeAppInfo
  (JNIEnv* env, jclass cls, jstring text) {
    (void)cls;
    if (text == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(text, nullptr);
    if (utf != nullptr) {
        ___tracy_emit_message_appinfo(utf, std::strlen(utf));
        env->ReleaseStringUTFChars(text, utf);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeSetThreadName
  (JNIEnv* env, jclass cls, jstring name) {
    (void)cls;
    if (name == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    if (utf != nullptr) {
        ___tracy_set_thread_name(utf);
        env->ReleaseStringUTFChars(name, utf);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeFiberEnter
  (JNIEnv* env, jclass cls, jstring name) {
    (void)cls;
    if (name == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    const char* interned = intern_cstr(utf);
    if (utf != nullptr) {
        env->ReleaseStringUTFChars(name, utf);
    }
    ___tracy_fiber_enter(interned);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeFiberLeave
  (JNIEnv* env, jclass cls) {
    (void)env;
    (void)cls;
    ___tracy_fiber_leave();
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeMemoryAlloc
  (JNIEnv* env, jclass cls, jlong ptr, jlong size) {
    (void)env;
    (void)cls;
    if (ptr != 0 && size >= 0) {
        ___tracy_emit_memory_alloc(reinterpret_cast<const void*>(static_cast<uintptr_t>(ptr)), static_cast<size_t>(size));
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeMemoryFree
  (JNIEnv* env, jclass cls, jlong ptr) {
    (void)env;
    (void)cls;
    if (ptr != 0) {
        ___tracy_emit_memory_free(reinterpret_cast<const void*>(static_cast<uintptr_t>(ptr)));
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeMemoryAllocNamed
  (JNIEnv* env, jclass cls, jlong ptr, jlong size, jstring name) {
    (void)cls;
    if (ptr == 0 || size < 0 || name == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    const char* interned = intern_cstr(utf);
    if (utf != nullptr) {
        env->ReleaseStringUTFChars(name, utf);
    }
    ___tracy_emit_memory_alloc_named(
        reinterpret_cast<const void*>(static_cast<uintptr_t>(ptr)),
        static_cast<size_t>(size),
        interned
    );
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeMemoryAllocNamedPtr
  (JNIEnv* env, jclass cls, jlong ptr, jlong size, jlong namePtr) {
    (void)env;
    (void)cls;
    if (ptr != 0 && size >= 0) {
        jgdt_tracy_memory_alloc_named_ptr(
            static_cast<uint64_t>(ptr),
            static_cast<uint64_t>(size),
            static_cast<uint64_t>(namePtr)
        );
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeMemoryFreeNamed
  (JNIEnv* env, jclass cls, jlong ptr, jstring name) {
    (void)cls;
    if (ptr == 0 || name == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    const char* interned = intern_cstr(utf);
    if (utf != nullptr) {
        env->ReleaseStringUTFChars(name, utf);
    }
    ___tracy_emit_memory_free_named(
        reinterpret_cast<const void*>(static_cast<uintptr_t>(ptr)),
        interned
    );
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeMemoryFreeNamedPtr
  (JNIEnv* env, jclass cls, jlong ptr, jlong namePtr) {
    (void)env;
    (void)cls;
    jgdt_tracy_memory_free_named_ptr(static_cast<uint64_t>(ptr), static_cast<uint64_t>(namePtr));
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeMemoryDiscard
  (JNIEnv* env, jclass cls, jstring name) {
    (void)cls;
    if (name == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    const char* interned = intern_cstr(utf);
    if (utf != nullptr) {
        env->ReleaseStringUTFChars(name, utf);
    }
    ___tracy_emit_memory_discard(interned);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeMemoryDiscardPtr
  (JNIEnv* env, jclass cls, jlong namePtr) {
    (void)env;
    (void)cls;
    const char* name = as_interned_ptr(namePtr);
    if (name != nullptr) {
        ___tracy_emit_memory_discard(name);
    }
}

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeLockAnnounce
  (JNIEnv* env, jclass cls, jlong srcLocPtr) {
    (void)env;
    (void)cls;
    const ___tracy_source_location_data* srcloc = as_srcloc(srcLocPtr);
    if (srcloc == nullptr) {
        return 0;
    }
    return static_cast<jlong>(reinterpret_cast<uintptr_t>(___tracy_announce_lockable_ctx(srcloc)));
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeLockTerminate
  (JNIEnv* env, jclass cls, jlong lockPtr) {
    (void)env;
    (void)cls;
    if (lockPtr != 0) {
        ___tracy_terminate_lockable_ctx(reinterpret_cast<TracyCLockCtx>(static_cast<uintptr_t>(lockPtr)));
    }
}

JNIEXPORT jboolean JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeLockBeforeLock
  (JNIEnv* env, jclass cls, jlong lockPtr) {
    (void)env;
    (void)cls;
    if (lockPtr == 0) {
        return JNI_FALSE;
    }
    return ___tracy_before_lock_lockable_ctx(reinterpret_cast<TracyCLockCtx>(static_cast<uintptr_t>(lockPtr))) != 0
        ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeLockAfterLock
  (JNIEnv* env, jclass cls, jlong lockPtr) {
    (void)env;
    (void)cls;
    if (lockPtr != 0) {
        ___tracy_after_lock_lockable_ctx(reinterpret_cast<TracyCLockCtx>(static_cast<uintptr_t>(lockPtr)));
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeLockBeforeUnlock
  (JNIEnv* env, jclass cls, jlong lockPtr) {
    (void)env;
    (void)cls;
    if (lockPtr != 0) {
        ___tracy_before_unlock_lockable_ctx(reinterpret_cast<TracyCLockCtx>(static_cast<uintptr_t>(lockPtr)));
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeLockAfterTryLock
  (JNIEnv* env, jclass cls, jlong lockPtr, jboolean acquired) {
    (void)env;
    (void)cls;
    if (lockPtr != 0) {
        ___tracy_after_try_lock_lockable_ctx(
            reinterpret_cast<TracyCLockCtx>(static_cast<uintptr_t>(lockPtr)),
            acquired == JNI_TRUE ? 1 : 0
        );
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeLockCustomName
  (JNIEnv* env, jclass cls, jlong lockPtr, jstring name) {
    (void)cls;
    if (lockPtr == 0 || name == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    if (utf != nullptr) {
        ___tracy_custom_name_lockable_ctx(
            reinterpret_cast<TracyCLockCtx>(static_cast<uintptr_t>(lockPtr)),
            utf,
            std::strlen(utf)
        );
        env->ReleaseStringUTFChars(name, utf);
    }
}

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeSharedLockAnnounce
  (JNIEnv* env, jclass cls, jlong srcLocPtr) {
    (void)env;
    (void)cls;
    const ___tracy_source_location_data* srcloc = as_srcloc(srcLocPtr);
    if (srcloc == nullptr) {
        return 0;
    }
    return static_cast<jlong>(reinterpret_cast<uintptr_t>(___tracy_announce_shared_lockable_ctx(srcloc)));
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeSharedLockTerminate
  (JNIEnv* env, jclass cls, jlong lockPtr) {
    (void)env;
    (void)cls;
    if (lockPtr != 0) {
        ___tracy_terminate_shared_lockable_ctx(reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr)));
    }
}

JNIEXPORT jboolean JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeSharedLockBeforeLock
  (JNIEnv* env, jclass cls, jlong lockPtr) {
    (void)env;
    (void)cls;
    if (lockPtr == 0) {
        return JNI_FALSE;
    }
    return ___tracy_before_lock_shared_lockable_ctx(
        reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr))
    ) != 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeSharedLockAfterLock
  (JNIEnv* env, jclass cls, jlong lockPtr) {
    (void)env;
    (void)cls;
    if (lockPtr != 0) {
        ___tracy_after_lock_shared_lockable_ctx(reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr)));
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeSharedLockBeforeUnlock
  (JNIEnv* env, jclass cls, jlong lockPtr) {
    (void)env;
    (void)cls;
    if (lockPtr != 0) {
        ___tracy_before_unlock_shared_lockable_ctx(reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr)));
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeSharedLockAfterTryLock
  (JNIEnv* env, jclass cls, jlong lockPtr, jboolean acquired) {
    (void)env;
    (void)cls;
    if (lockPtr != 0) {
        ___tracy_after_try_lock_shared_lockable_ctx(
            reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr)),
            acquired == JNI_TRUE ? 1 : 0
        );
    }
}

JNIEXPORT jboolean JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeSharedLockBeforeSharedLock
  (JNIEnv* env, jclass cls, jlong lockPtr) {
    (void)env;
    (void)cls;
    if (lockPtr == 0) {
        return JNI_FALSE;
    }
    return ___tracy_before_lock_shared_shared_lockable_ctx(
        reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr))
    ) != 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeSharedLockAfterSharedLock
  (JNIEnv* env, jclass cls, jlong lockPtr) {
    (void)env;
    (void)cls;
    if (lockPtr != 0) {
        ___tracy_after_lock_shared_shared_lockable_ctx(
            reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr))
        );
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeSharedLockBeforeSharedUnlock
  (JNIEnv* env, jclass cls, jlong lockPtr) {
    (void)env;
    (void)cls;
    if (lockPtr != 0) {
        ___tracy_before_unlock_shared_shared_lockable_ctx(
            reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr))
        );
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeSharedLockAfterTrySharedLock
  (JNIEnv* env, jclass cls, jlong lockPtr, jboolean acquired) {
    (void)env;
    (void)cls;
    if (lockPtr != 0) {
        ___tracy_after_try_lock_shared_shared_lockable_ctx(
            reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr)),
            acquired == JNI_TRUE ? 1 : 0
        );
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeSharedLockCustomName
  (JNIEnv* env, jclass cls, jlong lockPtr, jstring name) {
    (void)cls;
    if (lockPtr == 0 || name == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    if (utf != nullptr) {
        ___tracy_custom_name_shared_lockable_ctx(
            reinterpret_cast<TracyCSharedLockCtx>(static_cast<uintptr_t>(lockPtr)),
            utf,
            std::strlen(utf)
        );
        env->ReleaseStringUTFChars(name, utf);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeGpuNewContext
  (JNIEnv* env, jclass cls, jlong gpuTime, jfloat period, jbyte contextId, jbyte flags, jbyte type) {
    (void)env;
    (void)cls;
    struct ___tracy_gpu_new_context_data data{};
    data.gpuTime = static_cast<int64_t>(gpuTime);
    data.period = static_cast<float>(period);
    data.context = static_cast<uint8_t>(contextId);
    data.flags = static_cast<uint8_t>(flags);
    data.type = static_cast<uint8_t>(type);
    ___tracy_emit_gpu_new_context(data);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeGpuContextName
  (JNIEnv* env, jclass cls, jbyte contextId, jstring name) {
    (void)cls;
    if (name == nullptr) {
        return;
    }
    const char* utf = env->GetStringUTFChars(name, nullptr);
    if (utf != nullptr) {
        struct ___tracy_gpu_context_name_data data{};
        data.context = static_cast<uint8_t>(contextId);
        data.name = utf;
        data.len = static_cast<uint16_t>(std::strlen(utf));
        ___tracy_emit_gpu_context_name(data);
        env->ReleaseStringUTFChars(name, utf);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeGpuZoneBegin
  (JNIEnv* env, jclass cls, jlong srcLocPtr, jshort queryId, jbyte contextId) {
    (void)env;
    (void)cls;
    const ___tracy_source_location_data* srcloc = as_srcloc(srcLocPtr);
    if (srcloc == nullptr) {
        return;
    }
    struct ___tracy_gpu_zone_begin_data data{};
    data.srcloc = static_cast<uint64_t>(reinterpret_cast<uintptr_t>(srcloc));
    data.queryId = static_cast<uint16_t>(queryId);
    data.context = static_cast<uint8_t>(contextId);
    ___tracy_emit_gpu_zone_begin(data);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeGpuZoneEnd
  (JNIEnv* env, jclass cls, jshort queryId, jbyte contextId) {
    (void)env;
    (void)cls;
    struct ___tracy_gpu_zone_end_data data{};
    data.queryId = static_cast<uint16_t>(queryId);
    data.context = static_cast<uint8_t>(contextId);
    ___tracy_emit_gpu_zone_end(data);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeGpuTime
  (JNIEnv* env, jclass cls, jlong gpuTime, jshort queryId, jbyte contextId) {
    (void)env;
    (void)cls;
    struct ___tracy_gpu_time_data data{};
    data.gpuTime = static_cast<int64_t>(gpuTime);
    data.queryId = static_cast<uint16_t>(queryId);
    data.context = static_cast<uint8_t>(contextId);
    ___tracy_emit_gpu_time(data);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeGpuCalibration
  (JNIEnv* env, jclass cls, jlong gpuTime, jlong cpuDelta, jbyte contextId) {
    (void)env;
    (void)cls;
    struct ___tracy_gpu_calibration_data data{};
    data.gpuTime = static_cast<int64_t>(gpuTime);
    data.cpuDelta = static_cast<int64_t>(cpuDelta);
    data.context = static_cast<uint8_t>(contextId);
    ___tracy_emit_gpu_calibration(data);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_tracy_TracyNatives_nativeGpuTimeSync
  (JNIEnv* env, jclass cls, jlong gpuTime, jbyte contextId) {
    (void)env;
    (void)cls;
    struct ___tracy_gpu_time_sync_data data{};
    data.gpuTime = static_cast<int64_t>(gpuTime);
    data.context = static_cast<uint8_t>(contextId);
    ___tracy_emit_gpu_time_sync(data);
}

} // extern "C"
