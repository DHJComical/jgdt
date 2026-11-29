#ifndef _POSIX_C_SOURCE
#define _POSIX_C_SOURCE 200809L
#endif

#include <stdatomic.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>

#if defined(_WIN32)
#include <windows.h>
#include <winreg.h>
#else
#include <dlfcn.h>
#include <pthread.h>
#include <sys/stat.h>
#endif

#include "renderdoc_app.h"
#include "jgdt_renderdoc.h"

typedef struct JgdtRenderDocContext {
    const RENDERDOC_API_1_7_0 *_Atomic api;
    int negotiated_version;
} JgdtRenderDocContext;

static JgdtRenderDocContext g_ctx = { NULL, 0 };

/* RENDERDOC_GetAPI is documented as non-thread-safe, so negotiation runs
 * under a lock and publishes the context atomically (version written before
 * api so readers never observe a half-initialized context). */
#if defined(_WIN32)
static SRWLOCK g_api_lock = SRWLOCK_INIT;
#define api_lock() AcquireSRWLockExclusive(&g_api_lock)
#define api_unlock() ReleaseSRWLockExclusive(&g_api_lock)
#else
static pthread_mutex_t g_api_lock = PTHREAD_MUTEX_INITIALIZER;
#define api_lock() pthread_mutex_lock(&g_api_lock)
#define api_unlock() pthread_mutex_unlock(&g_api_lock)
#endif

static const RENDERDOC_Version kSupportedVersions[] = {
    eRENDERDOC_API_Version_1_7_0,
    eRENDERDOC_API_Version_1_6_0,
    eRENDERDOC_API_Version_1_5_0,
    eRENDERDOC_API_Version_1_4_2,
    eRENDERDOC_API_Version_1_4_1,
    eRENDERDOC_API_Version_1_4_0,
    eRENDERDOC_API_Version_1_3_0,
    eRENDERDOC_API_Version_1_2_0,
    eRENDERDOC_API_Version_1_1_2,
    eRENDERDOC_API_Version_1_1_1,
    eRENDERDOC_API_Version_1_1_0,
    eRENDERDOC_API_Version_1_0_2,
    eRENDERDOC_API_Version_1_0_1,
    eRENDERDOC_API_Version_1_0_0
};

static uint64_t negotiate_api(pRENDERDOC_GetAPI get_api) {
    if (get_api == NULL) {
        return 0;
    }
    api_lock();
    if (atomic_load_explicit(&g_ctx.api, memory_order_acquire) != NULL) {
        api_unlock();
        return (uint64_t)(uintptr_t)&g_ctx;
    }
    uint64_t result = 0;
    const size_t count = sizeof(kSupportedVersions) / sizeof(kSupportedVersions[0]);
    for (size_t i = 0; i < count; i++) {
        void *api_ptr = NULL;
        RENDERDOC_Version ver = kSupportedVersions[i];
        if (get_api(ver, &api_ptr) == 1 && api_ptr != NULL) {
            g_ctx.negotiated_version = (int)ver;
            atomic_store_explicit(&g_ctx.api, (const RENDERDOC_API_1_7_0 *)api_ptr, memory_order_release);
            result = (uint64_t)(uintptr_t)&g_ctx;
            break;
        }
    }
    api_unlock();
    return result;
}

static inline const JgdtRenderDocContext *as_ctx(uint64_t handle) {
    if (handle == 0) {
        return NULL;
    }
    const JgdtRenderDocContext *ctx = (const JgdtRenderDocContext *)(uintptr_t)handle;
    if (atomic_load_explicit(&ctx->api, memory_order_acquire) == NULL) {
        return NULL;
    }
    return ctx;
}

#if defined(_WIN32)

static uint64_t try_win_module(HMODULE mod) {
    if (mod == NULL) {
        return 0;
    }
    pRENDERDOC_GetAPI get_api = (pRENDERDOC_GetAPI)(void *)GetProcAddress(mod, "RENDERDOC_GetAPI");
    return negotiate_api(get_api);
}

static int ends_with_ci_w(const wchar_t *str, const wchar_t *suffix) {
    size_t slen = wcslen(str);
    size_t sufflen = wcslen(suffix);
    if (slen < sufflen) {
        return 0;
    }
    return _wcsicmp(str + (slen - sufflen), suffix) == 0;
}

static uint64_t try_win_load_dll_path(const wchar_t *path) {
    if (path == NULL || path[0] == L'\0') {
        return 0;
    }
    DWORD attrs = GetFileAttributesW(path);
    if (attrs == INVALID_FILE_ATTRIBUTES) {
        return 0;
    }
    if ((attrs & FILE_ATTRIBUTE_DIRECTORY) != 0) {
        size_t len = wcslen(path);
        wchar_t *buf = (wchar_t *)malloc((len + 32) * sizeof(wchar_t));
        if (buf == NULL) {
            return 0;
        }
        memcpy(buf, path, len * sizeof(wchar_t));
        if (len > 0 && path[len - 1] != L'\\' && path[len - 1] != L'/') {
            buf[len++] = L'\\';
        }
        wcscpy(buf + len, L"renderdoc.dll");
        HMODULE mod = LoadLibraryW(buf);
        free(buf);
        return try_win_module(mod);
    }
    HMODULE mod = LoadLibraryW(path);
    return try_win_module(mod);
}

static uint64_t try_win_dir_with_dll(const wchar_t *dir) {
    if (dir == NULL || dir[0] == L'\0') {
        return 0;
    }
    size_t len = wcslen(dir);
    wchar_t *buf = (wchar_t *)malloc((len + 32) * sizeof(wchar_t));
    if (buf == NULL) {
        return 0;
    }
    memcpy(buf, dir, len * sizeof(wchar_t));
    while (len > 0 && (buf[len - 1] == L'\\' || buf[len - 1] == L'/')) {
        len--;
    }
    buf[len] = L'\0';
    wcscpy(buf + len, L"\\renderdoc.dll");
    uint64_t handle = try_win_load_dll_path(buf);
    free(buf);
    return handle;
}

static uint64_t try_win_registry_default_icon(void) {
    wchar_t raw[1024];
    DWORD bytes = sizeof(raw);
    LSTATUS st = RegGetValueW(
        HKEY_LOCAL_MACHINE,
        L"SOFTWARE\\Classes\\RenderDoc.RDCCapture.1\\DefaultIcon",
        NULL,
        RRF_RT_REG_SZ | RRF_RT_REG_EXPAND_SZ,
        NULL,
        raw,
        &bytes
    );
    if (st != ERROR_SUCCESS) {
        return 0;
    }
    raw[(sizeof(raw) / sizeof(raw[0])) - 1] = L'\0';
    wchar_t *p = raw;
    if (*p == L'"') {
        p++;
        wchar_t *end_quote = wcschr(p, L'"');
        if (end_quote != NULL) {
            *end_quote = L'\0';
        }
    } else {
        wchar_t *comma = wcsrchr(p, L',');
        if (comma != NULL) {
            *comma = L'\0';
        }
    }
    wchar_t *slash = wcsrchr(p, L'\\');
    if (slash == NULL) {
        slash = wcsrchr(p, L'/');
    }
    if (slash == NULL) {
        return 0;
    }
    *slash = L'\0';
    return try_win_dir_with_dll(p);
}

static uint64_t try_win_registry_vulkan_implicit_layer(void) {
    HKEY hkey = NULL;
    if (RegOpenKeyExW(
            HKEY_LOCAL_MACHINE,
            L"SOFTWARE\\Khronos\\Vulkan\\ImplicitLayers",
            0,
            KEY_READ,
            &hkey) != ERROR_SUCCESS) {
        return 0;
    }
    uint64_t handle = 0;
    wchar_t name[1024];
    for (DWORD idx = 0; ; idx++) {
        DWORD name_len = (DWORD)(sizeof(name) / sizeof(name[0]));
        LSTATUS st = RegEnumValueW(hkey, idx, name, &name_len, NULL, NULL, NULL, NULL);
        if (st == ERROR_NO_MORE_ITEMS) {
            break;
        }
        if (st != ERROR_SUCCESS) {
            continue;
        }
        name[(sizeof(name) / sizeof(name[0])) - 1] = L'\0';
        if (ends_with_ci_w(name, L"\\renderdoc.json") || ends_with_ci_w(name, L"/renderdoc.json")) {
            wchar_t *slash = wcsrchr(name, L'\\');
            if (slash == NULL) {
                slash = wcsrchr(name, L'/');
            }
            if (slash != NULL) {
                *slash = L'\0';
                handle = try_win_dir_with_dll(name);
                if (handle != 0) {
                    break;
                }
            }
        }
    }
    RegCloseKey(hkey);
    return handle;
}

static uint64_t try_win_registry_uninstall(void) {
    wchar_t install_loc[1024];
    DWORD bytes = sizeof(install_loc);
    LSTATUS st = RegGetValueW(
        HKEY_LOCAL_MACHINE,
        L"SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\Uninstall\\RenderDoc",
        L"InstallLocation",
        RRF_RT_REG_SZ | RRF_RT_REG_EXPAND_SZ,
        NULL,
        install_loc,
        &bytes
    );
    if (st != ERROR_SUCCESS) {
        return 0;
    }
    install_loc[(sizeof(install_loc) / sizeof(install_loc[0])) - 1] = L'\0';
    return try_win_dir_with_dll(install_loc);
}

static uint64_t try_win_default_paths(void) {
    wchar_t prog_files[1024];
    DWORD len = GetEnvironmentVariableW(L"ProgramFiles", prog_files, (DWORD)(sizeof(prog_files) / sizeof(prog_files[0])));
    if (len > 0 && len < (DWORD)(sizeof(prog_files) / sizeof(prog_files[0]) - 32)) {
        wcscat(prog_files, L"\\RenderDoc");
        uint64_t handle = try_win_dir_with_dll(prog_files);
        if (handle != 0) {
            return handle;
        }
    }
    return try_win_load_dll_path(L"C:\\Program Files\\RenderDoc\\renderdoc.dll");
}

#else

static uint64_t try_unix_module(void *mod) {
    if (mod == NULL) {
        return 0;
    }
    pRENDERDOC_GetAPI get_api = (pRENDERDOC_GetAPI)dlsym(mod, "RENDERDOC_GetAPI");
    return negotiate_api(get_api);
}

static uint64_t try_unix_load_path(const char *path) {
    if (path == NULL || path[0] == '\0') {
        return 0;
    }
    struct stat st;
    if (stat(path, &st) == 0 && S_ISDIR(st.st_mode)) {
        size_t len = strlen(path);
        char *buf = (char *)malloc(len + 32);
        if (buf == NULL) {
            return 0;
        }
        memcpy(buf, path, len);
        if (len > 0 && buf[len - 1] != '/') {
            buf[len++] = '/';
        }
        strcpy(buf + len, "librenderdoc.so");
        void *mod = dlopen(buf, RTLD_NOW | RTLD_GLOBAL);
        free(buf);
        return try_unix_module(mod);
    }
    void *mod = dlopen(path, RTLD_NOW | RTLD_GLOBAL);
    return try_unix_module(mod);
}

#endif

static int32_t call_object_annotation(
    uint64_t handle,
    uint64_t device,
    void *objectPtr,
    const char *key_utf,
    RENDERDOC_AnnotationType type,
    uint32_t vectorWidth,
    const RENDERDOC_AnnotationValue *value
) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->negotiated_version < eRENDERDOC_API_Version_1_7_0 ||
        ctx->api->SetObjectAnnotation == NULL) {
        return 2;
    }
    if (key_utf == NULL) {
        return 3;
    }
    return (int32_t)ctx->api->SetObjectAnnotation(
        (RENDERDOC_DevicePointer)(uintptr_t)device,
        objectPtr,
        key_utf,
        type,
        vectorWidth,
        value
    );
}

static int32_t call_command_annotation(
    uint64_t handle,
    uint64_t device,
    uint64_t queueOrCmdBuf,
    const char *key_utf,
    RENDERDOC_AnnotationType type,
    uint32_t vectorWidth,
    const RENDERDOC_AnnotationValue *value
) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->negotiated_version < eRENDERDOC_API_Version_1_7_0 ||
        ctx->api->SetCommandAnnotation == NULL) {
        return 2;
    }
    if (key_utf == NULL) {
        return 3;
    }
    return (int32_t)ctx->api->SetCommandAnnotation(
        (RENDERDOC_DevicePointer)(uintptr_t)device,
        (void *)(uintptr_t)queueOrCmdBuf,
        key_utf,
        type,
        vectorWidth,
        value
    );
}

JGDT_EXPORT void jgdt_renderdoc_trigger_capture(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx != NULL && ctx->api->TriggerCapture != NULL) {
        ctx->api->TriggerCapture();
    }
}

JGDT_EXPORT void jgdt_renderdoc_trigger_multi_frame_capture(uint64_t handle, int32_t numFrames) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx != NULL && ctx->negotiated_version >= eRENDERDOC_API_Version_1_1_0 &&
        ctx->api->TriggerMultiFrameCapture != NULL && numFrames > 0) {
        ctx->api->TriggerMultiFrameCapture((uint32_t)numFrames);
    }
}

JGDT_EXPORT void jgdt_renderdoc_start_frame_capture(uint64_t handle, uint64_t device, uint64_t wndHandle) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx != NULL && ctx->api->StartFrameCapture != NULL) {
        ctx->api->StartFrameCapture((RENDERDOC_DevicePointer)(uintptr_t)device,
                                    (RENDERDOC_WindowHandle)(uintptr_t)wndHandle);
    }
}

JGDT_EXPORT int32_t jgdt_renderdoc_is_frame_capturing(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->IsFrameCapturing == NULL) {
        return 0;
    }
    return ctx->api->IsFrameCapturing() != 0 ? 1 : 0;
}

JGDT_EXPORT int32_t jgdt_renderdoc_end_frame_capture(uint64_t handle, uint64_t device, uint64_t wndHandle) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->EndFrameCapture == NULL) {
        return 0;
    }
    return ctx->api->EndFrameCapture((RENDERDOC_DevicePointer)(uintptr_t)device,
                                     (RENDERDOC_WindowHandle)(uintptr_t)wndHandle) != 0
        ? 1 : 0;
}

JGDT_EXPORT int32_t jgdt_renderdoc_discard_frame_capture(uint64_t handle, uint64_t device, uint64_t wndHandle) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->negotiated_version < eRENDERDOC_API_Version_1_4_0 ||
        ctx->api->DiscardFrameCapture == NULL) {
        return 0;
    }
    return ctx->api->DiscardFrameCapture((RENDERDOC_DevicePointer)(uintptr_t)device,
                                         (RENDERDOC_WindowHandle)(uintptr_t)wndHandle) != 0
        ? 1 : 0;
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

JGDT_EXPORT uint64_t jgdt_renderdoc_attach(void) {
    if (g_ctx.api != NULL) {
        return (uint64_t)(uintptr_t)&g_ctx;
    }
#if defined(_WIN32)
    HMODULE mod = GetModuleHandleW(L"renderdoc.dll");
    return try_win_module(mod);
#else
    void *mod = dlopen("librenderdoc.so", RTLD_NOW | RTLD_NOLOAD);
    return try_unix_module(mod);
#endif
}

JGDT_EXPORT uint64_t jgdt_renderdoc_load_utf8(const char *pathUtf8) {
    uint64_t attached = jgdt_renderdoc_attach();
    if (attached != 0ULL) {
        return attached;
    }
#if defined(_WIN32)
    if (pathUtf8 != NULL && pathUtf8[0] != '\0') {
        wchar_t *wpath = utf8_to_wide(pathUtf8);
        if (wpath == NULL) {
            return 0ULL;
        }
        uint64_t handle = try_win_load_dll_path(wpath);
        free(wpath);
        return handle;
    }
    uint64_t handle = try_win_registry_default_icon();
    if (handle != 0) return handle;
    handle = try_win_registry_vulkan_implicit_layer();
    if (handle != 0) return handle;
    handle = try_win_registry_uninstall();
    if (handle != 0) return handle;
    return try_win_default_paths();
#else
    if (pathUtf8 != NULL && pathUtf8[0] != '\0') {
        return try_unix_load_path(pathUtf8);
    }
    static const char *const kDefaultUnixPaths[] = {
        "librenderdoc.so",
        "/usr/lib/librenderdoc.so",
        "/usr/lib64/librenderdoc.so",
        "/usr/local/lib/librenderdoc.so",
        "/usr/lib/x86_64-linux-gnu/librenderdoc.so",
        "/usr/lib/aarch64-linux-gnu/librenderdoc.so",
        "/usr/lib/renderdoc/librenderdoc.so"
    };
    const size_t count = sizeof(kDefaultUnixPaths) / sizeof(kDefaultUnixPaths[0]);
    for (size_t i = 0; i < count; i++) {
        uint64_t handle = try_unix_load_path(kDefaultUnixPaths[i]);
        if (handle != 0) {
            return handle;
        }
    }
    return 0ULL;
#endif
}

JGDT_EXPORT uint64_t jgdt_renderdoc_load_utf16(const uint16_t *pathUtf16) {
#if defined(_WIN32)
    uint64_t attached = jgdt_renderdoc_attach();
    if (attached != 0ULL) {
        return attached;
    }
    if (pathUtf16 != NULL) {
        /* Explicit path is a single-shot attempt (empty string fails fast
         * inside try_win_load_dll_path, matching the historical JNI path). */
        return try_win_load_dll_path((const wchar_t *)pathUtf16);
    }
    uint64_t handle = try_win_registry_default_icon();
    if (handle != 0) return handle;
    handle = try_win_registry_vulkan_implicit_layer();
    if (handle != 0) return handle;
    handle = try_win_registry_uninstall();
    if (handle != 0) return handle;
    return try_win_default_paths();
#else
    (void)pathUtf16;
    return 0ULL;
#endif
}

JGDT_EXPORT int32_t jgdt_renderdoc_enable_vulkan_implicit_layer(void) {
#if defined(_WIN32)
    return SetEnvironmentVariableW(L"ENABLE_VULKAN_RENDERDOC_CAPTURE", L"1") != 0 ? 1 : 0;
#else
    return setenv("ENABLE_VULKAN_RENDERDOC_CAPTURE", "1", 1) == 0 ? 1 : 0;
#endif
}

JGDT_EXPORT uint64_t jgdt_renderdoc_device_pointer_from_vk_instance(uint64_t vkInstance) {
    if (vkInstance == 0ULL) {
        return 0ULL;
    }
    void *inst = (void *)(uintptr_t)vkInstance;
    return (uint64_t)(uintptr_t)RENDERDOC_DEVICEPOINTER_FROM_VKINSTANCE(inst);
}

JGDT_EXPORT void jgdt_renderdoc_get_api_version(uint64_t handle, int32_t *outVersion3) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->GetAPIVersion == NULL || outVersion3 == NULL) {
        return;
    }
    int major = 0, minor = 0, patch = 0;
    ctx->api->GetAPIVersion(&major, &minor, &patch);
    outVersion3[0] = (int32_t)major;
    outVersion3[1] = (int32_t)minor;
    outVersion3[2] = (int32_t)patch;
}

JGDT_EXPORT int32_t jgdt_renderdoc_set_capture_option_u32(uint64_t handle, int32_t option, int32_t value) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->SetCaptureOptionU32 == NULL) {
        return 0;
    }
    return ctx->api->SetCaptureOptionU32((RENDERDOC_CaptureOption)option, (uint32_t)value) == 1 ? 1 : 0;
}

JGDT_EXPORT int32_t jgdt_renderdoc_set_capture_option_f32(uint64_t handle, int32_t option, float value) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->SetCaptureOptionF32 == NULL) {
        return 0;
    }
    return ctx->api->SetCaptureOptionF32((RENDERDOC_CaptureOption)option, value) == 1 ? 1 : 0;
}

JGDT_EXPORT int32_t jgdt_renderdoc_get_capture_option_u32(uint64_t handle, int32_t option) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->GetCaptureOptionU32 == NULL) {
        return (int32_t)0xffffffffu;
    }
    return (int32_t)ctx->api->GetCaptureOptionU32((RENDERDOC_CaptureOption)option);
}

JGDT_EXPORT float jgdt_renderdoc_get_capture_option_f32(uint64_t handle, int32_t option) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->GetCaptureOptionF32 == NULL) {
        return -3.4028235e38f;
    }
    return ctx->api->GetCaptureOptionF32((RENDERDOC_CaptureOption)option);
}

JGDT_EXPORT void jgdt_renderdoc_set_focus_toggle_keys(uint64_t handle, const int32_t *keys, int32_t count) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->SetFocusToggleKeys == NULL) {
        return;
    }
    if (keys == NULL || count <= 0) {
        ctx->api->SetFocusToggleKeys(NULL, 0);
        return;
    }
    ctx->api->SetFocusToggleKeys((const RENDERDOC_InputButton *)keys, count);
}

JGDT_EXPORT void jgdt_renderdoc_set_capture_keys(uint64_t handle, const int32_t *keys, int32_t count) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->SetCaptureKeys == NULL) {
        return;
    }
    if (keys == NULL || count <= 0) {
        ctx->api->SetCaptureKeys(NULL, 0);
        return;
    }
    ctx->api->SetCaptureKeys((const RENDERDOC_InputButton *)keys, count);
}

JGDT_EXPORT int32_t jgdt_renderdoc_get_overlay_bits(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->GetOverlayBits == NULL) {
        return 0;
    }
    return (int32_t)ctx->api->GetOverlayBits();
}

JGDT_EXPORT void jgdt_renderdoc_mask_overlay_bits(uint64_t handle, int32_t andMask, int32_t orMask) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->MaskOverlayBits == NULL) {
        return;
    }
    ctx->api->MaskOverlayBits((uint32_t)andMask, (uint32_t)orMask);
}

JGDT_EXPORT void jgdt_renderdoc_remove_hooks(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx != NULL && ctx->api->RemoveHooks != NULL) {
        ctx->api->RemoveHooks();
    }
}

JGDT_EXPORT void jgdt_renderdoc_unload_crash_handler(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx != NULL && ctx->api->UnloadCrashHandler != NULL) {
        ctx->api->UnloadCrashHandler();
    }
}

JGDT_EXPORT void jgdt_renderdoc_set_capture_file_path_template(uint64_t handle, const char *pathTemplate) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx != NULL && ctx->api->SetCaptureFilePathTemplate != NULL && pathTemplate != NULL) {
        ctx->api->SetCaptureFilePathTemplate(pathTemplate);
    }
}

JGDT_EXPORT const char *jgdt_renderdoc_get_capture_file_path_template(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->GetCaptureFilePathTemplate == NULL) {
        return NULL;
    }
    return ctx->api->GetCaptureFilePathTemplate();
}

JGDT_EXPORT int32_t jgdt_renderdoc_get_num_captures(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->GetNumCaptures == NULL) {
        return 0;
    }
    return (int32_t)ctx->api->GetNumCaptures();
}

JGDT_EXPORT int32_t jgdt_renderdoc_get_capture(
    uint64_t handle,
    uint32_t index,
    char *pathBuf,
    uint32_t *pathLenInOut,
    uint64_t *outTimestamp
) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->GetCapture == NULL || pathLenInOut == NULL || outTimestamp == NULL) {
        return 0;
    }
    uint32_t cap_ok = ctx->api->GetCapture(index, pathBuf, pathLenInOut, outTimestamp);
    return cap_ok != 0 ? 1 : 0;
}

JGDT_EXPORT void jgdt_renderdoc_set_capture_file_comments(uint64_t handle, const char *filePath, const char *comments) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->negotiated_version < eRENDERDOC_API_Version_1_2_0 ||
        ctx->api->SetCaptureFileComments == NULL) {
        return;
    }
    ctx->api->SetCaptureFileComments(filePath, comments != NULL ? comments : "");
}

JGDT_EXPORT int32_t jgdt_renderdoc_is_target_control_connected(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->IsTargetControlConnected == NULL) {
        return 0;
    }
    return ctx->api->IsTargetControlConnected() != 0 ? 1 : 0;
}

JGDT_EXPORT int32_t jgdt_renderdoc_launch_replay_ui(uint64_t handle, int32_t connectTargetControl, const char *cmdline) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->LaunchReplayUI == NULL) {
        return 0;
    }
    uint32_t pid = ctx->api->LaunchReplayUI(connectTargetControl != 0 ? 1u : 0u, cmdline);
    return (int32_t)pid;
}

JGDT_EXPORT int32_t jgdt_renderdoc_show_replay_ui(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->negotiated_version < eRENDERDOC_API_Version_1_5_0 ||
        ctx->api->ShowReplayUI == NULL) {
        return 0;
    }
    return ctx->api->ShowReplayUI() != 0 ? 1 : 0;
}

JGDT_EXPORT void jgdt_renderdoc_set_active_window(uint64_t handle, uint64_t device, uint64_t wndHandle) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx != NULL && ctx->api->SetActiveWindow != NULL) {
        ctx->api->SetActiveWindow((RENDERDOC_DevicePointer)(uintptr_t)device,
                                  (RENDERDOC_WindowHandle)(uintptr_t)wndHandle);
    }
}

JGDT_EXPORT void jgdt_renderdoc_set_capture_title(uint64_t handle, const char *title) {
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx != NULL && ctx->negotiated_version >= eRENDERDOC_API_Version_1_6_0 &&
        ctx->api->SetCaptureTitle != NULL && title != NULL) {
        ctx->api->SetCaptureTitle(title);
    }
}

static int annotation_scalar_value(
    int32_t type,
    int64_t ival,
    double dval,
    RENDERDOC_AnnotationValue *out
) {
    memset(out, 0, sizeof(*out));
    switch ((RENDERDOC_AnnotationType)type) {
        case eRENDERDOC_Bool: out->boolean = (ival != 0); return 1;
        case eRENDERDOC_Int32: out->int32 = (int32_t)ival; return 1;
        case eRENDERDOC_Int64: out->int64 = (int64_t)ival; return 1;
        case eRENDERDOC_Float: out->float32 = (float)dval; return 1;
        case eRENDERDOC_Double: out->float64 = (double)dval; return 1;
        default: return 0;
    }
}

JGDT_EXPORT int32_t jgdt_renderdoc_set_object_annotation_string(
    uint64_t handle,
    uint64_t device,
    uint64_t objectPtr,
    const char *key,
    const char *value
) {
    if (value == NULL) {
        return 3;
    }
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.string = value;
    return call_object_annotation(
        handle, device,
        (void *)(uintptr_t)objectPtr, key, eRENDERDOC_String, 0, &av
    );
}

JGDT_EXPORT int32_t jgdt_renderdoc_set_object_annotation_scalar(
    uint64_t handle,
    uint64_t device,
    uint64_t objectPtr,
    const char *key,
    int32_t type,
    int64_t ival,
    double dval
) {
    if (type == (int32_t)eRENDERDOC_Empty) {
        return call_object_annotation(
            handle, device,
            (void *)(uintptr_t)objectPtr, key, eRENDERDOC_Empty, 0, NULL
        );
    }
    RENDERDOC_AnnotationValue av;
    if (!annotation_scalar_value(type, ival, dval, &av)) {
        return 3;
    }
    return call_object_annotation(
        handle, device,
        (void *)(uintptr_t)objectPtr, key, (RENDERDOC_AnnotationType)type, 0, &av
    );
}

JGDT_EXPORT int32_t jgdt_renderdoc_set_gl_object_annotation_string(
    uint64_t handle,
    uint64_t device,
    uint32_t glIdentifier,
    uint32_t glName,
    const char *key,
    const char *value
) {
    if (value == NULL) {
        return 3;
    }
    struct RENDERDOC_GLResourceReference gl_ref;
    gl_ref.identifier = glIdentifier;
    gl_ref.name = glName;
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.string = value;
    return call_object_annotation(
        handle, device,
        &gl_ref, key, eRENDERDOC_String, 0, &av
    );
}

JGDT_EXPORT int32_t jgdt_renderdoc_clear_gl_object_annotation(
    uint64_t handle,
    uint64_t device,
    uint32_t glIdentifier,
    uint32_t glName,
    const char *key
) {
    struct RENDERDOC_GLResourceReference gl_ref;
    gl_ref.identifier = glIdentifier;
    gl_ref.name = glName;
    return call_object_annotation(
        handle, device,
        &gl_ref, key, eRENDERDOC_Empty, 0, NULL
    );
}

JGDT_EXPORT int32_t jgdt_renderdoc_set_command_annotation_string(
    uint64_t handle,
    uint64_t device,
    uint64_t queueOrCmdBuf,
    const char *key,
    const char *value
) {
    if (value == NULL) {
        return 3;
    }
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.string = value;
    return call_command_annotation(
        handle, device,
        queueOrCmdBuf, key, eRENDERDOC_String, 0, &av
    );
}

JGDT_EXPORT int32_t jgdt_renderdoc_set_command_annotation_scalar(
    uint64_t handle,
    uint64_t device,
    uint64_t queueOrCmdBuf,
    const char *key,
    int32_t type,
    int64_t ival,
    double dval
) {
    if (type == (int32_t)eRENDERDOC_Empty) {
        return call_command_annotation(
            handle, device,
            queueOrCmdBuf, key, eRENDERDOC_Empty, 0, NULL
        );
    }
    RENDERDOC_AnnotationValue av;
    if (!annotation_scalar_value(type, ival, dval, &av)) {
        return 3;
    }
    return call_command_annotation(
        handle, device,
        queueOrCmdBuf, key, (RENDERDOC_AnnotationType)type, 0, &av
    );
}

JGDT_EXPORT int32_t jgdt_renderdoc_set_command_annotation_float_vec(
    uint64_t handle,
    uint64_t device,
    uint64_t queueOrCmdBuf,
    const char *key,
    const float *vec,
    int32_t len
) {
    if (vec == NULL || len < 1 || len > 4) {
        return 3;
    }
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    for (int32_t i = 0; i < len; i++) {
        av.vector.float32[i] = vec[i];
    }
    return call_command_annotation(
        handle, device,
        queueOrCmdBuf, key, eRENDERDOC_Float, (uint32_t)len, &av
    );
}

JGDT_EXPORT int32_t jgdt_renderdoc_set_command_annotation_int_vec(
    uint64_t handle,
    uint64_t device,
    uint64_t queueOrCmdBuf,
    const char *key,
    const int32_t *vec,
    int32_t len
) {
    if (vec == NULL || len < 1 || len > 4) {
        return 3;
    }
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    for (int32_t i = 0; i < len; i++) {
        av.vector.int32[i] = (int32_t)vec[i];
    }
    return call_command_annotation(
        handle, device,
        queueOrCmdBuf, key, eRENDERDOC_Int32, (uint32_t)len, &av
    );
}
