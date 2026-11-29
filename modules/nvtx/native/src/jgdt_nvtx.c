#ifndef _GNU_SOURCE
#define _GNU_SOURCE
#endif
#ifndef _POSIX_C_SOURCE
#define _POSIX_C_SOURCE 200809L
#endif

#include <stdint.h>
#include <stdlib.h>
#include <string.h>

#if defined(_WIN32)
#include <windows.h>
#else
#include <sys/syscall.h>
#include <unistd.h>
#endif

#include "nvtx3/nvToolsExt.h"
#include "jgdt_nvtx.h"

static void fill_attrib_ascii(
    nvtxEventAttributes_t *attr,
    const char *msg,
    int32_t argb_color,
    int32_t category
) {
    memset(attr, 0, sizeof(*attr));
    attr->version = NVTX_VERSION;
    attr->size = NVTX_EVENT_ATTRIB_STRUCT_SIZE;
    if (argb_color != 0) {
        attr->colorType = NVTX_COLOR_ARGB;
        attr->color = (uint32_t)argb_color;
    }
    if (category != 0) {
        attr->category = (uint32_t)category;
    }
    if (msg != NULL) {
        attr->messageType = NVTX_MESSAGE_TYPE_ASCII;
        attr->message.ascii = msg;
    }
}

static void fill_attrib_registered(
    nvtxEventAttributes_t *attr,
    nvtxStringHandle_t str_handle,
    int32_t argb_color,
    int32_t category
) {
    memset(attr, 0, sizeof(*attr));
    attr->version = NVTX_VERSION;
    attr->size = NVTX_EVENT_ATTRIB_STRUCT_SIZE;
    if (argb_color != 0) {
        attr->colorType = NVTX_COLOR_ARGB;
        attr->color = (uint32_t)argb_color;
    }
    if (category != 0) {
        attr->category = (uint32_t)category;
    }
    if (str_handle != NULL) {
        attr->messageType = NVTX_MESSAGE_TYPE_REGISTERED;
        attr->message.registered = str_handle;
    }
}

#if defined(_WIN32)
static wchar_t *utf8_to_wide(const char *utf8) {
    int len = MultiByteToWideChar(CP_UTF8, 0, utf8, -1, NULL, 0);
    if (len <= 0) {
        return NULL;
    }
    wchar_t *wide = (wchar_t *)malloc((size_t)len * sizeof(wchar_t));
    if (wide != NULL) {
        MultiByteToWideChar(CP_UTF8, 0, utf8, -1, wide, len);
    }
    return wide;
}
#endif

JGDT_EXPORT int32_t jgdt_nvtx_range_pop(void) {
    return (int32_t)nvtxRangePop();
}

JGDT_EXPORT int32_t jgdt_nvtx_range_push_utf8(const char *msg, int32_t argbColor, int32_t category) {
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, msg, argbColor, category);
    return (int32_t)nvtxRangePushEx(&attr);
}

JGDT_EXPORT uint64_t jgdt_nvtx_range_start_utf8(const char *msg, int32_t argbColor, int32_t category) {
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, msg, argbColor, category);
    return (uint64_t)nvtxRangeStartEx(&attr);
}

JGDT_EXPORT void jgdt_nvtx_range_end(uint64_t rangeId) {
    nvtxRangeEnd((nvtxRangeId_t)rangeId);
}

JGDT_EXPORT void jgdt_nvtx_mark_utf8(const char *msg, int32_t argbColor, int32_t category) {
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, msg, argbColor, category);
    nvtxMarkEx(&attr);
}

JGDT_EXPORT void jgdt_nvtx_name_category_utf8(int32_t category, const char *name) {
    if (name != NULL) {
        nvtxNameCategoryA((uint32_t)category, name);
    }
}

JGDT_EXPORT void jgdt_nvtx_name_current_thread_utf8(const char *name) {
    if (name == NULL) {
        return;
    }
#if defined(_WIN32)
    nvtxNameOsThreadA((uint32_t)GetCurrentThreadId(), name);
#else
    nvtxNameOsThreadA((uint32_t)syscall(SYS_gettid), name);
#endif
}

JGDT_EXPORT uint64_t jgdt_nvtx_domain_create_utf8(const char *name) {
    if (name == NULL) {
        return 0ULL;
    }
    return (uint64_t)(uintptr_t)nvtxDomainCreateA(name);
}

JGDT_EXPORT void jgdt_nvtx_domain_destroy(uint64_t domainHandle) {
    if (domainHandle != 0ULL) {
        nvtxDomainDestroy((nvtxDomainHandle_t)(uintptr_t)domainHandle);
    }
}

JGDT_EXPORT uint64_t jgdt_nvtx_domain_register_string_utf8(uint64_t domainHandle, const char *str) {
    if (domainHandle == 0ULL || str == NULL) {
        return 0ULL;
    }
    nvtxStringHandle_t sh = nvtxDomainRegisterStringA(
        (nvtxDomainHandle_t)(uintptr_t)domainHandle, str
    );
    return (uint64_t)(uintptr_t)sh;
}

JGDT_EXPORT int32_t jgdt_nvtx_domain_range_push_utf8(
    uint64_t domainHandle,
    const char *msg,
    int32_t argbColor,
    int32_t category
) {
    if (domainHandle == 0ULL) {
        return -1;
    }
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, msg, argbColor, category);
    return (int32_t)nvtxDomainRangePushEx((nvtxDomainHandle_t)(uintptr_t)domainHandle, &attr);
}

JGDT_EXPORT int32_t jgdt_nvtx_domain_range_push_reg(
    uint64_t domainHandle,
    uint64_t strHandle,
    int32_t argbColor,
    int32_t category
) {
    if (domainHandle == 0ULL) {
        return -1;
    }
    nvtxEventAttributes_t attr;
    fill_attrib_registered(
        &attr,
        (nvtxStringHandle_t)(uintptr_t)strHandle,
        argbColor,
        category
    );
    return (int32_t)nvtxDomainRangePushEx((nvtxDomainHandle_t)(uintptr_t)domainHandle, &attr);
}

JGDT_EXPORT int32_t jgdt_nvtx_domain_range_pop(uint64_t domainHandle) {
    if (domainHandle == 0ULL) {
        return -1;
    }
    return (int32_t)nvtxDomainRangePop((nvtxDomainHandle_t)(uintptr_t)domainHandle);
}

JGDT_EXPORT uint64_t jgdt_nvtx_domain_range_start_utf8(
    uint64_t domainHandle,
    const char *msg,
    int32_t argbColor,
    int32_t category
) {
    if (domainHandle == 0ULL) {
        return 0ULL;
    }
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, msg, argbColor, category);
    return (uint64_t)nvtxDomainRangeStartEx((nvtxDomainHandle_t)(uintptr_t)domainHandle, &attr);
}

JGDT_EXPORT void jgdt_nvtx_domain_range_end(uint64_t domainHandle, uint64_t rangeId) {
    if (domainHandle != 0ULL) {
        nvtxDomainRangeEnd((nvtxDomainHandle_t)(uintptr_t)domainHandle, (nvtxRangeId_t)rangeId);
    }
}

JGDT_EXPORT void jgdt_nvtx_domain_mark_utf8(
    uint64_t domainHandle,
    const char *msg,
    int32_t argbColor,
    int32_t category
) {
    if (domainHandle == 0ULL) {
        return;
    }
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, msg, argbColor, category);
    nvtxDomainMarkEx((nvtxDomainHandle_t)(uintptr_t)domainHandle, &attr);
}

JGDT_EXPORT void jgdt_nvtx_domain_mark_reg(
    uint64_t domainHandle,
    uint64_t strHandle,
    int32_t argbColor,
    int32_t category
) {
    if (domainHandle == 0ULL) {
        return;
    }
    nvtxEventAttributes_t attr;
    fill_attrib_registered(
        &attr,
        (nvtxStringHandle_t)(uintptr_t)strHandle,
        argbColor,
        category
    );
    nvtxDomainMarkEx((nvtxDomainHandle_t)(uintptr_t)domainHandle, &attr);
}

JGDT_EXPORT void jgdt_nvtx_domain_name_category_utf8(uint64_t domainHandle, int32_t category, const char *name) {
    if (domainHandle != 0ULL && name != NULL) {
        nvtxDomainNameCategoryA(
            (nvtxDomainHandle_t)(uintptr_t)domainHandle, (uint32_t)category, name
        );
    }
}

JGDT_EXPORT void jgdt_nvtx_set_injection_path_utf8(const char *path) {
    if (path == NULL) {
        return;
    }
#if defined(_WIN32)
    wchar_t *wpath = utf8_to_wide(path);
    if (wpath != NULL) {
        SetEnvironmentVariableW(L"NVTX_INJECTION64_PATH", wpath);
        free(wpath);
    }
#else
    setenv("NVTX_INJECTION64_PATH", path, 1);
#endif
}

JGDT_EXPORT void jgdt_nvtx_set_injection_path_utf16(const uint16_t *path) {
#if defined(_WIN32)
    if (path != NULL) {
        SetEnvironmentVariableW(L"NVTX_INJECTION64_PATH", (const wchar_t *)path);
    }
#else
    (void)path;
#endif
}
