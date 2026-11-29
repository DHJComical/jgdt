#ifndef JGDT_TRACY_H
#define JGDT_TRACY_H

#include <stdint.h>
#include "jgdt_export.h"

#ifdef __cplusplus
extern "C" {
#endif

/* Plain-C ABI for jgdt_tracy: consumed by the Java 22+ Panama FFM fast path
 * and by the thin JNI shell in jgdt_tracy_jni.c. No JNI types appear here.
 *
 * *_utf8 entry points intern their string argument internally (Tracy retains
 * the pointer for the lifetime of the profiler session), so transient
 * GetStringUTFChars memory can be released immediately after the call. */

JGDT_EXPORT uint64_t jgdt_tracy_zone_begin_raw(uint64_t srcLocPtr);
JGDT_EXPORT void jgdt_tracy_zone_end_raw(uint64_t token);
JGDT_EXPORT void jgdt_tracy_plot_double_ptr(uint64_t namePtr, double value);
JGDT_EXPORT void jgdt_tracy_plot_float_ptr(uint64_t namePtr, float value);
JGDT_EXPORT void jgdt_tracy_plot_long_ptr(uint64_t namePtr, int64_t value);
JGDT_EXPORT void jgdt_tracy_memory_alloc_named_ptr(uint64_t ptr, uint64_t size, uint64_t namePtr);
JGDT_EXPORT void jgdt_tracy_memory_free_named_ptr(uint64_t ptr, uint64_t namePtr);
JGDT_EXPORT void jgdt_tracy_frame_mark_ptr(uint64_t namePtr);
JGDT_EXPORT int32_t jgdt_tracy_is_connected(void);
JGDT_EXPORT int64_t jgdt_tracy_get_time(void);
JGDT_EXPORT uint64_t jgdt_tracy_intern_string_utf8(const char* value);
JGDT_EXPORT uint64_t jgdt_tracy_alloc_source_location_utf8(
    const char* name, const char* function, const char* file, int32_t line, int32_t color);
JGDT_EXPORT void jgdt_tracy_zone_begin(uint64_t srcLocPtr, int32_t active, uint64_t* outCtx2);
JGDT_EXPORT void jgdt_tracy_zone_end(int32_t id, int32_t active, uint64_t connectionId);
JGDT_EXPORT void jgdt_tracy_zone_text(int32_t id, int32_t active, uint64_t connectionId, const char* text);
JGDT_EXPORT void jgdt_tracy_zone_name(int32_t id, int32_t active, uint64_t connectionId, const char* name);
JGDT_EXPORT void jgdt_tracy_zone_color(int32_t id, int32_t active, uint64_t connectionId, int32_t color);
JGDT_EXPORT void jgdt_tracy_zone_value(int32_t id, int32_t active, uint64_t connectionId, uint64_t value);
JGDT_EXPORT void jgdt_tracy_frame_mark_utf8(const char* name);
JGDT_EXPORT void jgdt_tracy_frame_mark_start_utf8(const char* name);
JGDT_EXPORT void jgdt_tracy_frame_mark_end_utf8(const char* name);
JGDT_EXPORT void jgdt_tracy_frame_mark_start_ptr(uint64_t namePtr);
JGDT_EXPORT void jgdt_tracy_frame_mark_end_ptr(uint64_t namePtr);
JGDT_EXPORT void jgdt_tracy_frame_image_ptr(
    uint64_t ptr, int32_t width, int32_t height, int32_t offset, int32_t flip);
JGDT_EXPORT void jgdt_tracy_plot_double_utf8(const char* name, double value);
JGDT_EXPORT void jgdt_tracy_plot_float_utf8(const char* name, float value);
JGDT_EXPORT void jgdt_tracy_plot_long_utf8(const char* name, int64_t value);
JGDT_EXPORT void jgdt_tracy_plot_config_utf8(
    const char* name, int32_t format, int32_t step, int32_t fill, int32_t color);
JGDT_EXPORT void jgdt_tracy_plot_config_ptr(
    uint64_t namePtr, int32_t format, int32_t step, int32_t fill, int32_t color);
JGDT_EXPORT void jgdt_tracy_message_utf8(const char* text, int32_t color);
JGDT_EXPORT void jgdt_tracy_message_severity_utf8(int32_t severity, const char* text, int32_t color);
JGDT_EXPORT void jgdt_tracy_app_info_utf8(const char* text);
JGDT_EXPORT void jgdt_tracy_set_thread_name_utf8(const char* name);
JGDT_EXPORT void jgdt_tracy_fiber_enter_utf8(const char* name);
JGDT_EXPORT void jgdt_tracy_fiber_leave(void);
JGDT_EXPORT void jgdt_tracy_memory_alloc(uint64_t ptr, int64_t size);
JGDT_EXPORT void jgdt_tracy_memory_free(uint64_t ptr);
JGDT_EXPORT void jgdt_tracy_memory_alloc_named_utf8(uint64_t ptr, int64_t size, const char* name);
JGDT_EXPORT void jgdt_tracy_memory_free_named_utf8(uint64_t ptr, const char* name);
JGDT_EXPORT void jgdt_tracy_memory_discard_utf8(const char* name);
JGDT_EXPORT void jgdt_tracy_memory_discard_ptr(uint64_t namePtr);
JGDT_EXPORT uint64_t jgdt_tracy_lock_announce(uint64_t srcLocPtr);
JGDT_EXPORT void jgdt_tracy_lock_terminate(uint64_t lockPtr);
JGDT_EXPORT int32_t jgdt_tracy_lock_before_lock(uint64_t lockPtr);
JGDT_EXPORT void jgdt_tracy_lock_after_lock(uint64_t lockPtr);
JGDT_EXPORT void jgdt_tracy_lock_before_unlock(uint64_t lockPtr);
JGDT_EXPORT void jgdt_tracy_lock_after_try_lock(uint64_t lockPtr, int32_t acquired);
JGDT_EXPORT void jgdt_tracy_lock_custom_name(uint64_t lockPtr, const char* name);
JGDT_EXPORT uint64_t jgdt_tracy_shared_lock_announce(uint64_t srcLocPtr);
JGDT_EXPORT void jgdt_tracy_shared_lock_terminate(uint64_t lockPtr);
JGDT_EXPORT int32_t jgdt_tracy_shared_lock_before_lock(uint64_t lockPtr);
JGDT_EXPORT void jgdt_tracy_shared_lock_after_lock(uint64_t lockPtr);
JGDT_EXPORT void jgdt_tracy_shared_lock_before_unlock(uint64_t lockPtr);
JGDT_EXPORT void jgdt_tracy_shared_lock_after_try_lock(uint64_t lockPtr, int32_t acquired);
JGDT_EXPORT int32_t jgdt_tracy_shared_lock_before_shared_lock(uint64_t lockPtr);
JGDT_EXPORT void jgdt_tracy_shared_lock_after_shared_lock(uint64_t lockPtr);
JGDT_EXPORT void jgdt_tracy_shared_lock_before_shared_unlock(uint64_t lockPtr);
JGDT_EXPORT void jgdt_tracy_shared_lock_after_try_shared_lock(uint64_t lockPtr, int32_t acquired);
JGDT_EXPORT void jgdt_tracy_shared_lock_custom_name(uint64_t lockPtr, const char* name);
JGDT_EXPORT void jgdt_tracy_gpu_new_context(
    int64_t gpuTime, float period, int32_t contextId, int32_t flags, int32_t type);
JGDT_EXPORT void jgdt_tracy_gpu_context_name(int32_t contextId, const char* name);
JGDT_EXPORT void jgdt_tracy_gpu_zone_begin(uint64_t srcLocPtr, int32_t queryId, int32_t contextId);
JGDT_EXPORT void jgdt_tracy_gpu_zone_end(int32_t queryId, int32_t contextId);
JGDT_EXPORT void jgdt_tracy_gpu_time(int64_t gpuTime, int32_t queryId, int32_t contextId);
JGDT_EXPORT void jgdt_tracy_gpu_calibration(int64_t gpuTime, int64_t cpuDelta, int32_t contextId);
JGDT_EXPORT void jgdt_tracy_gpu_time_sync(int64_t gpuTime, int32_t contextId);

#ifdef __cplusplus
} /* extern "C" */
#endif

#endif /* JGDT_TRACY_H */
