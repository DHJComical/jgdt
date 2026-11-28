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
#include "net_morphismmc_jgdt_itt_IttNatives.h"

/* ---- Plain-C ABI entry points for Java 22+ Panama FFM fast path ---- */

JNIEXPORT void jgdt_itt_task_begin(uint64_t domainHandle, uint64_t stringHandle) {
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    __itt_string_handle *name = (__itt_string_handle *)(uintptr_t)stringHandle;
    if (domain != NULL && name != NULL) {
        __itt_task_begin(domain, __itt_null, __itt_null, name);
    }
}

JNIEXPORT void jgdt_itt_task_end(uint64_t domainHandle) {
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    if (domain != NULL) {
        __itt_task_end(domain);
    }
}

JNIEXPORT void jgdt_itt_frame_begin(uint64_t domainHandle) {
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    if (domain != NULL) {
        __itt_frame_begin_v3(domain, NULL);
    }
}

JNIEXPORT void jgdt_itt_frame_end(uint64_t domainHandle) {
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    if (domain != NULL) {
        __itt_frame_end_v3(domain, NULL);
    }
}

JNIEXPORT void jgdt_itt_marker(uint64_t domainHandle, uint64_t stringHandle, int32_t scope) {
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    __itt_string_handle *name = (__itt_string_handle *)(uintptr_t)stringHandle;
    if (domain != NULL && name != NULL) {
        __itt_marker(domain, __itt_null, name, (__itt_scope)scope);
    }
}

JNIEXPORT void jgdt_itt_counter_set_long(uint64_t counterHandle, int64_t value) {
    __itt_counter counter = (__itt_counter)(uintptr_t)counterHandle;
    if (counter != NULL) {
        __itt_counter_set_value(counter, &value);
    }
}

JNIEXPORT void jgdt_itt_counter_set_double(uint64_t counterHandle, double value) {
    __itt_counter counter = (__itt_counter)(uintptr_t)counterHandle;
    if (counter != NULL) {
        __itt_counter_set_value(counter, &value);
    }
}

JNIEXPORT void jgdt_itt_counter_inc_delta(uint64_t counterHandle, uint64_t delta) {
    __itt_counter counter = (__itt_counter)(uintptr_t)counterHandle;
    if (counter != NULL && (int64_t)delta >= 0) {
        __itt_counter_inc_delta(counter, (unsigned long long)delta);
    }
}

JNIEXPORT void jgdt_itt_counter_dec_delta(uint64_t counterHandle, uint64_t delta) {
    __itt_counter counter = (__itt_counter)(uintptr_t)counterHandle;
    if (counter != NULL && (int64_t)delta >= 0) {
        __itt_counter_dec_delta(counter, (unsigned long long)delta);
    }
}

JNIEXPORT void jgdt_itt_set_collector_path_utf8(const char *path) {
    if (path == NULL) {
        return;
    }
#if defined(_WIN32)
    SetEnvironmentVariableA("INTEL_LIBITTNOTIFY64", path);
#else
    setenv("INTEL_LIBITTNOTIFY64", path, 1);
#endif
}

JNIEXPORT uint64_t jgdt_itt_domain_create_utf8(const char *name) {
    if (name == NULL) {
        return 0ULL;
    }
    __itt_domain *domain = __itt_domain_create(name);
    return (uint64_t)(uintptr_t)domain;
}

JNIEXPORT void jgdt_itt_domain_set_enabled(uint64_t domainHandle, int32_t enabled) {
    __itt_domain *domain = (__itt_domain *)(uintptr_t)domainHandle;
    if (domain != NULL) {
        domain->flags = enabled != 0 ? 1 : 0;
    }
}

JNIEXPORT int32_t jgdt_itt_domain_is_enabled(uint64_t domainHandle) {
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    return (domain != NULL && domain->flags != 0) ? 1 : 0;
}

JNIEXPORT uint64_t jgdt_itt_string_handle_create_utf8(const char *value) {
    if (value == NULL) {
        return 0ULL;
    }
    __itt_string_handle *sh = __itt_string_handle_create(value);
    return (uint64_t)(uintptr_t)sh;
}

JNIEXPORT uint64_t jgdt_itt_counter_create_utf8(const char *name, const char *domainName, int32_t metadataType) {
    if (name == NULL || domainName == NULL) {
        return 0ULL;
    }
    __itt_counter counter = __itt_counter_create_typed(name, domainName, (__itt_metadata_type)metadataType);
    return (uint64_t)(uintptr_t)counter;
}

JNIEXPORT void jgdt_itt_counter_destroy(uint64_t counterHandle) {
    __itt_counter counter = (__itt_counter)(uintptr_t)counterHandle;
    if (counter != NULL) {
        __itt_counter_destroy(counter);
    }
}

JNIEXPORT void jgdt_itt_thread_set_name_utf8(const char *name) {
    if (name != NULL) {
        __itt_thread_set_name(name);
    }
}

JNIEXPORT void jgdt_itt_pause(void) {
    __itt_pause();
}

JNIEXPORT void jgdt_itt_resume(void) {
    __itt_resume();
}

JNIEXPORT void jgdt_itt_detach(void) {
    __itt_detach();
}

/* ---- Standard JNI entry points ---- */

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeSetCollectorPath
  (JNIEnv *env, jclass cls, jstring path) {
    (void)cls;
    if (path == NULL) {
        return;
    }
#if defined(_WIN32)
    const char *utf = (*env)->GetStringUTFChars(env, path, NULL);
    if (utf != NULL) {
        SetEnvironmentVariableA("INTEL_LIBITTNOTIFY64", utf);
        (*env)->ReleaseStringUTFChars(env, path, utf);
    }
#else
    const char *utf = (*env)->GetStringUTFChars(env, path, NULL);
    if (utf != NULL) {
        setenv("INTEL_LIBITTNOTIFY64", utf, 1);
        (*env)->ReleaseStringUTFChars(env, path, utf);
    }
#endif
}

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeDomainCreate
  (JNIEnv *env, jclass cls, jstring name) {
    (void)cls;
    if (name == NULL) {
        return 0;
    }
    const char *utf = (*env)->GetStringUTFChars(env, name, NULL);
    if (utf == NULL) {
        return 0;
    }
    __itt_domain *domain = __itt_domain_create(utf);
    (*env)->ReleaseStringUTFChars(env, name, utf);
    return (jlong)(uintptr_t)domain;
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeDomainSetEnabled
  (JNIEnv *env, jclass cls, jlong domainHandle, jboolean enabled) {
    (void)env;
    (void)cls;
    __itt_domain *domain = (__itt_domain *)(uintptr_t)domainHandle;
    if (domain != NULL) {
        domain->flags = (enabled == JNI_TRUE) ? 1 : 0;
    }
}

JNIEXPORT jboolean JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeDomainIsEnabled
  (JNIEnv *env, jclass cls, jlong domainHandle) {
    (void)env;
    (void)cls;
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    return (domain != NULL && domain->flags != 0) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeStringHandleCreate
  (JNIEnv *env, jclass cls, jstring value) {
    (void)cls;
    if (value == NULL) {
        return 0;
    }
    const char *utf = (*env)->GetStringUTFChars(env, value, NULL);
    if (utf == NULL) {
        return 0;
    }
    __itt_string_handle *sh = __itt_string_handle_create(utf);
    (*env)->ReleaseStringUTFChars(env, value, utf);
    return (jlong)(uintptr_t)sh;
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeTaskBegin
  (JNIEnv *env, jclass cls, jlong domainHandle, jlong stringHandle) {
    (void)env;
    (void)cls;
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    __itt_string_handle *name = (__itt_string_handle *)(uintptr_t)stringHandle;
    if (domain != NULL && name != NULL) {
        __itt_task_begin(domain, __itt_null, __itt_null, name);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeTaskEnd
  (JNIEnv *env, jclass cls, jlong domainHandle) {
    (void)env;
    (void)cls;
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    if (domain != NULL) {
        __itt_task_end(domain);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeFrameBegin
  (JNIEnv *env, jclass cls, jlong domainHandle) {
    (void)env;
    (void)cls;
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    if (domain != NULL) {
        __itt_frame_begin_v3(domain, NULL);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeFrameEnd
  (JNIEnv *env, jclass cls, jlong domainHandle) {
    (void)env;
    (void)cls;
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    if (domain != NULL) {
        __itt_frame_end_v3(domain, NULL);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeMarker
  (JNIEnv *env, jclass cls, jlong domainHandle, jlong stringHandle, jint scope) {
    (void)env;
    (void)cls;
    const __itt_domain *domain = (const __itt_domain *)(uintptr_t)domainHandle;
    __itt_string_handle *name = (__itt_string_handle *)(uintptr_t)stringHandle;
    if (domain != NULL && name != NULL) {
        __itt_marker(domain, __itt_null, name, (__itt_scope)scope);
    }
}

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeCounterCreate
  (JNIEnv *env, jclass cls, jstring name, jstring domainName, jint metadataType) {
    (void)cls;
    if (name == NULL || domainName == NULL) {
        return 0;
    }
    const char *name_utf = (*env)->GetStringUTFChars(env, name, NULL);
    const char *dom_utf = (*env)->GetStringUTFChars(env, domainName, NULL);
    __itt_counter counter = NULL;
    if (name_utf != NULL && dom_utf != NULL) {
        counter = __itt_counter_create_typed(name_utf, dom_utf, (__itt_metadata_type)metadataType);
    }
    if (name_utf != NULL) {
        (*env)->ReleaseStringUTFChars(env, name, name_utf);
    }
    if (dom_utf != NULL) {
        (*env)->ReleaseStringUTFChars(env, domainName, dom_utf);
    }
    return (jlong)(uintptr_t)counter;
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeCounterSetLong
  (JNIEnv *env, jclass cls, jlong counterHandle, jlong value) {
    (void)env;
    (void)cls;
    __itt_counter counter = (__itt_counter)(uintptr_t)counterHandle;
    if (counter != NULL) {
        int64_t v = (int64_t)value;
        __itt_counter_set_value(counter, &v);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeCounterSetDouble
  (JNIEnv *env, jclass cls, jlong counterHandle, jdouble value) {
    (void)env;
    (void)cls;
    __itt_counter counter = (__itt_counter)(uintptr_t)counterHandle;
    if (counter != NULL) {
        double v = (double)value;
        __itt_counter_set_value(counter, &v);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeCounterIncDelta
  (JNIEnv *env, jclass cls, jlong counterHandle, jlong delta) {
    (void)env;
    (void)cls;
    __itt_counter counter = (__itt_counter)(uintptr_t)counterHandle;
    if (counter != NULL && delta >= 0) {
        __itt_counter_inc_delta(counter, (unsigned long long)delta);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeCounterDecDelta
  (JNIEnv *env, jclass cls, jlong counterHandle, jlong delta) {
    (void)env;
    (void)cls;
    __itt_counter counter = (__itt_counter)(uintptr_t)counterHandle;
    if (counter != NULL && delta >= 0) {
        __itt_counter_dec_delta(counter, (unsigned long long)delta);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeCounterDestroy
  (JNIEnv *env, jclass cls, jlong counterHandle) {
    (void)env;
    (void)cls;
    __itt_counter counter = (__itt_counter)(uintptr_t)counterHandle;
    if (counter != NULL) {
        __itt_counter_destroy(counter);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeThreadSetName
  (JNIEnv *env, jclass cls, jstring name) {
    (void)cls;
    if (name == NULL) {
        return;
    }
    const char *utf = (*env)->GetStringUTFChars(env, name, NULL);
    if (utf != NULL) {
        __itt_thread_set_name(utf);
        (*env)->ReleaseStringUTFChars(env, name, utf);
    }
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativePause
  (JNIEnv *env, jclass cls) {
    (void)env;
    (void)cls;
    __itt_pause();
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeResume
  (JNIEnv *env, jclass cls) {
    (void)env;
    (void)cls;
    __itt_resume();
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_itt_IttNatives_nativeDetach
  (JNIEnv *env, jclass cls) {
    (void)env;
    (void)cls;
    __itt_detach();
}
