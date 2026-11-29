#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>

#include "jgdt_signpost.h"

#if defined(__APPLE__)
#include <dlfcn.h>
#include <pthread.h>

typedef void *jgdt_os_log_t;
typedef uint8_t jgdt_os_signpost_type_t;
typedef uint64_t jgdt_os_signpost_id_t;

#define JGDT_OS_SIGNPOST_EVENT          ((jgdt_os_signpost_type_t)0x00u)
#define JGDT_OS_SIGNPOST_INTERVAL_BEGIN ((jgdt_os_signpost_type_t)0x01u)
#define JGDT_OS_SIGNPOST_INTERVAL_END   ((jgdt_os_signpost_type_t)0x02u)
#define JGDT_OS_SIGNPOST_ID_EXCLUSIVE   ((jgdt_os_signpost_id_t)0xEEEEB0B5B2B2EEEEULL)

typedef jgdt_os_log_t (*PFN_os_log_create)(const char *subsystem, const char *category);
typedef void (*PFN_os_release)(void *object);
typedef bool (*PFN_os_signpost_enabled)(jgdt_os_log_t log);
typedef jgdt_os_signpost_id_t (*PFN_os_signpost_id_generate)(jgdt_os_log_t log);
typedef jgdt_os_signpost_id_t (*PFN_os_signpost_id_make_with_pointer)(jgdt_os_log_t log, const void *ptr);
typedef void (*PFN_os_signpost_emit_with_name_impl)(
    void *dso,
    jgdt_os_log_t log,
    jgdt_os_signpost_type_t type,
    jgdt_os_signpost_id_t spid,
    const char *name,
    const char *format,
    uint8_t *buf,
    uint32_t size
);

extern char __dso_handle[];

typedef struct JgdtSignpostApi {
    int32_t available;
    PFN_os_log_create log_create;
    PFN_os_release release;
    PFN_os_signpost_enabled signpost_enabled;
    PFN_os_signpost_id_generate id_generate;
    PFN_os_signpost_id_make_with_pointer id_make_with_pointer;
    PFN_os_signpost_emit_with_name_impl emit_impl;
} JgdtSignpostApi;

static JgdtSignpostApi g_sp = { 0 };
static pthread_once_t g_sp_once = PTHREAD_ONCE_INIT;

static void jgdt_signpost_init_once(void) {
    g_sp.log_create = (PFN_os_log_create)dlsym(RTLD_DEFAULT, "os_log_create");
    g_sp.release = (PFN_os_release)dlsym(RTLD_DEFAULT, "os_release");
    g_sp.signpost_enabled = (PFN_os_signpost_enabled)dlsym(RTLD_DEFAULT, "os_signpost_enabled");
    g_sp.id_generate = (PFN_os_signpost_id_generate)dlsym(RTLD_DEFAULT, "os_signpost_id_generate");
    g_sp.id_make_with_pointer =
        (PFN_os_signpost_id_make_with_pointer)dlsym(RTLD_DEFAULT, "os_signpost_id_make_with_pointer");
    g_sp.emit_impl =
        (PFN_os_signpost_emit_with_name_impl)dlsym(RTLD_DEFAULT, "_os_signpost_emit_with_name_impl");

    g_sp.available = (g_sp.log_create != NULL
        && g_sp.release != NULL
        && g_sp.signpost_enabled != NULL
        && g_sp.id_generate != NULL
        && g_sp.id_make_with_pointer != NULL
        && g_sp.emit_impl != NULL) ? 1 : 0;
}

static void jgdt_signpost_ensure_init(void) {
    pthread_once(&g_sp_once, jgdt_signpost_init_once);
}

static const char *signpost_static_name(int32_t kind) {
    switch (kind) {
        case 0: return "Zone";
        case 1: return "Mark";
        case 2: return "Frame";
        case 3: return "Plot";
        default: return "Signpost";
    }
}

static void signpost_emit_message(
    uint64_t handle,
    uint64_t signpostId,
    jgdt_os_signpost_type_t type,
    int32_t kind,
    const char *message
) {
    jgdt_signpost_ensure_init();
    if (!g_sp.available || handle == 0ULL || signpostId == 0ULL) {
        return;
    }
    jgdt_os_log_t log = (jgdt_os_log_t)(uintptr_t)handle;
    if (!g_sp.signpost_enabled(log)) {
        return;
    }
    const char *staticName = signpost_static_name(kind);
    if (message != NULL && message[0] != '\0') {
        uint8_t _Alignas(16) buf[__builtin_os_log_format_buffer_size("%{public}s", message)];
        __builtin_os_log_format(buf, "%{public}s", message);
        g_sp.emit_impl(
            (void *)__dso_handle,
            log,
            type,
            (jgdt_os_signpost_id_t)signpostId,
            staticName,
            "%{public}s",
            buf,
            (uint32_t)sizeof(buf)
        );
    } else {
        uint8_t _Alignas(16) buf[__builtin_os_log_format_buffer_size("")];
        __builtin_os_log_format(buf, "");
        g_sp.emit_impl(
            (void *)__dso_handle,
            log,
            type,
            (jgdt_os_signpost_id_t)signpostId,
            staticName,
            "",
            buf,
            (uint32_t)sizeof(buf)
        );
    }
}

#endif /* __APPLE__ */

JGDT_EXPORT int32_t jgdt_signpost_is_available(void) {
#if defined(__APPLE__)
    jgdt_signpost_ensure_init();
    return g_sp.available;
#else
    return 0;
#endif
}

JGDT_EXPORT uint64_t jgdt_signpost_create_log(const char *subsystem, const char *category) {
#if defined(__APPLE__)
    jgdt_signpost_ensure_init();
    if (!g_sp.available || subsystem == NULL || category == NULL) {
        return 0ULL;
    }
    jgdt_os_log_t log = g_sp.log_create(subsystem, category);
    return (uint64_t)(uintptr_t)log;
#else
    (void)subsystem;
    (void)category;
    return 0ULL;
#endif
}

JGDT_EXPORT void jgdt_signpost_release_log(uint64_t handle) {
#if defined(__APPLE__)
    jgdt_signpost_ensure_init();
    if (g_sp.available && handle != 0ULL) {
        g_sp.release((void *)(uintptr_t)handle);
    }
#else
    (void)handle;
#endif
}

JGDT_EXPORT int32_t jgdt_signpost_is_enabled(uint64_t handle) {
#if defined(__APPLE__)
    jgdt_signpost_ensure_init();
    if (!g_sp.available || handle == 0ULL) {
        return 0;
    }
    return g_sp.signpost_enabled((jgdt_os_log_t)(uintptr_t)handle) ? 1 : 0;
#else
    (void)handle;
    return 0;
#endif
}

JGDT_EXPORT uint64_t jgdt_signpost_generate_id(uint64_t handle) {
#if defined(__APPLE__)
    jgdt_signpost_ensure_init();
    if (!g_sp.available || handle == 0ULL) {
        return 0ULL;
    }
    return (uint64_t)g_sp.id_generate((jgdt_os_log_t)(uintptr_t)handle);
#else
    (void)handle;
    return 0ULL;
#endif
}

JGDT_EXPORT uint64_t jgdt_signpost_make_id_with_pointer(uint64_t handle, uint64_t pointer) {
#if defined(__APPLE__)
    jgdt_signpost_ensure_init();
    if (!g_sp.available || handle == 0ULL) {
        return 0ULL;
    }
    return (uint64_t)g_sp.id_make_with_pointer(
        (jgdt_os_log_t)(uintptr_t)handle,
        (const void *)(uintptr_t)pointer
    );
#else
    (void)handle;
    (void)pointer;
    return 0ULL;
#endif
}

JGDT_EXPORT void jgdt_signpost_begin_interval(uint64_t handle, uint64_t signpostId, int32_t kind, const char *message) {
#if defined(__APPLE__)
    signpost_emit_message(handle, signpostId, JGDT_OS_SIGNPOST_INTERVAL_BEGIN, kind, message);
#else
    (void)handle;
    (void)signpostId;
    (void)kind;
    (void)message;
#endif
}

JGDT_EXPORT void jgdt_signpost_end_interval(uint64_t handle, uint64_t signpostId, int32_t kind, const char *message) {
#if defined(__APPLE__)
    signpost_emit_message(handle, signpostId, JGDT_OS_SIGNPOST_INTERVAL_END, kind, message);
#else
    (void)handle;
    (void)signpostId;
    (void)kind;
    (void)message;
#endif
}

JGDT_EXPORT void jgdt_signpost_emit_event(uint64_t handle, uint64_t signpostId, int32_t kind, const char *message) {
#if defined(__APPLE__)
    signpost_emit_message(handle, signpostId, JGDT_OS_SIGNPOST_EVENT, kind, message);
#else
    (void)handle;
    (void)signpostId;
    (void)kind;
    (void)message;
#endif
}

JGDT_EXPORT void jgdt_signpost_emit_frame(uint64_t handle, int64_t frameIndex) {
#if defined(__APPLE__)
    jgdt_signpost_ensure_init();
    if (!g_sp.available || handle == 0ULL) {
        return;
    }
    jgdt_os_log_t log = (jgdt_os_log_t)(uintptr_t)handle;
    if (!g_sp.signpost_enabled(log)) {
        return;
    }
    long long idx = (long long)frameIndex;
    uint8_t _Alignas(16) buf[__builtin_os_log_format_buffer_size("frame=%lld", idx)];
    __builtin_os_log_format(buf, "frame=%lld", idx);
    g_sp.emit_impl(
        (void *)__dso_handle,
        log,
        JGDT_OS_SIGNPOST_EVENT,
        JGDT_OS_SIGNPOST_ID_EXCLUSIVE,
        "Frame",
        "frame=%lld",
        buf,
        (uint32_t)sizeof(buf)
    );
#else
    (void)handle;
    (void)frameIndex;
#endif
}

JGDT_EXPORT void jgdt_signpost_emit_plot_double(uint64_t handle, const char *name, double value) {
#if defined(__APPLE__)
    jgdt_signpost_ensure_init();
    if (!g_sp.available || handle == 0ULL || name == NULL) {
        return;
    }
    jgdt_os_log_t log = (jgdt_os_log_t)(uintptr_t)handle;
    if (!g_sp.signpost_enabled(log)) {
        return;
    }
    uint8_t _Alignas(16) buf[__builtin_os_log_format_buffer_size("%{public}s=%g", name, value)];
    __builtin_os_log_format(buf, "%{public}s=%g", name, value);
    g_sp.emit_impl(
        (void *)__dso_handle,
        log,
        JGDT_OS_SIGNPOST_EVENT,
        JGDT_OS_SIGNPOST_ID_EXCLUSIVE,
        "Plot",
        "%{public}s=%g",
        buf,
        (uint32_t)sizeof(buf)
    );
#else
    (void)handle;
    (void)name;
    (void)value;
#endif
}

JGDT_EXPORT void jgdt_signpost_emit_plot_long(uint64_t handle, const char *name, int64_t value) {
#if defined(__APPLE__)
    jgdt_signpost_ensure_init();
    if (!g_sp.available || handle == 0ULL || name == NULL) {
        return;
    }
    jgdt_os_log_t log = (jgdt_os_log_t)(uintptr_t)handle;
    if (!g_sp.signpost_enabled(log)) {
        return;
    }
    long long v = (long long)value;
    uint8_t _Alignas(16) buf[__builtin_os_log_format_buffer_size("%{public}s=%lld", name, v)];
    __builtin_os_log_format(buf, "%{public}s=%lld", name, v);
    g_sp.emit_impl(
        (void *)__dso_handle,
        log,
        JGDT_OS_SIGNPOST_EVENT,
        JGDT_OS_SIGNPOST_ID_EXCLUSIVE,
        "Plot",
        "%{public}s=%lld",
        buf,
        (uint32_t)sizeof(buf)
    );
#else
    (void)handle;
    (void)name;
    (void)value;
#endif
}
