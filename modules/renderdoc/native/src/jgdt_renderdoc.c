#ifndef _POSIX_C_SOURCE
#define _POSIX_C_SOURCE 200809L
#endif

#include <stdbool.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>

#if defined(_WIN32)
#include <windows.h>
#include <winreg.h>
#else
#include <dlfcn.h>
#include <sys/stat.h>
#endif

#include "renderdoc_app.h"
#include "net_morphismmc_jgdt_renderdoc_RenderDocNatives.h"

typedef struct JgdtRenderDocContext {
    const RENDERDOC_API_1_7_0 *api;
    int negotiated_version;
} JgdtRenderDocContext;

static JgdtRenderDocContext g_ctx = { NULL, 0 };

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

static jlong negotiate_api(pRENDERDOC_GetAPI get_api) {
    if (get_api == NULL) {
        return 0;
    }
    const size_t count = sizeof(kSupportedVersions) / sizeof(kSupportedVersions[0]);
    for (size_t i = 0; i < count; i++) {
        void *api_ptr = NULL;
        RENDERDOC_Version ver = kSupportedVersions[i];
        if (get_api(ver, &api_ptr) == 1 && api_ptr != NULL) {
            g_ctx.api = (const RENDERDOC_API_1_7_0 *)api_ptr;
            g_ctx.negotiated_version = (int)ver;
            return (jlong)(uintptr_t)&g_ctx;
        }
    }
    return 0;
}

static inline const JgdtRenderDocContext *as_ctx(jlong handle) {
    if (handle == 0) {
        return NULL;
    }
    const JgdtRenderDocContext *ctx = (const JgdtRenderDocContext *)(uintptr_t)handle;
    if (ctx->api == NULL) {
        return NULL;
    }
    return ctx;
}

#if defined(_WIN32)

static jlong try_win_module(HMODULE mod) {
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

static jlong try_win_load_dll_path(const wchar_t *path) {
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

static jlong try_win_dir_with_dll(const wchar_t *dir) {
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
    jlong handle = try_win_load_dll_path(buf);
    free(buf);
    return handle;
}

static jlong try_win_registry_default_icon(void) {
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

static jlong try_win_registry_vulkan_implicit_layer(void) {
    HKEY hkey = NULL;
    if (RegOpenKeyExW(
            HKEY_LOCAL_MACHINE,
            L"SOFTWARE\\Khronos\\Vulkan\\ImplicitLayers",
            0,
            KEY_READ,
            &hkey) != ERROR_SUCCESS) {
        return 0;
    }
    jlong handle = 0;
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

static jlong try_win_registry_uninstall(void) {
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

static jlong try_win_default_paths(void) {
    wchar_t prog_files[1024];
    DWORD len = GetEnvironmentVariableW(L"ProgramFiles", prog_files, (DWORD)(sizeof(prog_files) / sizeof(prog_files[0])));
    if (len > 0 && len < (DWORD)(sizeof(prog_files) / sizeof(prog_files[0]) - 32)) {
        wcscat(prog_files, L"\\RenderDoc");
        jlong handle = try_win_dir_with_dll(prog_files);
        if (handle != 0) {
            return handle;
        }
    }
    return try_win_load_dll_path(L"C:\\Program Files\\RenderDoc\\renderdoc.dll");
}

#else

static jlong try_unix_module(void *mod) {
    if (mod == NULL) {
        return 0;
    }
    pRENDERDOC_GetAPI get_api = (pRENDERDOC_GetAPI)dlsym(mod, "RENDERDOC_GetAPI");
    return negotiate_api(get_api);
}

static jlong try_unix_load_path(const char *path) {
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

static jint call_object_annotation_core(
    jlong handle,
    jlong device,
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
    return (jint)ctx->api->SetObjectAnnotation(
        (RENDERDOC_DevicePointer)(uintptr_t)device,
        objectPtr,
        key_utf,
        type,
        vectorWidth,
        value
    );
}

static jint call_command_annotation_core(
    jlong handle,
    jlong device,
    jlong queueOrCmdBuf,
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
    return (jint)ctx->api->SetCommandAnnotation(
        (RENDERDOC_DevicePointer)(uintptr_t)device,
        (void *)(uintptr_t)queueOrCmdBuf,
        key_utf,
        type,
        vectorWidth,
        value
    );
}

/* ---- Plain-C ABI entry points for Java 22+ Panama FFM fast path ---- */

JNIEXPORT void jgdt_renderdoc_trigger_capture(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx != NULL && ctx->api->TriggerCapture != NULL) {
        ctx->api->TriggerCapture();
    }
}

JNIEXPORT void jgdt_renderdoc_trigger_multi_frame_capture(uint64_t handle, int32_t numFrames) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx != NULL && ctx->negotiated_version >= eRENDERDOC_API_Version_1_1_0 &&
        ctx->api->TriggerMultiFrameCapture != NULL && numFrames > 0) {
        ctx->api->TriggerMultiFrameCapture((uint32_t)numFrames);
    }
}

JNIEXPORT void jgdt_renderdoc_start_frame_capture(uint64_t handle, uint64_t device, uint64_t wndHandle) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx != NULL && ctx->api->StartFrameCapture != NULL) {
        ctx->api->StartFrameCapture((RENDERDOC_DevicePointer)(uintptr_t)device,
                                    (RENDERDOC_WindowHandle)(uintptr_t)wndHandle);
    }
}

JNIEXPORT int32_t jgdt_renderdoc_is_frame_capturing(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->IsFrameCapturing == NULL) {
        return 0;
    }
    return ctx->api->IsFrameCapturing() != 0 ? 1 : 0;
}

JNIEXPORT int32_t jgdt_renderdoc_end_frame_capture(uint64_t handle, uint64_t device, uint64_t wndHandle) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->EndFrameCapture == NULL) {
        return 0;
    }
    return ctx->api->EndFrameCapture((RENDERDOC_DevicePointer)(uintptr_t)device,
                                     (RENDERDOC_WindowHandle)(uintptr_t)wndHandle) != 0
        ? 1 : 0;
}

JNIEXPORT int32_t jgdt_renderdoc_discard_frame_capture(uint64_t handle, uint64_t device, uint64_t wndHandle) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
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

JNIEXPORT uint64_t jgdt_renderdoc_attach(void) {
    if (g_ctx.api != NULL) {
        return (uint64_t)(uintptr_t)&g_ctx;
    }
#if defined(_WIN32)
    HMODULE mod = GetModuleHandleW(L"renderdoc.dll");
    return (uint64_t)try_win_module(mod);
#else
    void *mod = dlopen("librenderdoc.so", RTLD_NOW | RTLD_NOLOAD);
    return (uint64_t)try_unix_module(mod);
#endif
}

JNIEXPORT uint64_t jgdt_renderdoc_load_utf8(const char *pathUtf8) {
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
        jlong handle = try_win_load_dll_path(wpath);
        free(wpath);
        return (uint64_t)handle;
    }
    jlong handle = try_win_registry_default_icon();
    if (handle != 0) return (uint64_t)handle;
    handle = try_win_registry_vulkan_implicit_layer();
    if (handle != 0) return (uint64_t)handle;
    handle = try_win_registry_uninstall();
    if (handle != 0) return (uint64_t)handle;
    return (uint64_t)try_win_default_paths();
#else
    if (pathUtf8 != NULL && pathUtf8[0] != '\0') {
        return (uint64_t)try_unix_load_path(pathUtf8);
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
        jlong handle = try_unix_load_path(kDefaultUnixPaths[i]);
        if (handle != 0) {
            return (uint64_t)handle;
        }
    }
    return 0ULL;
#endif
}

JNIEXPORT int32_t jgdt_renderdoc_enable_vulkan_implicit_layer(void) {
#if defined(_WIN32)
    return SetEnvironmentVariableW(L"ENABLE_VULKAN_RENDERDOC_CAPTURE", L"1") != 0 ? 1 : 0;
#else
    return setenv("ENABLE_VULKAN_RENDERDOC_CAPTURE", "1", 1) == 0 ? 1 : 0;
#endif
}

JNIEXPORT uint64_t jgdt_renderdoc_device_pointer_from_vk_instance(uint64_t vkInstance) {
    if (vkInstance == 0ULL) {
        return 0ULL;
    }
    void *inst = (void *)(uintptr_t)vkInstance;
    return (uint64_t)(uintptr_t)RENDERDOC_DEVICEPOINTER_FROM_VKINSTANCE(inst);
}

JNIEXPORT void jgdt_renderdoc_get_api_version(uint64_t handle, int32_t *outVersion3) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->GetAPIVersion == NULL || outVersion3 == NULL) {
        return;
    }
    int major = 0, minor = 0, patch = 0;
    ctx->api->GetAPIVersion(&major, &minor, &patch);
    outVersion3[0] = (int32_t)major;
    outVersion3[1] = (int32_t)minor;
    outVersion3[2] = (int32_t)patch;
}

JNIEXPORT int32_t jgdt_renderdoc_set_capture_option_u32(uint64_t handle, int32_t option, int32_t value) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->SetCaptureOptionU32 == NULL) {
        return 0;
    }
    return ctx->api->SetCaptureOptionU32((RENDERDOC_CaptureOption)option, (uint32_t)value) == 1 ? 1 : 0;
}

JNIEXPORT int32_t jgdt_renderdoc_set_capture_option_f32(uint64_t handle, int32_t option, float value) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->SetCaptureOptionF32 == NULL) {
        return 0;
    }
    return ctx->api->SetCaptureOptionF32((RENDERDOC_CaptureOption)option, value) == 1 ? 1 : 0;
}

JNIEXPORT int32_t jgdt_renderdoc_get_capture_option_u32(uint64_t handle, int32_t option) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->GetCaptureOptionU32 == NULL) {
        return (int32_t)0xffffffffu;
    }
    return (int32_t)ctx->api->GetCaptureOptionU32((RENDERDOC_CaptureOption)option);
}

JNIEXPORT float jgdt_renderdoc_get_capture_option_f32(uint64_t handle, int32_t option) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->GetCaptureOptionF32 == NULL) {
        return -3.4028235e38f;
    }
    return ctx->api->GetCaptureOptionF32((RENDERDOC_CaptureOption)option);
}

JNIEXPORT void jgdt_renderdoc_set_focus_toggle_keys(uint64_t handle, const int32_t *keys, int32_t count) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->SetFocusToggleKeys == NULL) {
        return;
    }
    if (keys == NULL || count <= 0) {
        ctx->api->SetFocusToggleKeys(NULL, 0);
        return;
    }
    ctx->api->SetFocusToggleKeys((const RENDERDOC_InputButton *)keys, count);
}

JNIEXPORT void jgdt_renderdoc_set_capture_keys(uint64_t handle, const int32_t *keys, int32_t count) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->SetCaptureKeys == NULL) {
        return;
    }
    if (keys == NULL || count <= 0) {
        ctx->api->SetCaptureKeys(NULL, 0);
        return;
    }
    ctx->api->SetCaptureKeys((const RENDERDOC_InputButton *)keys, count);
}

JNIEXPORT int32_t jgdt_renderdoc_get_overlay_bits(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->GetOverlayBits == NULL) {
        return 0;
    }
    return (int32_t)ctx->api->GetOverlayBits();
}

JNIEXPORT void jgdt_renderdoc_mask_overlay_bits(uint64_t handle, int32_t andMask, int32_t orMask) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->MaskOverlayBits == NULL) {
        return;
    }
    ctx->api->MaskOverlayBits((uint32_t)andMask, (uint32_t)orMask);
}

JNIEXPORT void jgdt_renderdoc_remove_hooks(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx != NULL && ctx->api->RemoveHooks != NULL) {
        ctx->api->RemoveHooks();
    }
}

JNIEXPORT void jgdt_renderdoc_unload_crash_handler(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx != NULL && ctx->api->UnloadCrashHandler != NULL) {
        ctx->api->UnloadCrashHandler();
    }
}

JNIEXPORT void jgdt_renderdoc_set_capture_file_path_template(uint64_t handle, const char *pathTemplate) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx != NULL && ctx->api->SetCaptureFilePathTemplate != NULL && pathTemplate != NULL) {
        ctx->api->SetCaptureFilePathTemplate(pathTemplate);
    }
}

JNIEXPORT const char *jgdt_renderdoc_get_capture_file_path_template(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->GetCaptureFilePathTemplate == NULL) {
        return NULL;
    }
    return ctx->api->GetCaptureFilePathTemplate();
}

JNIEXPORT int32_t jgdt_renderdoc_get_num_captures(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->GetNumCaptures == NULL) {
        return 0;
    }
    return (int32_t)ctx->api->GetNumCaptures();
}

JNIEXPORT int32_t jgdt_renderdoc_get_capture(
    uint64_t handle,
    uint32_t index,
    char *pathBuf,
    uint32_t *pathLenInOut,
    uint64_t *outTimestamp
) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->GetCapture == NULL || pathLenInOut == NULL || outTimestamp == NULL) {
        return 0;
    }
    uint32_t cap_ok = ctx->api->GetCapture(index, pathBuf, pathLenInOut, outTimestamp);
    return cap_ok != 0 ? 1 : 0;
}

JNIEXPORT void jgdt_renderdoc_set_capture_file_comments(uint64_t handle, const char *filePath, const char *comments) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->negotiated_version < eRENDERDOC_API_Version_1_2_0 ||
        ctx->api->SetCaptureFileComments == NULL) {
        return;
    }
    ctx->api->SetCaptureFileComments(filePath, comments != NULL ? comments : "");
}

JNIEXPORT int32_t jgdt_renderdoc_is_target_control_connected(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->IsTargetControlConnected == NULL) {
        return 0;
    }
    return ctx->api->IsTargetControlConnected() != 0 ? 1 : 0;
}

JNIEXPORT int32_t jgdt_renderdoc_launch_replay_ui(uint64_t handle, int32_t connectTargetControl, const char *cmdline) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->api->LaunchReplayUI == NULL) {
        return 0;
    }
    uint32_t pid = ctx->api->LaunchReplayUI(connectTargetControl != 0 ? 1u : 0u, cmdline);
    return (int32_t)pid;
}

JNIEXPORT int32_t jgdt_renderdoc_show_replay_ui(uint64_t handle) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx == NULL || ctx->negotiated_version < eRENDERDOC_API_Version_1_5_0 ||
        ctx->api->ShowReplayUI == NULL) {
        return 0;
    }
    return ctx->api->ShowReplayUI() != 0 ? 1 : 0;
}

JNIEXPORT void jgdt_renderdoc_set_active_window(uint64_t handle, uint64_t device, uint64_t wndHandle) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
    if (ctx != NULL && ctx->api->SetActiveWindow != NULL) {
        ctx->api->SetActiveWindow((RENDERDOC_DevicePointer)(uintptr_t)device,
                                  (RENDERDOC_WindowHandle)(uintptr_t)wndHandle);
    }
}

JNIEXPORT void jgdt_renderdoc_set_capture_title(uint64_t handle, const char *title) {
    const JgdtRenderDocContext *ctx = as_ctx((jlong)(uintptr_t)handle);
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

JNIEXPORT int32_t jgdt_renderdoc_set_object_annotation_string(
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
    return call_object_annotation_core(
        (jlong)(uintptr_t)handle, (jlong)(uintptr_t)device,
        (void *)(uintptr_t)objectPtr, key, eRENDERDOC_String, 0, &av
    );
}

JNIEXPORT int32_t jgdt_renderdoc_set_object_annotation_scalar(
    uint64_t handle,
    uint64_t device,
    uint64_t objectPtr,
    const char *key,
    int32_t type,
    int64_t ival,
    double dval
) {
    if (type == (int32_t)eRENDERDOC_Empty) {
        return call_object_annotation_core(
            (jlong)(uintptr_t)handle, (jlong)(uintptr_t)device,
            (void *)(uintptr_t)objectPtr, key, eRENDERDOC_Empty, 0, NULL
        );
    }
    RENDERDOC_AnnotationValue av;
    if (!annotation_scalar_value(type, ival, dval, &av)) {
        return 3;
    }
    return call_object_annotation_core(
        (jlong)(uintptr_t)handle, (jlong)(uintptr_t)device,
        (void *)(uintptr_t)objectPtr, key, (RENDERDOC_AnnotationType)type, 0, &av
    );
}

JNIEXPORT int32_t jgdt_renderdoc_set_gl_object_annotation_string(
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
    return call_object_annotation_core(
        (jlong)(uintptr_t)handle, (jlong)(uintptr_t)device,
        &gl_ref, key, eRENDERDOC_String, 0, &av
    );
}

JNIEXPORT int32_t jgdt_renderdoc_clear_gl_object_annotation(
    uint64_t handle,
    uint64_t device,
    uint32_t glIdentifier,
    uint32_t glName,
    const char *key
) {
    struct RENDERDOC_GLResourceReference gl_ref;
    gl_ref.identifier = glIdentifier;
    gl_ref.name = glName;
    return call_object_annotation_core(
        (jlong)(uintptr_t)handle, (jlong)(uintptr_t)device,
        &gl_ref, key, eRENDERDOC_Empty, 0, NULL
    );
}

JNIEXPORT int32_t jgdt_renderdoc_set_command_annotation_string(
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
    return call_command_annotation_core(
        (jlong)(uintptr_t)handle, (jlong)(uintptr_t)device,
        (jlong)(uintptr_t)queueOrCmdBuf, key, eRENDERDOC_String, 0, &av
    );
}

JNIEXPORT int32_t jgdt_renderdoc_set_command_annotation_scalar(
    uint64_t handle,
    uint64_t device,
    uint64_t queueOrCmdBuf,
    const char *key,
    int32_t type,
    int64_t ival,
    double dval
) {
    if (type == (int32_t)eRENDERDOC_Empty) {
        return call_command_annotation_core(
            (jlong)(uintptr_t)handle, (jlong)(uintptr_t)device,
            (jlong)(uintptr_t)queueOrCmdBuf, key, eRENDERDOC_Empty, 0, NULL
        );
    }
    RENDERDOC_AnnotationValue av;
    if (!annotation_scalar_value(type, ival, dval, &av)) {
        return 3;
    }
    return call_command_annotation_core(
        (jlong)(uintptr_t)handle, (jlong)(uintptr_t)device,
        (jlong)(uintptr_t)queueOrCmdBuf, key, (RENDERDOC_AnnotationType)type, 0, &av
    );
}

JNIEXPORT int32_t jgdt_renderdoc_set_command_annotation_float_vec(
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
    return call_command_annotation_core(
        (jlong)(uintptr_t)handle, (jlong)(uintptr_t)device,
        (jlong)(uintptr_t)queueOrCmdBuf, key, eRENDERDOC_Float, (uint32_t)len, &av
    );
}

JNIEXPORT int32_t jgdt_renderdoc_set_command_annotation_int_vec(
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
    return call_command_annotation_core(
        (jlong)(uintptr_t)handle, (jlong)(uintptr_t)device,
        (jlong)(uintptr_t)queueOrCmdBuf, key, eRENDERDOC_Int32, (uint32_t)len, &av
    );
}

/* ---- Standard JNI entry points ---- */

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeAttach
  (JNIEnv *env, jclass cls) {
    (void)env;
    (void)cls;
    if (g_ctx.api != NULL) {
        return (jlong)(uintptr_t)&g_ctx;
    }
#if defined(_WIN32)
    HMODULE mod = GetModuleHandleW(L"renderdoc.dll");
    return try_win_module(mod);
#else
    void *mod = dlopen("librenderdoc.so", RTLD_NOW | RTLD_NOLOAD);
    return try_unix_module(mod);
#endif
}

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeLoad
  (JNIEnv *env, jclass cls, jstring explicitPath) {
    jlong attached = Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeAttach(env, cls);
    if (attached != 0) {
        return attached;
    }

#if defined(_WIN32)
    if (explicitPath != NULL) {
        jsize len = (*env)->GetStringLength(env, explicitPath);
        const jchar *chars = (*env)->GetStringChars(env, explicitPath, NULL);
        if (chars == NULL) {
            return 0;
        }
        wchar_t *wpath = (wchar_t *)malloc(((size_t)len + 1) * sizeof(wchar_t));
        if (wpath == NULL) {
            (*env)->ReleaseStringChars(env, explicitPath, chars);
            return 0;
        }
        for (jsize i = 0; i < len; i++) {
            wpath[i] = (wchar_t)chars[i];
        }
        wpath[len] = L'\0';
        (*env)->ReleaseStringChars(env, explicitPath, chars);
        jlong handle = try_win_load_dll_path(wpath);
        free(wpath);
        return handle;
    }

    jlong handle = try_win_registry_default_icon();
    if (handle != 0) return handle;
    handle = try_win_registry_vulkan_implicit_layer();
    if (handle != 0) return handle;
    handle = try_win_registry_uninstall();
    if (handle != 0) return handle;
    return try_win_default_paths();
#else
    if (explicitPath != NULL) {
        const char *utf = (*env)->GetStringUTFChars(env, explicitPath, NULL);
        if (utf == NULL) {
            return 0;
        }
        jlong handle = try_unix_load_path(utf);
        (*env)->ReleaseStringUTFChars(env, explicitPath, utf);
        return handle;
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
        jlong handle = try_unix_load_path(kDefaultUnixPaths[i]);
        if (handle != 0) {
            return handle;
        }
    }
    return 0;
#endif
}

JNIEXPORT jboolean JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeEnableVulkanImplicitLayer
  (JNIEnv *env, jclass cls) {
    (void)env;
    (void)cls;
#if defined(_WIN32)
    return SetEnvironmentVariableW(L"ENABLE_VULKAN_RENDERDOC_CAPTURE", L"1") != 0 ? JNI_TRUE : JNI_FALSE;
#else
    return setenv("ENABLE_VULKAN_RENDERDOC_CAPTURE", "1", 1) == 0 ? JNI_TRUE : JNI_FALSE;
#endif
}

JNIEXPORT jlong JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeDevicePointerFromVkInstance
  (JNIEnv *env, jclass cls, jlong vkInstance) {
    (void)env;
    (void)cls;
    if (vkInstance == 0) {
        return 0;
    }
    void *inst = (void *)(uintptr_t)vkInstance;
    return (jlong)(uintptr_t)RENDERDOC_DEVICEPOINTER_FROM_VKINSTANCE(inst);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeGetApiVersion
  (JNIEnv *env, jclass cls, jlong handle, jintArray outVersion3) {
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->GetAPIVersion == NULL || outVersion3 == NULL) {
        return;
    }
    if ((*env)->GetArrayLength(env, outVersion3) < 3) {
        return;
    }
    int major = 0, minor = 0, patch = 0;
    ctx->api->GetAPIVersion(&major, &minor, &patch);
    jint buf[3] = { (jint)major, (jint)minor, (jint)patch };
    (*env)->SetIntArrayRegion(env, outVersion3, 0, 3, buf);
}

JNIEXPORT jboolean JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetCaptureOptionU32
  (JNIEnv *env, jclass cls, jlong handle, jint option, jint value) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->SetCaptureOptionU32 == NULL) {
        return JNI_FALSE;
    }
    return ctx->api->SetCaptureOptionU32((RENDERDOC_CaptureOption)option, (uint32_t)value) == 1
        ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetCaptureOptionF32
  (JNIEnv *env, jclass cls, jlong handle, jint option, jfloat value) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->SetCaptureOptionF32 == NULL) {
        return JNI_FALSE;
    }
    return ctx->api->SetCaptureOptionF32((RENDERDOC_CaptureOption)option, (float)value) == 1
        ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeGetCaptureOptionU32
  (JNIEnv *env, jclass cls, jlong handle, jint option) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->GetCaptureOptionU32 == NULL) {
        return (jint)0xffffffffu;
    }
    return (jint)ctx->api->GetCaptureOptionU32((RENDERDOC_CaptureOption)option);
}

JNIEXPORT jfloat JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeGetCaptureOptionF32
  (JNIEnv *env, jclass cls, jlong handle, jint option) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->GetCaptureOptionF32 == NULL) {
        return -3.4028235e38f;
    }
    return (jfloat)ctx->api->GetCaptureOptionF32((RENDERDOC_CaptureOption)option);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetFocusToggleKeys
  (JNIEnv *env, jclass cls, jlong handle, jintArray keys) {
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->SetFocusToggleKeys == NULL) {
        return;
    }
    if (keys == NULL) {
        ctx->api->SetFocusToggleKeys(NULL, 0);
        return;
    }
    jsize len = (*env)->GetArrayLength(env, keys);
    if (len <= 0) {
        ctx->api->SetFocusToggleKeys(NULL, 0);
        return;
    }
    jint *elems = (*env)->GetIntArrayElements(env, keys, NULL);
    if (elems == NULL) {
        return;
    }
    RENDERDOC_InputButton *native_keys = (RENDERDOC_InputButton *)malloc((size_t)len * sizeof(RENDERDOC_InputButton));
    if (native_keys != NULL) {
        for (jsize i = 0; i < len; i++) {
            native_keys[i] = (RENDERDOC_InputButton)elems[i];
        }
        ctx->api->SetFocusToggleKeys(native_keys, (int)len);
        free(native_keys);
    }
    (*env)->ReleaseIntArrayElements(env, keys, elems, JNI_ABORT);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetCaptureKeys
  (JNIEnv *env, jclass cls, jlong handle, jintArray keys) {
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->SetCaptureKeys == NULL) {
        return;
    }
    if (keys == NULL) {
        ctx->api->SetCaptureKeys(NULL, 0);
        return;
    }
    jsize len = (*env)->GetArrayLength(env, keys);
    if (len <= 0) {
        ctx->api->SetCaptureKeys(NULL, 0);
        return;
    }
    jint *elems = (*env)->GetIntArrayElements(env, keys, NULL);
    if (elems == NULL) {
        return;
    }
    RENDERDOC_InputButton *native_keys = (RENDERDOC_InputButton *)malloc((size_t)len * sizeof(RENDERDOC_InputButton));
    if (native_keys != NULL) {
        for (jsize i = 0; i < len; i++) {
            native_keys[i] = (RENDERDOC_InputButton)elems[i];
        }
        ctx->api->SetCaptureKeys(native_keys, (int)len);
        free(native_keys);
    }
    (*env)->ReleaseIntArrayElements(env, keys, elems, JNI_ABORT);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeGetOverlayBits
  (JNIEnv *env, jclass cls, jlong handle) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->GetOverlayBits == NULL) {
        return 0;
    }
    return (jint)ctx->api->GetOverlayBits();
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeMaskOverlayBits
  (JNIEnv *env, jclass cls, jlong handle, jint andMask, jint orMask) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->MaskOverlayBits == NULL) {
        return;
    }
    ctx->api->MaskOverlayBits((uint32_t)andMask, (uint32_t)orMask);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeRemoveHooks
  (JNIEnv *env, jclass cls, jlong handle) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->RemoveHooks == NULL) {
        return;
    }
    ctx->api->RemoveHooks();
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeUnloadCrashHandler
  (JNIEnv *env, jclass cls, jlong handle) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->UnloadCrashHandler == NULL) {
        return;
    }
    ctx->api->UnloadCrashHandler();
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetCaptureFilePathTemplate
  (JNIEnv *env, jclass cls, jlong handle, jstring pathTemplate) {
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->SetCaptureFilePathTemplate == NULL || pathTemplate == NULL) {
        return;
    }
    const char *utf = (*env)->GetStringUTFChars(env, pathTemplate, NULL);
    if (utf != NULL) {
        ctx->api->SetCaptureFilePathTemplate(utf);
        (*env)->ReleaseStringUTFChars(env, pathTemplate, utf);
    }
}

JNIEXPORT jstring JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeGetCaptureFilePathTemplate
  (JNIEnv *env, jclass cls, jlong handle) {
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->GetCaptureFilePathTemplate == NULL) {
        return NULL;
    }
    const char *path = ctx->api->GetCaptureFilePathTemplate();
    return path != NULL ? (*env)->NewStringUTF(env, path) : NULL;
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeGetNumCaptures
  (JNIEnv *env, jclass cls, jlong handle) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->GetNumCaptures == NULL) {
        return 0;
    }
    return (jint)ctx->api->GetNumCaptures();
}

JNIEXPORT jstring JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeGetCapture
  (JNIEnv *env, jclass cls, jlong handle, jint index, jlongArray outTimestamp1) {
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->GetCapture == NULL || index < 0) {
        return NULL;
    }
    uint32_t path_len = 0;
    uint64_t timestamp = 0;
    if (ctx->api->GetCapture((uint32_t)index, NULL, &path_len, &timestamp) == 0) {
        return NULL;
    }
    char *buf = (char *)malloc((size_t)path_len + 1);
    if (buf == NULL) {
        return NULL;
    }
    buf[0] = '\0';
    uint32_t cap_ok = ctx->api->GetCapture((uint32_t)index, buf, &path_len, &timestamp);
    buf[path_len] = '\0';
    jstring result = NULL;
    if (cap_ok != 0) {
        if (outTimestamp1 != NULL && (*env)->GetArrayLength(env, outTimestamp1) >= 1) {
            jlong ts = (jlong)timestamp;
            (*env)->SetLongArrayRegion(env, outTimestamp1, 0, 1, &ts);
        }
        result = (*env)->NewStringUTF(env, buf);
    }
    free(buf);
    return result;
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetCaptureFileComments
  (JNIEnv *env, jclass cls, jlong handle, jstring filePath, jstring comments) {
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->negotiated_version < eRENDERDOC_API_Version_1_2_0 ||
        ctx->api->SetCaptureFileComments == NULL) {
        return;
    }
    const char *path_utf = filePath != NULL ? (*env)->GetStringUTFChars(env, filePath, NULL) : NULL;
    const char *comments_utf = comments != NULL ? (*env)->GetStringUTFChars(env, comments, NULL) : NULL;
    ctx->api->SetCaptureFileComments(path_utf, comments_utf != NULL ? comments_utf : "");
    if (path_utf != NULL) {
        (*env)->ReleaseStringUTFChars(env, filePath, path_utf);
    }
    if (comments_utf != NULL) {
        (*env)->ReleaseStringUTFChars(env, comments, comments_utf);
    }
}

JNIEXPORT jboolean JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeIsTargetControlConnected
  (JNIEnv *env, jclass cls, jlong handle) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->IsTargetControlConnected == NULL) {
        return JNI_FALSE;
    }
    return ctx->api->IsTargetControlConnected() != 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeLaunchReplayUI
  (JNIEnv *env, jclass cls, jlong handle, jboolean connectTargetControl, jstring cmdline) {
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->LaunchReplayUI == NULL) {
        return 0;
    }
    const char *cmd_utf = cmdline != NULL ? (*env)->GetStringUTFChars(env, cmdline, NULL) : NULL;
    uint32_t pid = ctx->api->LaunchReplayUI(connectTargetControl == JNI_TRUE ? 1u : 0u, cmd_utf);
    if (cmd_utf != NULL) {
        (*env)->ReleaseStringUTFChars(env, cmdline, cmd_utf);
    }
    return (jint)pid;
}

JNIEXPORT jboolean JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeShowReplayUI
  (JNIEnv *env, jclass cls, jlong handle) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->negotiated_version < eRENDERDOC_API_Version_1_5_0 ||
        ctx->api->ShowReplayUI == NULL) {
        return JNI_FALSE;
    }
    return ctx->api->ShowReplayUI() != 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetActiveWindow
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong wndHandle) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->SetActiveWindow == NULL) {
        return;
    }
    ctx->api->SetActiveWindow((RENDERDOC_DevicePointer)(uintptr_t)device,
                              (RENDERDOC_WindowHandle)(uintptr_t)wndHandle);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeTriggerCapture
  (JNIEnv *env, jclass cls, jlong handle) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->TriggerCapture == NULL) {
        return;
    }
    ctx->api->TriggerCapture();
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeTriggerMultiFrameCapture
  (JNIEnv *env, jclass cls, jlong handle, jint numFrames) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->negotiated_version < eRENDERDOC_API_Version_1_1_0 ||
        ctx->api->TriggerMultiFrameCapture == NULL || numFrames <= 0) {
        return;
    }
    ctx->api->TriggerMultiFrameCapture((uint32_t)numFrames);
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeStartFrameCapture
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong wndHandle) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->StartFrameCapture == NULL) {
        return;
    }
    ctx->api->StartFrameCapture((RENDERDOC_DevicePointer)(uintptr_t)device,
                                (RENDERDOC_WindowHandle)(uintptr_t)wndHandle);
}

JNIEXPORT jboolean JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeIsFrameCapturing
  (JNIEnv *env, jclass cls, jlong handle) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->IsFrameCapturing == NULL) {
        return JNI_FALSE;
    }
    return ctx->api->IsFrameCapturing() != 0 ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeEndFrameCapture
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong wndHandle) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->api->EndFrameCapture == NULL) {
        return JNI_FALSE;
    }
    return ctx->api->EndFrameCapture((RENDERDOC_DevicePointer)(uintptr_t)device,
                                     (RENDERDOC_WindowHandle)(uintptr_t)wndHandle) != 0
        ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeDiscardFrameCapture
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong wndHandle) {
    (void)env;
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->negotiated_version < eRENDERDOC_API_Version_1_4_0 ||
        ctx->api->DiscardFrameCapture == NULL) {
        return JNI_FALSE;
    }
    return ctx->api->DiscardFrameCapture((RENDERDOC_DevicePointer)(uintptr_t)device,
                                         (RENDERDOC_WindowHandle)(uintptr_t)wndHandle) != 0
        ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetCaptureTitle
  (JNIEnv *env, jclass cls, jlong handle, jstring title) {
    (void)cls;
    const JgdtRenderDocContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->negotiated_version < eRENDERDOC_API_Version_1_6_0 ||
        ctx->api->SetCaptureTitle == NULL || title == NULL) {
        return;
    }
    const char *utf = (*env)->GetStringUTFChars(env, title, NULL);
    if (utf != NULL) {
        ctx->api->SetCaptureTitle(utf);
        (*env)->ReleaseStringUTFChars(env, title, utf);
    }
}

static jint call_object_annotation(
    JNIEnv *env,
    jlong handle,
    jlong device,
    void *objectPtr,
    jstring key,
    RENDERDOC_AnnotationType type,
    uint32_t vectorWidth,
    const RENDERDOC_AnnotationValue *value
) {
    if (key == NULL) {
        return 3;
    }
    const char *key_utf = (*env)->GetStringUTFChars(env, key, NULL);
    if (key_utf == NULL) {
        return 3;
    }
    jint res = call_object_annotation_core(handle, device, objectPtr, key_utf, type, vectorWidth, value);
    (*env)->ReleaseStringUTFChars(env, key, key_utf);
    return res;
}

static jint call_command_annotation(
    JNIEnv *env,
    jlong handle,
    jlong device,
    jlong queueOrCmdBuf,
    jstring key,
    RENDERDOC_AnnotationType type,
    uint32_t vectorWidth,
    const RENDERDOC_AnnotationValue *value
) {
    if (key == NULL) {
        return 3;
    }
    const char *key_utf = (*env)->GetStringUTFChars(env, key, NULL);
    if (key_utf == NULL) {
        return 3;
    }
    jint res = call_command_annotation_core(handle, device, queueOrCmdBuf, key_utf, type, vectorWidth, value);
    (*env)->ReleaseStringUTFChars(env, key, key_utf);
    return res;
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetObjectAnnotationString
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong objectPtr, jstring key, jstring value) {
    (void)cls;
    if (value == NULL) {
        return 3;
    }
    const char *val_utf = (*env)->GetStringUTFChars(env, value, NULL);
    if (val_utf == NULL) {
        return 3;
    }
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.string = val_utf;
    jint res = call_object_annotation(env, handle, device, (void *)(uintptr_t)objectPtr, key, eRENDERDOC_String, 0, &av);
    (*env)->ReleaseStringUTFChars(env, value, val_utf);
    return res;
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetObjectAnnotationBool
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong objectPtr, jstring key, jboolean value) {
    (void)cls;
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.boolean = (value == JNI_TRUE);
    return call_object_annotation(env, handle, device, (void *)(uintptr_t)objectPtr, key, eRENDERDOC_Bool, 0, &av);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetObjectAnnotationInt
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong objectPtr, jstring key, jint value) {
    (void)cls;
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.int32 = (int32_t)value;
    return call_object_annotation(env, handle, device, (void *)(uintptr_t)objectPtr, key, eRENDERDOC_Int32, 0, &av);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetObjectAnnotationLong
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong objectPtr, jstring key, jlong value) {
    (void)cls;
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.int64 = (int64_t)value;
    return call_object_annotation(env, handle, device, (void *)(uintptr_t)objectPtr, key, eRENDERDOC_Int64, 0, &av);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetObjectAnnotationFloat
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong objectPtr, jstring key, jfloat value) {
    (void)cls;
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.float32 = (float)value;
    return call_object_annotation(env, handle, device, (void *)(uintptr_t)objectPtr, key, eRENDERDOC_Float, 0, &av);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetObjectAnnotationDouble
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong objectPtr, jstring key, jdouble value) {
    (void)cls;
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.float64 = (double)value;
    return call_object_annotation(env, handle, device, (void *)(uintptr_t)objectPtr, key, eRENDERDOC_Double, 0, &av);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeClearObjectAnnotation
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong objectPtr, jstring key) {
    (void)cls;
    return call_object_annotation(env, handle, device, (void *)(uintptr_t)objectPtr, key, eRENDERDOC_Empty, 0, NULL);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetGLObjectAnnotationString
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jint glIdentifier, jint glName, jstring key, jstring value) {
    (void)cls;
    if (value == NULL) {
        return 3;
    }
    const char *val_utf = (*env)->GetStringUTFChars(env, value, NULL);
    if (val_utf == NULL) {
        return 3;
    }
    struct RENDERDOC_GLResourceReference gl_ref;
    gl_ref.identifier = (uint32_t)glIdentifier;
    gl_ref.name = (uint32_t)glName;
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.string = val_utf;
    jint res = call_object_annotation(env, handle, device, &gl_ref, key, eRENDERDOC_String, 0, &av);
    (*env)->ReleaseStringUTFChars(env, value, val_utf);
    return res;
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeClearGLObjectAnnotation
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jint glIdentifier, jint glName, jstring key) {
    (void)cls;
    struct RENDERDOC_GLResourceReference gl_ref;
    gl_ref.identifier = (uint32_t)glIdentifier;
    gl_ref.name = (uint32_t)glName;
    return call_object_annotation(env, handle, device, &gl_ref, key, eRENDERDOC_Empty, 0, NULL);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetCommandAnnotationString
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong queueOrCmdBuf, jstring key, jstring value) {
    (void)cls;
    if (value == NULL) {
        return 3;
    }
    const char *val_utf = (*env)->GetStringUTFChars(env, value, NULL);
    if (val_utf == NULL) {
        return 3;
    }
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.string = val_utf;
    jint res = call_command_annotation(env, handle, device, queueOrCmdBuf, key, eRENDERDOC_String, 0, &av);
    (*env)->ReleaseStringUTFChars(env, value, val_utf);
    return res;
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetCommandAnnotationBool
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong queueOrCmdBuf, jstring key, jboolean value) {
    (void)cls;
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.boolean = (value == JNI_TRUE);
    return call_command_annotation(env, handle, device, queueOrCmdBuf, key, eRENDERDOC_Bool, 0, &av);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetCommandAnnotationInt
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong queueOrCmdBuf, jstring key, jint value) {
    (void)cls;
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.int32 = (int32_t)value;
    return call_command_annotation(env, handle, device, queueOrCmdBuf, key, eRENDERDOC_Int32, 0, &av);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetCommandAnnotationLong
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong queueOrCmdBuf, jstring key, jlong value) {
    (void)cls;
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.int64 = (int64_t)value;
    return call_command_annotation(env, handle, device, queueOrCmdBuf, key, eRENDERDOC_Int64, 0, &av);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetCommandAnnotationFloat
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong queueOrCmdBuf, jstring key, jfloat value) {
    (void)cls;
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.float32 = (float)value;
    return call_command_annotation(env, handle, device, queueOrCmdBuf, key, eRENDERDOC_Float, 0, &av);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetCommandAnnotationDouble
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong queueOrCmdBuf, jstring key, jdouble value) {
    (void)cls;
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    av.float64 = (double)value;
    return call_command_annotation(env, handle, device, queueOrCmdBuf, key, eRENDERDOC_Double, 0, &av);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetCommandAnnotationFloatVec
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong queueOrCmdBuf, jstring key, jfloatArray vec) {
    (void)cls;
    if (vec == NULL) {
        return 3;
    }
    jsize len = (*env)->GetArrayLength(env, vec);
    if (len < 1 || len > 4) {
        return 3;
    }
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    jfloat buf[4] = { 0.0f, 0.0f, 0.0f, 0.0f };
    (*env)->GetFloatArrayRegion(env, vec, 0, len, buf);
    for (jsize i = 0; i < len; i++) {
        av.vector.float32[i] = (float)buf[i];
    }
    return call_command_annotation(env, handle, device, queueOrCmdBuf, key, eRENDERDOC_Float, (uint32_t)len, &av);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeSetCommandAnnotationIntVec
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong queueOrCmdBuf, jstring key, jintArray vec) {
    (void)cls;
    if (vec == NULL) {
        return 3;
    }
    jsize len = (*env)->GetArrayLength(env, vec);
    if (len < 1 || len > 4) {
        return 3;
    }
    RENDERDOC_AnnotationValue av;
    memset(&av, 0, sizeof(av));
    jint buf[4] = { 0, 0, 0, 0 };
    (*env)->GetIntArrayRegion(env, vec, 0, len, buf);
    for (jsize i = 0; i < len; i++) {
        av.vector.int32[i] = (int32_t)buf[i];
    }
    return call_command_annotation(env, handle, device, queueOrCmdBuf, key, eRENDERDOC_Int32, (uint32_t)len, &av);
}

JNIEXPORT jint JNICALL Java_net_morphismmc_jgdt_renderdoc_RenderDocNatives_nativeClearCommandAnnotation
  (JNIEnv *env, jclass cls, jlong handle, jlong device, jlong queueOrCmdBuf, jstring key) {
    (void)cls;
    return call_command_annotation(env, handle, device, queueOrCmdBuf, key, eRENDERDOC_Empty, 0, NULL);
}
