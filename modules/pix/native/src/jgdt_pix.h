#ifndef JGDT_PIX_H
#define JGDT_PIX_H

#include <stdint.h>
#include "jgdt_export.h"

#ifdef __cplusplus
extern "C" {
#endif

/* Plain-C ABI for jgdt_pix: consumed by the Java 22+ Panama FFM fast path and
 * by the thin JNI shell in jgdt_pix_jni.c. No JNI types appear here.
 *
 * PIX's capture/counter APIs take wchar_t strings, so the ABI exposes UTF-16
 * entry points (uint16_t code units, matching jchar) — the JNI shell forwards
 * GetStringChars results directly, the FFM path allocates UTF-16 segments. */

JGDT_EXPORT uint64_t jgdt_pix_attach(void);
JGDT_EXPORT uint64_t jgdt_pix_load_utf16(const uint16_t *pathUtf16);
JGDT_EXPORT int32_t jgdt_pix_load_capturer(int32_t gpuCapturer);
JGDT_EXPORT void jgdt_pix_begin_event_utf8(uint64_t handle, uint64_t color, const char *nameUtf8);
JGDT_EXPORT void jgdt_pix_end_event(uint64_t handle);
JGDT_EXPORT void jgdt_pix_set_marker_utf8(uint64_t handle, uint64_t color, const char *nameUtf8);
JGDT_EXPORT void jgdt_pix_report_counter_utf16(uint64_t handle, const uint16_t *nameUtf16, float value);
JGDT_EXPORT int32_t jgdt_pix_begin_capture_utf16(uint64_t handle, int32_t flags, const uint16_t *fileNameUtf16);
JGDT_EXPORT int32_t jgdt_pix_end_capture(uint64_t handle, int32_t discard);
JGDT_EXPORT int32_t jgdt_pix_get_capture_state(uint64_t handle);
JGDT_EXPORT int32_t jgdt_pix_gpu_capture_next_frames_utf16(uint64_t handle, const uint16_t *fileNameUtf16, int32_t numFrames);
JGDT_EXPORT int32_t jgdt_pix_set_target_window(uint64_t handle, uint64_t hwnd);

#ifdef __cplusplus
} /* extern "C" */
#endif

#endif /* JGDT_PIX_H */
