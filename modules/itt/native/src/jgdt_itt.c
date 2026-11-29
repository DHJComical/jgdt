#ifndef _POSIX_C_SOURCE
#define _POSIX_C_SOURCE 200809L
#endif

#if defined(_WIN32)
#undef UNICODE
#undef _UNICODE
#include <windows.h>
#endif

#include <stdint.h>
#include <stdlib.h>

#include "ittnotify.h"
#include "jgdt_itt.h"

JGDT_EXPORT void jgdt_itt_task_begin(uint64_t domainHandle, uint64_t stringHandle) {
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    __itt_string_handle *name = (__itt_string_handle *)(uintptr_t)stringHandle;
    if (domain != NULL && name != NULL) {
        __itt_task_begin(domain, __itt_null, __itt_null, name);
    }
}

JGDT_EXPORT void jgdt_itt_task_end(uint64_t domainHandle) {
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    if (domain != NULL) {
        __itt_task_end(domain);
    }
}

JGDT_EXPORT void jgdt_itt_frame_begin(uint64_t domainHandle) {
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    if (domain != NULL) {
        __itt_frame_begin_v3(domain, NULL);
    }
}

JGDT_EXPORT void jgdt_itt_frame_end(uint64_t domainHandle) {
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    if (domain != NULL) {
        __itt_frame_end_v3(domain, NULL);
    }
}

JGDT_EXPORT void jgdt_itt_marker(uint64_t domainHandle, uint64_t stringHandle, int32_t scope) {
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    __itt_string_handle *name = (__itt_string_handle *)(uintptr_t)stringHandle;
    if (domain != NULL && name != NULL) {
        __itt_marker(domain, __itt_null, name, (__itt_scope)scope);
    }
}

/* __itt_counter_set_value copies exactly metadata_size(type) bytes from the
 * pointer; write through a correctly-typed local so narrow counters do not
 * read garbage bits out of a wider argument. */
JGDT_EXPORT void jgdt_itt_counter_set_long(uint64_t counterHandle, int32_t type, int64_t value) {
    __itt_counter counter = (__itt_counter)(uintptr_t)counterHandle;
    if (counter == NULL) {
        return;
    }
    switch ((__itt_metadata_type)type) {
        case __itt_metadata_u64: { uint64_t v = (uint64_t)value; __itt_counter_set_value(counter, &v); } break;
        case __itt_metadata_u32: { uint32_t v = (uint32_t)value; __itt_counter_set_value(counter, &v); } break;
        case __itt_metadata_s32: { int32_t v = (int32_t)value; __itt_counter_set_value(counter, &v); } break;
        case __itt_metadata_u16: { uint16_t v = (uint16_t)value; __itt_counter_set_value(counter, &v); } break;
        case __itt_metadata_s16: { int16_t v = (int16_t)value; __itt_counter_set_value(counter, &v); } break;
        case __itt_metadata_float: { float v = (float)(double)value; __itt_counter_set_value(counter, &v); } break;
        case __itt_metadata_double: { double v = (double)value; __itt_counter_set_value(counter, &v); } break;
        default: __itt_counter_set_value(counter, &value); break;
    }
}

JGDT_EXPORT void jgdt_itt_counter_set_double(uint64_t counterHandle, int32_t type, double value) {
    __itt_counter counter = (__itt_counter)(uintptr_t)counterHandle;
    if (counter == NULL) {
        return;
    }
    switch ((__itt_metadata_type)type) {
        case __itt_metadata_float: { float v = (float)value; __itt_counter_set_value(counter, &v); } break;
        case __itt_metadata_double: __itt_counter_set_value(counter, &value); break;
        case __itt_metadata_u64: { uint64_t v = (uint64_t)value; __itt_counter_set_value(counter, &v); } break;
        case __itt_metadata_u32: { uint32_t v = (uint32_t)value; __itt_counter_set_value(counter, &v); } break;
        case __itt_metadata_s32: { int32_t v = (int32_t)value; __itt_counter_set_value(counter, &v); } break;
        case __itt_metadata_u16: { uint16_t v = (uint16_t)value; __itt_counter_set_value(counter, &v); } break;
        case __itt_metadata_s16: { int16_t v = (int16_t)value; __itt_counter_set_value(counter, &v); } break;
        default: { int64_t v = (int64_t)value; __itt_counter_set_value(counter, &v); } break;
    }
}

JGDT_EXPORT void jgdt_itt_counter_inc_delta(uint64_t counterHandle, uint64_t delta) {
    __itt_counter counter = (__itt_counter)(uintptr_t)counterHandle;
    if (counter != NULL && (int64_t)delta >= 0) {
        __itt_counter_inc_delta(counter, (unsigned long long)delta);
    }
}

JGDT_EXPORT void jgdt_itt_counter_dec_delta(uint64_t counterHandle, uint64_t delta) {
    __itt_counter counter = (__itt_counter)(uintptr_t)counterHandle;
    if (counter != NULL && (int64_t)delta >= 0) {
        __itt_counter_dec_delta(counter, (unsigned long long)delta);
    }
}

JGDT_EXPORT void jgdt_itt_set_collector_path(const jgdt_os_char_t *path) {
    if (path == NULL) {
        return;
    }
#if defined(_WIN32)
    SetEnvironmentVariableW(L"INTEL_LIBITTNOTIFY64", (const wchar_t *)path);
#else
    setenv("INTEL_LIBITTNOTIFY64", path, 1);
#endif
}

JGDT_EXPORT uint64_t jgdt_itt_domain_create_utf8(const char *name) {
    if (name == NULL) {
        return 0ULL;
    }
    __itt_domain *domain = __itt_domain_create(name);
    return (uint64_t)(uintptr_t)domain;
}

JGDT_EXPORT void jgdt_itt_domain_set_enabled(uint64_t domainHandle, int32_t enabled) {
    __itt_domain *domain = (__itt_domain *)(uintptr_t)domainHandle;
    if (domain != NULL) {
        domain->flags = enabled != 0 ? 1 : 0;
    }
}

JGDT_EXPORT int32_t jgdt_itt_domain_is_enabled(uint64_t domainHandle) {
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    return (domain != NULL && domain->flags != 0) ? 1 : 0;
}

JGDT_EXPORT uint64_t jgdt_itt_string_handle_create_utf8(const char *value) {
    if (value == NULL) {
        return 0ULL;
    }
    __itt_string_handle *sh = __itt_string_handle_create(value);
    return (uint64_t)(uintptr_t)sh;
}

JGDT_EXPORT uint64_t jgdt_itt_counter_create_utf8(const char *name, const char *domainName, int32_t metadataType) {
    if (name == NULL || domainName == NULL) {
        return 0ULL;
    }
    __itt_counter counter = __itt_counter_create_typed(name, domainName, (__itt_metadata_type)metadataType);
    return (uint64_t)(uintptr_t)counter;
}

JGDT_EXPORT void jgdt_itt_counter_destroy(uint64_t counterHandle) {
    __itt_counter counter = (__itt_counter)(uintptr_t)counterHandle;
    if (counter != NULL) {
        __itt_counter_destroy(counter);
    }
}

JGDT_EXPORT void jgdt_itt_thread_set_name_utf8(const char *name) {
    if (name != NULL) {
        __itt_thread_set_name(name);
    }
}

JGDT_EXPORT void jgdt_itt_pause(void) {
    __itt_pause();
}

JGDT_EXPORT void jgdt_itt_resume(void) {
    __itt_resume();
}

JGDT_EXPORT void jgdt_itt_detach(void) {
    __itt_detach();
}
