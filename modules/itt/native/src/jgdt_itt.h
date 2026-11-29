#ifndef JGDT_ITT_H
#define JGDT_ITT_H

#include <stdint.h>
#include "jgdt_export.h"

#ifdef __cplusplus
extern "C" {
#endif

/* Plain-C ABI for jgdt_itt: consumed by the Java 22+ Panama FFM fast path and
 * by the thin JNI shell in jgdt_itt_jni.c. No JNI types appear here. */

JGDT_EXPORT void jgdt_itt_task_begin(uint64_t domainHandle, uint64_t stringHandle);
JGDT_EXPORT void jgdt_itt_task_end(uint64_t domainHandle);
JGDT_EXPORT void jgdt_itt_frame_begin(uint64_t domainHandle);
JGDT_EXPORT void jgdt_itt_frame_end(uint64_t domainHandle);
JGDT_EXPORT void jgdt_itt_marker(uint64_t domainHandle, uint64_t stringHandle, int32_t scope);
JGDT_EXPORT void jgdt_itt_counter_set_long(uint64_t counterHandle, int32_t type, int64_t value);
JGDT_EXPORT void jgdt_itt_counter_set_double(uint64_t counterHandle, int32_t type, double value);
JGDT_EXPORT void jgdt_itt_counter_inc_delta(uint64_t counterHandle, uint64_t delta);
JGDT_EXPORT void jgdt_itt_counter_dec_delta(uint64_t counterHandle, uint64_t delta);
JGDT_EXPORT void jgdt_itt_set_collector_path_utf8(const char *path);
JGDT_EXPORT uint64_t jgdt_itt_domain_create_utf8(const char *name);
JGDT_EXPORT void jgdt_itt_domain_set_enabled(uint64_t domainHandle, int32_t enabled);
JGDT_EXPORT int32_t jgdt_itt_domain_is_enabled(uint64_t domainHandle);
JGDT_EXPORT uint64_t jgdt_itt_string_handle_create_utf8(const char *value);
JGDT_EXPORT uint64_t jgdt_itt_counter_create_utf8(const char *name, const char *domainName, int32_t metadataType);
JGDT_EXPORT void jgdt_itt_counter_destroy(uint64_t counterHandle);
JGDT_EXPORT void jgdt_itt_thread_set_name_utf8(const char *name);
JGDT_EXPORT void jgdt_itt_pause(void);
JGDT_EXPORT void jgdt_itt_resume(void);
JGDT_EXPORT void jgdt_itt_detach(void);

#ifdef __cplusplus
} /* extern "C" */
#endif

#endif /* JGDT_ITT_H */
