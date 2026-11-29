#ifndef JGDT_NVTX_H
#define JGDT_NVTX_H

#include <stdint.h>
#include "jgdt_export.h"

#ifdef __cplusplus
extern "C" {
#endif

/* Plain-C ABI for jgdt_nvtx: consumed by the Java 22+ Panama FFM fast path and
 * by the thin JNI shell in jgdt_nvtx_jni.c. No JNI types appear here.
 *
 * String-taking entry points come in two flavours: *_utf8 for FFM (which
 * marshals standard UTF-8 segments) and, where Windows wide APIs preserve
 * more fidelity, *_utf16 for the JNI shell (jchar units passed through
 * unchanged). */

JGDT_EXPORT int32_t jgdt_nvtx_range_pop(void);
JGDT_EXPORT int32_t jgdt_nvtx_range_push_utf8(const char *msg, int32_t argbColor, int32_t category);
JGDT_EXPORT uint64_t jgdt_nvtx_range_start_utf8(const char *msg, int32_t argbColor, int32_t category);
JGDT_EXPORT void jgdt_nvtx_range_end(uint64_t rangeId);
JGDT_EXPORT void jgdt_nvtx_mark_utf8(const char *msg, int32_t argbColor, int32_t category);
JGDT_EXPORT void jgdt_nvtx_name_category_utf8(int32_t category, const char *name);
JGDT_EXPORT void jgdt_nvtx_name_current_thread_utf8(const char *name);
JGDT_EXPORT uint64_t jgdt_nvtx_domain_create_utf8(const char *name);
JGDT_EXPORT void jgdt_nvtx_domain_destroy(uint64_t domainHandle);
JGDT_EXPORT uint64_t jgdt_nvtx_domain_register_string_utf8(uint64_t domainHandle, const char *str);
JGDT_EXPORT int32_t jgdt_nvtx_domain_range_push_utf8(uint64_t domainHandle, const char *msg, int32_t argbColor, int32_t category);
JGDT_EXPORT int32_t jgdt_nvtx_domain_range_push_reg(uint64_t domainHandle, uint64_t strHandle, int32_t argbColor, int32_t category);
JGDT_EXPORT int32_t jgdt_nvtx_domain_range_pop(uint64_t domainHandle);
JGDT_EXPORT uint64_t jgdt_nvtx_domain_range_start_utf8(uint64_t domainHandle, const char *msg, int32_t argbColor, int32_t category);
JGDT_EXPORT void jgdt_nvtx_domain_range_end(uint64_t domainHandle, uint64_t rangeId);
JGDT_EXPORT void jgdt_nvtx_domain_mark_utf8(uint64_t domainHandle, const char *msg, int32_t argbColor, int32_t category);
JGDT_EXPORT void jgdt_nvtx_domain_mark_reg(uint64_t domainHandle, uint64_t strHandle, int32_t argbColor, int32_t category);
JGDT_EXPORT void jgdt_nvtx_domain_name_category_utf8(uint64_t domainHandle, int32_t category, const char *name);
JGDT_EXPORT void jgdt_nvtx_set_injection_path_utf8(const char *path);
JGDT_EXPORT void jgdt_nvtx_set_injection_path_utf16(const uint16_t *path);

#ifdef __cplusplus
} /* extern "C" */
#endif

#endif /* JGDT_NVTX_H */
