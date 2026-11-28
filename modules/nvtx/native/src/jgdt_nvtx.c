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
#include "net_morphismmc_jgdt_nvtx_NvtxNatives.h"

static void fill_attrib_ascii(
    nvtxEventAttributes_t *attr,
    const char *msg,
    jint argb_color,
    jint category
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
    jint argb_color,
    jint category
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

/* ---- Plain-C ABI entry points for Java 22+ Panama FFM fast path ---- */

JNIEXPORT int32_t jgdt_nvtx_range_pop(void) {
    return (int32_t)nvtxRangePop();
}

JNIEXPORT int32_t jgdt_nvtx_domain_range_push_reg(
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
        (jint)argbColor,
        (jint)category
    );
    return (int32_t)nvtxDomainRangePushEx((nvtxDomainHandle_t)(uintptr_t)domainHandle, &attr);
}

JNIEXPORT int32_t jgdt_nvtx_domain_range_pop(uint64_t domainHandle) {
    if (domainHandle == 0ULL) {
        return -1;
    }
    return (int32_t)nvtxDomainRangePop((nvtxDomainHandle_t)(uintptr_t)domainHandle);
}

JNIEXPORT void jgdt_nvtx_domain_mark_reg(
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
        (jint)argbColor,
        (jint)category
    );
    nvtxDomainMarkEx((nvtxDomainHandle_t)(uintptr_t)domainHandle, &attr);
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

JNIEXPORT void jgdt_nvtx_set_injection_path_utf8(const char *path) {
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

JNIEXPORT int32_t jgdt_nvtx_range_push_utf8(const char *msg, int32_t argbColor, int32_t category) {
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, msg, (jint)argbColor, (jint)category);
    return (int32_t)nvtxRangePushEx(&attr);
}

JNIEXPORT uint64_t jgdt_nvtx_range_start_utf8(const char *msg, int32_t argbColor, int32_t category) {
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, msg, (jint)argbColor, (jint)category);
    return (uint64_t)nvtxRangeStartEx(&attr);
}

JNIEXPORT void jgdt_nvtx_range_end(uint64_t rangeId) {
    nvtxRangeEnd((nvtxRangeId_t)rangeId);
}

JNIEXPORT void jgdt_nvtx_mark_utf8(const char *msg, int32_t argbColor, int32_t category) {
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, msg, (jint)argbColor, (jint)category);
    nvtxMarkEx(&attr);
}

JNIEXPORT void jgdt_nvtx_name_category_utf8(int32_t category, const char *name) {
    if (name != NULL) {
        nvtxNameCategoryA((uint32_t)category, name);
    }
}

JNIEXPORT void jgdt_nvtx_name_current_thread_utf8(const char *name) {
    if (name == NULL) {
        return;
    }
#if defined(_WIN32)
    nvtxNameOsThreadA((uint32_t)GetCurrentThreadId(), name);
#else
    nvtxNameOsThreadA((uint32_t)syscall(SYS_gettid), name);
#endif
}

JNIEXPORT uint64_t jgdt_nvtx_domain_create_utf8(const char *name) {
    if (name == NULL) {
        return 0ULL;
    }
    return (uint64_t)(uintptr_t)nvtxDomainCreateA(name);
}

JNIEXPORT void jgdt_nvtx_domain_destroy(uint64_t domainHandle) {
    if (domainHandle != 0ULL) {
        nvtxDomainDestroy((nvtxDomainHandle_t)(uintptr_t)domainHandle);
    }
}

JNIEXPORT uint64_t jgdt_nvtx_domain_register_string_utf8(uint64_t domainHandle, const char *str) {
    if (domainHandle == 0ULL || str == NULL) {
        return 0ULL;
    }
    nvtxStringHandle_t sh = nvtxDomainRegisterStringA(
        (nvtxDomainHandle_t)(uintptr_t)domainHandle, str
    );
    return (uint64_t)(uintptr_t)sh;
}

JNIEXPORT int32_t jgdt_nvtx_domain_range_push_utf8(
    uint64_t domainHandle,
    const char *msg,
    int32_t argbColor,
    int32_t category
) {
    if (domainHandle == 0ULL) {
        return -1;
    }
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, msg, (jint)argbColor, (jint)category);
    return (int32_t)nvtxDomainRangePushEx((nvtxDomainHandle_t)(uintptr_t)domainHandle, &attr);
}

JNIEXPORT uint64_t jgdt_nvtx_domain_range_start_utf8(
    uint64_t domainHandle,
    const char *msg,
    int32_t argbColor,
    int32_t category
) {
    if (domainHandle == 0ULL) {
        return 0ULL;
    }
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, msg, (jint)argbColor, (jint)category);
    return (uint64_t)nvtxDomainRangeStartEx((nvtxDomainHandle_t)(uintptr_t)domainHandle, &attr);
}

JNIEXPORT void jgdt_nvtx_domain_range_end(uint64_t domainHandle, uint64_t rangeId) {
    if (domainHandle != 0ULL) {
        nvtxDomainRangeEnd((nvtxDomainHandle_t)(uintptr_t)domainHandle, (nvtxRangeId_t)rangeId);
    }
}

JNIEXPORT void jgdt_nvtx_domain_mark_utf8(
    uint64_t domainHandle,
    const char *msg,
    int32_t argbColor,
    int32_t category
) {
    if (domainHandle == 0ULL) {
        return;
    }
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, msg, (jint)argbColor, (jint)category);
    nvtxDomainMarkEx((nvtxDomainHandle_t)(uintptr_t)domainHandle, &attr);
}

JNIEXPORT void jgdt_nvtx_domain_name_category_utf8(uint64_t domainHandle, int32_t category, const char *name) {
    if (domainHandle != 0ULL && name != NULL) {
        nvtxDomainNameCategoryA(
            (nvtxDomainHandle_t)(uintptr_t)domainHandle, (uint32_t)category, name
        );
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeSetInjectionPath
  (JNIEnv *env, jclass cls, jstring path) {
    (void)cls;
    if (path == NULL) {
        return;
    }
#if defined(_WIN32)
    jsize len = (*env)->GetStringLength(env, path);
    const jchar *chars = (*env)->GetStringChars(env, path, NULL);
    if (chars == NULL) {
        return;
    }
    wchar_t *wpath = (wchar_t *)malloc(((size_t)len + 1) * sizeof(wchar_t));
    if (wpath != NULL) {
        for (jsize i = 0; i < len; i++) {
            wpath[i] = (wchar_t)chars[i];
        }
        wpath[len] = L'\0';
        SetEnvironmentVariableW(L"NVTX_INJECTION64_PATH", wpath);
        free(wpath);
    }
    (*env)->ReleaseStringChars(env, path, chars);
#else
    const char *utf = (*env)->GetStringUTFChars(env, path, NULL);
    if (utf != NULL) {
        setenv("NVTX_INJECTION64_PATH", utf, 1);
        (*env)->ReleaseStringUTFChars(env, path, utf);
    }
#endif
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeRangePush
  (JNIEnv *env, jclass cls, jstring message, jint argbColor, jint category) {
    (void)cls;
    const char *utf = message != NULL ? (*env)->GetStringUTFChars(env, message, NULL) : NULL;
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, utf, argbColor, category);
    int res = nvtxRangePushEx(&attr);
    if (utf != NULL) {
        (*env)->ReleaseStringUTFChars(env, message, utf);
    }
    return (jint)res;
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeRangePop
  (JNIEnv *env, jclass cls) {
    (void)env;
    (void)cls;
    return (jint)nvtxRangePop();
}

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeRangeStart
  (JNIEnv *env, jclass cls, jstring message, jint argbColor, jint category) {
    (void)cls;
    const char *utf = message != NULL ? (*env)->GetStringUTFChars(env, message, NULL) : NULL;
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, utf, argbColor, category);
    nvtxRangeId_t id = nvtxRangeStartEx(&attr);
    if (utf != NULL) {
        (*env)->ReleaseStringUTFChars(env, message, utf);
    }
    return (jlong)id;
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeRangeEnd
  (JNIEnv *env, jclass cls, jlong rangeId) {
    (void)env;
    (void)cls;
    nvtxRangeEnd((nvtxRangeId_t)rangeId);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeMark
  (JNIEnv *env, jclass cls, jstring message, jint argbColor, jint category) {
    (void)cls;
    const char *utf = message != NULL ? (*env)->GetStringUTFChars(env, message, NULL) : NULL;
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, utf, argbColor, category);
    nvtxMarkEx(&attr);
    if (utf != NULL) {
        (*env)->ReleaseStringUTFChars(env, message, utf);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeNameCategory
  (JNIEnv *env, jclass cls, jint category, jstring name) {
    (void)cls;
    if (name == NULL) {
        return;
    }
    const char *utf = (*env)->GetStringUTFChars(env, name, NULL);
    if (utf != NULL) {
        nvtxNameCategoryA((uint32_t)category, utf);
        (*env)->ReleaseStringUTFChars(env, name, utf);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeNameCurrentThread
  (JNIEnv *env, jclass cls, jstring name) {
    (void)cls;
    if (name == NULL) {
        return;
    }
    const char *utf = (*env)->GetStringUTFChars(env, name, NULL);
    if (utf != NULL) {
#if defined(_WIN32)
        nvtxNameOsThreadA((uint32_t)GetCurrentThreadId(), utf);
#else
        nvtxNameOsThreadA((uint32_t)syscall(SYS_gettid), utf);
#endif
        (*env)->ReleaseStringUTFChars(env, name, utf);
    }
}

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeDomainCreate
  (JNIEnv *env, jclass cls, jstring name) {
    (void)cls;
    if (name == NULL) {
        return 0;
    }
    const char *utf = (*env)->GetStringUTFChars(env, name, NULL);
    if (utf == NULL) {
        return 0;
    }
    nvtxDomainHandle_t domain = nvtxDomainCreateA(utf);
    (*env)->ReleaseStringUTFChars(env, name, utf);
    return (jlong)(uintptr_t)domain;
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeDomainDestroy
  (JNIEnv *env, jclass cls, jlong domainHandle) {
    (void)env;
    (void)cls;
    if (domainHandle != 0) {
        nvtxDomainDestroy((nvtxDomainHandle_t)(uintptr_t)domainHandle);
    }
}

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeDomainRegisterString
  (JNIEnv *env, jclass cls, jlong domainHandle, jstring str) {
    (void)cls;
    if (domainHandle == 0 || str == NULL) {
        return 0;
    }
    const char *utf = (*env)->GetStringUTFChars(env, str, NULL);
    if (utf == NULL) {
        return 0;
    }
    nvtxStringHandle_t sh = nvtxDomainRegisterStringA(
        (nvtxDomainHandle_t)(uintptr_t)domainHandle, utf
    );
    (*env)->ReleaseStringUTFChars(env, str, utf);
    return (jlong)(uintptr_t)sh;
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeDomainRangePush
  (JNIEnv *env, jclass cls, jlong domainHandle, jstring message, jint argbColor, jint category) {
    (void)cls;
    if (domainHandle == 0) {
        return -1;
    }
    const char *utf = message != NULL ? (*env)->GetStringUTFChars(env, message, NULL) : NULL;
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, utf, argbColor, category);
    int res = nvtxDomainRangePushEx((nvtxDomainHandle_t)(uintptr_t)domainHandle, &attr);
    if (utf != NULL) {
        (*env)->ReleaseStringUTFChars(env, message, utf);
    }
    return (jint)res;
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeDomainRangePushRegistered
  (JNIEnv *env, jclass cls, jlong domainHandle, jlong strHandle, jint argbColor, jint category) {
    (void)env;
    (void)cls;
    if (domainHandle == 0) {
        return -1;
    }
    nvtxEventAttributes_t attr;
    fill_attrib_registered(&attr, (nvtxStringHandle_t)(uintptr_t)strHandle, argbColor, category);
    return (jint)nvtxDomainRangePushEx((nvtxDomainHandle_t)(uintptr_t)domainHandle, &attr);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeDomainRangePop
  (JNIEnv *env, jclass cls, jlong domainHandle) {
    (void)env;
    (void)cls;
    if (domainHandle == 0) {
        return -1;
    }
    return (jint)nvtxDomainRangePop((nvtxDomainHandle_t)(uintptr_t)domainHandle);
}

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeDomainRangeStart
  (JNIEnv *env, jclass cls, jlong domainHandle, jstring message, jint argbColor, jint category) {
    (void)cls;
    if (domainHandle == 0) {
        return 0;
    }
    const char *utf = message != NULL ? (*env)->GetStringUTFChars(env, message, NULL) : NULL;
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, utf, argbColor, category);
    nvtxRangeId_t id = nvtxDomainRangeStartEx((nvtxDomainHandle_t)(uintptr_t)domainHandle, &attr);
    if (utf != NULL) {
        (*env)->ReleaseStringUTFChars(env, message, utf);
    }
    return (jlong)id;
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeDomainRangeEnd
  (JNIEnv *env, jclass cls, jlong domainHandle, jlong rangeId) {
    (void)env;
    (void)cls;
    if (domainHandle != 0) {
        nvtxDomainRangeEnd((nvtxDomainHandle_t)(uintptr_t)domainHandle, (nvtxRangeId_t)rangeId);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeDomainMark
  (JNIEnv *env, jclass cls, jlong domainHandle, jstring message, jint argbColor, jint category) {
    (void)cls;
    if (domainHandle == 0) {
        return;
    }
    const char *utf = message != NULL ? (*env)->GetStringUTFChars(env, message, NULL) : NULL;
    nvtxEventAttributes_t attr;
    fill_attrib_ascii(&attr, utf, argbColor, category);
    nvtxDomainMarkEx((nvtxDomainHandle_t)(uintptr_t)domainHandle, &attr);
    if (utf != NULL) {
        (*env)->ReleaseStringUTFChars(env, message, utf);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeDomainMarkRegistered
  (JNIEnv *env, jclass cls, jlong domainHandle, jlong strHandle, jint argbColor, jint category) {
    (void)env;
    (void)cls;
    if (domainHandle == 0) {
        return;
    }
    nvtxEventAttributes_t attr;
    fill_attrib_registered(&attr, (nvtxStringHandle_t)(uintptr_t)strHandle, argbColor, category);
    nvtxDomainMarkEx((nvtxDomainHandle_t)(uintptr_t)domainHandle, &attr);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_nvtx_NvtxNatives_nativeDomainNameCategory
  (JNIEnv *env, jclass cls, jlong domainHandle, jint category, jstring name) {
    (void)cls;
    if (domainHandle == 0 || name == NULL) {
        return;
    }
    const char *utf = (*env)->GetStringUTFChars(env, name, NULL);
    if (utf != NULL) {
        nvtxDomainNameCategoryA((nvtxDomainHandle_t)(uintptr_t)domainHandle, (uint32_t)category, utf);
        (*env)->ReleaseStringUTFChars(env, name, utf);
    }
}
