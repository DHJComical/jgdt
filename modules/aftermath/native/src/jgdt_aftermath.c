#ifndef _POSIX_C_SOURCE
#define _POSIX_C_SOURCE 200809L
#endif

#include <stdatomic.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#if defined(_WIN32)
#include <windows.h>
#elif defined(__linux__)
#include <dlfcn.h>
#include <errno.h>
#include <pthread.h>
#include <sys/stat.h>
#include <unistd.h>
#else
#include <pthread.h>
#endif

#include "jgdt_aftermath.h"

#define JGDT_AFTERMATH_RESULT_SUCCESS                0x1u
#define JGDT_AFTERMATH_RESULT_NOT_AVAILABLE          0x2u
#define JGDT_AFTERMATH_RESULT_FAIL                   0xBAD00000u
#define JGDT_AFTERMATH_RESULT_FAIL_VERSION_MISMATCH  0xBAD00001u
#define JGDT_AFTERMATH_RESULT_FAIL_INVALID_PARAMETER 0xBAD00004u

#define JGDT_AFTERMATH_STATUS_UNKNOWN                5

#define JGDT_MARKER_RING_CAPACITY 4096u
#define JGDT_MARKER_MAX_BYTES     256u
#define JGDT_MAX_DESCRIPTIONS     32u
#define JGDT_DESC_MAX_BYTES       512u
#define JGDT_MAX_SHADER_DEBUG     64u
#define JGDT_PATH_MAX_BYTES       2048u

typedef struct JgdtShaderDebugId {
    uint64_t id[2];
} JgdtShaderDebugId;

typedef void (*PFN_GFSDK_Aftermath_GpuCrashDumpCb)(
    const void *pGpuCrashDump,
    uint32_t gpuCrashDumpSize,
    void *pUserData
);
typedef void (*PFN_GFSDK_Aftermath_ShaderDebugInfoCb)(
    const void *pShaderDebugInfo,
    uint32_t shaderDebugInfoSize,
    void *pUserData
);
typedef void (*PFN_GFSDK_Aftermath_AddGpuCrashDumpDescription)(
    uint32_t key,
    const char *pValue
);
typedef void (*PFN_GFSDK_Aftermath_GpuCrashDumpDescriptionCb)(
    PFN_GFSDK_Aftermath_AddGpuCrashDumpDescription addDescription,
    void *pUserData
);
typedef void (*PFN_GFSDK_Aftermath_ResolveMarker)(
    const void *pResolvedMarkerData,
    uint32_t resolvedMarkerDataSize
);
typedef void (*PFN_GFSDK_Aftermath_ResolveMarkerCb)(
    const void *pMarkerData,
    uint32_t markerDataSize,
    void *pUserData,
    PFN_GFSDK_Aftermath_ResolveMarker resolveMarker
);
typedef void (*PFN_GFSDK_Aftermath_SetData)(const void *pData, uint32_t size);
typedef void (*PFN_GFSDK_Aftermath_ShaderDebugInfoLookupCb)(
    const JgdtShaderDebugId *pIdentifier,
    PFN_GFSDK_Aftermath_SetData setShaderDebugInfo,
    void *pUserData
);

typedef uint32_t (*PFN_GFSDK_Aftermath_EnableGpuCrashDumps)(
    uint32_t version,
    uint32_t watchedApis,
    uint32_t featureFlags,
    PFN_GFSDK_Aftermath_GpuCrashDumpCb gpuCrashDumpCb,
    PFN_GFSDK_Aftermath_ShaderDebugInfoCb shaderDebugInfoCb,
    PFN_GFSDK_Aftermath_GpuCrashDumpDescriptionCb descriptionCb,
    PFN_GFSDK_Aftermath_ResolveMarkerCb resolveMarkerCb,
    void *pUserData
);
typedef uint32_t (*PFN_GFSDK_Aftermath_DisableGpuCrashDumps)(void);
typedef uint32_t (*PFN_GFSDK_Aftermath_GetCrashDumpStatus)(uint32_t *pOutStatus);
typedef uint32_t (*PFN_GFSDK_Aftermath_GetShaderDebugInfoIdentifier)(
    uint32_t apiVersion,
    const void *pShaderDebugInfo,
    uint32_t shaderDebugInfoSize,
    JgdtShaderDebugId *pIdentifier
);
typedef uint32_t (*PFN_GFSDK_Aftermath_GpuCrashDump_CreateDecoder)(
    uint32_t version,
    const void *pGpuCrashDump,
    uint32_t gpuCrashDumpSize,
    void **pDecoder
);
typedef uint32_t (*PFN_GFSDK_Aftermath_GpuCrashDump_DestroyDecoder)(void *decoder);
typedef uint32_t (*PFN_GFSDK_Aftermath_GpuCrashDump_GenerateJSON)(
    void *decoder,
    uint32_t decoderFlags,
    uint32_t formatterFlags,
    PFN_GFSDK_Aftermath_ShaderDebugInfoLookupCb shaderDebugInfoLookupCb,
    void *shaderLookupCb,
    void *shaderSourceDebugInfoLookupCb,
    void *pUserData,
    uint32_t *pJsonSize
);
typedef uint32_t (*PFN_GFSDK_Aftermath_GpuCrashDump_GetJSON)(
    void *decoder,
    uint32_t jsonSize,
    char *pJson
);
typedef uint32_t (*PFN_GFSDK_Aftermath_DX12_Initialize)(
    uint32_t version,
    uint32_t flags,
    void *pDevice
);
typedef uint32_t (*PFN_GFSDK_Aftermath_DX12_CreateContextHandle)(
    void *pCommandList,
    void **pOutContextHandle
);
typedef uint32_t (*PFN_GFSDK_Aftermath_ReleaseContextHandle)(void *contextHandle);
typedef uint32_t (*PFN_GFSDK_Aftermath_SetEventMarker)(
    void *contextHandle,
    const void *markerData,
    uint32_t markerSize
);
typedef uint32_t (*PFN_GFSDK_Aftermath_DX12_RegisterResource)(
    void *pResource,
    void **pOutResourceHandle
);
typedef uint32_t (*PFN_GFSDK_Aftermath_DX12_UnregisterResource)(void *resourceHandle);

typedef struct JgdtAftermathContext {
    _Atomic int32_t bound;
    uint32_t negotiated_version;
    PFN_GFSDK_Aftermath_EnableGpuCrashDumps enable_crash_dumps;
    PFN_GFSDK_Aftermath_DisableGpuCrashDumps disable_crash_dumps;
    PFN_GFSDK_Aftermath_GetCrashDumpStatus get_crash_dump_status;
    PFN_GFSDK_Aftermath_GetShaderDebugInfoIdentifier get_shader_debug_id;
    PFN_GFSDK_Aftermath_GpuCrashDump_CreateDecoder create_decoder;
    PFN_GFSDK_Aftermath_GpuCrashDump_DestroyDecoder destroy_decoder;
    PFN_GFSDK_Aftermath_GpuCrashDump_GenerateJSON generate_json;
    PFN_GFSDK_Aftermath_GpuCrashDump_GetJSON get_json;
    PFN_GFSDK_Aftermath_DX12_Initialize dx12_initialize;
    PFN_GFSDK_Aftermath_DX12_CreateContextHandle dx12_create_context_handle;
    PFN_GFSDK_Aftermath_ReleaseContextHandle release_context_handle;
    PFN_GFSDK_Aftermath_SetEventMarker set_event_marker;
    PFN_GFSDK_Aftermath_DX12_RegisterResource dx12_register_resource;
    PFN_GFSDK_Aftermath_DX12_UnregisterResource dx12_unregister_resource;
} JgdtAftermathContext;

typedef struct JgdtMarkerSlot {
    uint64_t id;
    uint32_t len;
    char text[JGDT_MARKER_MAX_BYTES];
} JgdtMarkerSlot;

typedef struct JgdtDescEntry {
    int32_t used;
    uint32_t key;
    char value[JGDT_DESC_MAX_BYTES];
} JgdtDescEntry;

typedef struct JgdtShaderDebugBlob {
    int32_t used;
    JgdtShaderDebugId id;
    uint8_t *data;
    uint32_t size;
} JgdtShaderDebugBlob;

static JgdtAftermathContext g_ctx = { 0 };
static atomic_uint_fast32_t g_api_version_override = 0;

static JgdtMarkerSlot g_marker_ring[JGDT_MARKER_RING_CAPACITY];
static uint64_t g_next_marker_id = 1ULL;

static JgdtDescEntry g_descriptions[JGDT_MAX_DESCRIPTIONS];
static JgdtShaderDebugBlob g_shader_blobs[JGDT_MAX_SHADER_DEBUG];
static uint32_t g_next_shader_slot = 0u;

static char g_dump_dir_utf8[JGDT_PATH_MAX_BYTES] = ".";
static char g_last_dump_path[JGDT_PATH_MAX_BYTES] = "";
static int32_t g_dump_count = 0;
static uint32_t g_dump_seq = 0u;

static const uint32_t kCandidateVersions[] = {
    0x000021cu,
    0x000021bu,
    0x000021au,
    0x0000219u,
    0x0000218u,
    0x0000217u,
    0x0000216u,
    0x0000215u,
    0x0000214u,
    0x0000213u,
    0x0000212u,
    0x0000211u,
    0x0000210u,
};

#if defined(_WIN32)
static SRWLOCK g_api_lock = SRWLOCK_INIT;
static SRWLOCK g_data_lock = SRWLOCK_INIT;
#define api_lock()    AcquireSRWLockExclusive(&g_api_lock)
#define api_unlock()  ReleaseSRWLockExclusive(&g_api_lock)
#define data_lock()   AcquireSRWLockExclusive(&g_data_lock)
#define data_unlock() ReleaseSRWLockExclusive(&g_data_lock)
#else
static pthread_mutex_t g_api_lock = PTHREAD_MUTEX_INITIALIZER;
static pthread_mutex_t g_data_lock = PTHREAD_MUTEX_INITIALIZER;
#define api_lock()    pthread_mutex_lock(&g_api_lock)
#define api_unlock()  pthread_mutex_unlock(&g_api_lock)
#define data_lock()   pthread_mutex_lock(&g_data_lock)
#define data_unlock() pthread_mutex_unlock(&g_data_lock)
#endif

static char *jgdt_strdup_safe(const char *src) {
    if (src == NULL) {
        return NULL;
    }
    size_t len = strlen(src);
    char *copy = (char *)malloc(len + 1u);
    if (copy != NULL) {
        memcpy(copy, src, len + 1u);
    }
    return copy;
}

static void jgdt_copy_cstr(char *dst, size_t dstCap, const char *src, uint32_t *outLen) {
    if (dstCap == 0u) {
        if (outLen != NULL) {
            *outLen = 0u;
        }
        return;
    }
    if (src == NULL) {
        dst[0] = '\0';
        if (outLen != NULL) {
            *outLen = 0u;
        }
        return;
    }
    size_t len = strlen(src);
    if (len >= dstCap) {
        len = dstCap - 1u;
    }
    memcpy(dst, src, len);
    dst[len] = '\0';
    if (outLen != NULL) {
        *outLen = (uint32_t)len;
    }
}

static uint32_t current_pid(void) {
#if defined(_WIN32)
    return (uint32_t)GetCurrentProcessId();
#elif defined(__linux__)
    return (uint32_t)getpid();
#else
    return 0u;
#endif
}

static void ensure_dir_exists_utf8(const char *dirUtf8) {
    if (dirUtf8 == NULL || dirUtf8[0] == '\0') {
        return;
    }
#if defined(_WIN32)
    int wlen = MultiByteToWideChar(CP_UTF8, 0, dirUtf8, -1, NULL, 0);
    if (wlen <= 0) {
        return;
    }
    wchar_t *wbuf = (wchar_t *)malloc((size_t)wlen * sizeof(wchar_t));
    if (wbuf == NULL) {
        return;
    }
    if (MultiByteToWideChar(CP_UTF8, 0, dirUtf8, -1, wbuf, wlen) > 0) {
        for (int i = 0; wbuf[i] != L'\0'; i++) {
            if ((wbuf[i] == L'/' || wbuf[i] == L'\\') && i > 0) {
                if (i == 2 && wbuf[1] == L':') {
                    continue;
                }
                wchar_t saved = wbuf[i];
                wbuf[i] = L'\0';
                CreateDirectoryW(wbuf, NULL);
                wbuf[i] = saved;
            }
        }
        CreateDirectoryW(wbuf, NULL);
    }
    free(wbuf);
#elif defined(__linux__)
    char tmp[JGDT_PATH_MAX_BYTES];
    jgdt_copy_cstr(tmp, sizeof(tmp), dirUtf8, NULL);
    for (size_t i = 1; tmp[i] != '\0'; i++) {
        if (tmp[i] == '/') {
            tmp[i] = '\0';
            (void)mkdir(tmp, 0755);
            tmp[i] = '/';
        }
    }
    (void)mkdir(tmp, 0755);
#endif
}

static FILE *open_write_binary_utf8(const char *pathUtf8) {
#if defined(_WIN32)
    int wlen = MultiByteToWideChar(CP_UTF8, 0, pathUtf8, -1, NULL, 0);
    if (wlen <= 0) {
        return NULL;
    }
    wchar_t *wbuf = (wchar_t *)malloc((size_t)wlen * sizeof(wchar_t));
    if (wbuf == NULL) {
        return NULL;
    }
    FILE *fp = NULL;
    if (MultiByteToWideChar(CP_UTF8, 0, pathUtf8, -1, wbuf, wlen) > 0) {
        fp = _wfopen(wbuf, L"wb");
    }
    free(wbuf);
    return fp;
#else
    return fopen(pathUtf8, "wb");
#endif
}

static void write_blob_file(const char *pathUtf8, const void *data, uint32_t size) {
    if (pathUtf8 == NULL || data == NULL || size == 0u) {
        return;
    }
    FILE *fp = open_write_binary_utf8(pathUtf8);
    if (fp != NULL) {
        (void)fwrite(data, 1u, (size_t)size, fp);
        (void)fclose(fp);
    }
}

static void aftermath_gpu_crash_dump_cb(
    const void *pGpuCrashDump,
    uint32_t gpuCrashDumpSize,
    void *pUserData
) {
    (void)pUserData;
    if (pGpuCrashDump == NULL || gpuCrashDumpSize == 0u) {
        return;
    }

    char dirCopy[JGDT_PATH_MAX_BYTES];
    uint32_t seq = 0u;
    data_lock();
    jgdt_copy_cstr(dirCopy, sizeof(dirCopy), g_dump_dir_utf8, NULL);
    seq = ++g_dump_seq;
    data_unlock();

    ensure_dir_exists_utf8(dirCopy);

    size_t dlen = strlen(dirCopy);
    const char *sep = (dlen > 0u && (dirCopy[dlen - 1u] == '/' || dirCopy[dlen - 1u] == '\\')) ? "" : "/";
    char filePath[JGDT_PATH_MAX_BYTES];
    int written = snprintf(
        filePath,
        sizeof(filePath),
        "%s%sjgdt-crash-%u-%u.nv-gpudmp",
        dirCopy,
        sep,
        current_pid(),
        seq
    );
    if (written <= 0 || (size_t)written >= sizeof(filePath)) {
        return;
    }

    write_blob_file(filePath, pGpuCrashDump, gpuCrashDumpSize);

    data_lock();
    g_dump_count++;
    jgdt_copy_cstr(g_last_dump_path, sizeof(g_last_dump_path), filePath, NULL);
    data_unlock();
}

static void aftermath_shader_debug_info_cb(
    const void *pShaderDebugInfo,
    uint32_t shaderDebugInfoSize,
    void *pUserData
) {
    (void)pUserData;
    if (pShaderDebugInfo == NULL || shaderDebugInfoSize == 0u) {
        return;
    }

    JgdtShaderDebugId id = { { 0ULL, 0ULL } };
    int haveId = 0;
    uint32_t ver = g_ctx.negotiated_version != 0u ? g_ctx.negotiated_version : kCandidateVersions[0];
    if (g_ctx.get_shader_debug_id != NULL) {
        if (g_ctx.get_shader_debug_id(ver, pShaderDebugInfo, shaderDebugInfoSize, &id) == JGDT_AFTERMATH_RESULT_SUCCESS) {
            haveId = 1;
        }
    }

    char dirCopy[JGDT_PATH_MAX_BYTES];
    uint8_t *newBlob = NULL;
    uint8_t *oldBlob = NULL;
    if (haveId) {
        newBlob = (uint8_t *)malloc((size_t)shaderDebugInfoSize);
        if (newBlob != NULL) {
            memcpy(newBlob, pShaderDebugInfo, (size_t)shaderDebugInfoSize);
        }
    }

    data_lock();
    jgdt_copy_cstr(dirCopy, sizeof(dirCopy), g_dump_dir_utf8, NULL);
    if (haveId) {
        uint32_t slot = g_next_shader_slot++ % JGDT_MAX_SHADER_DEBUG;
        oldBlob = g_shader_blobs[slot].data;
        if (newBlob != NULL) {
            g_shader_blobs[slot].data = newBlob;
            g_shader_blobs[slot].id = id;
            g_shader_blobs[slot].size = shaderDebugInfoSize;
            g_shader_blobs[slot].used = 1;
        } else {
            g_shader_blobs[slot].data = NULL;
            g_shader_blobs[slot].size = 0u;
            g_shader_blobs[slot].used = 0;
        }
    }
    data_unlock();

    free(oldBlob);

    if (haveId) {
        ensure_dir_exists_utf8(dirCopy);
        size_t dlen = strlen(dirCopy);
        const char *sep = (dlen > 0u && (dirCopy[dlen - 1u] == '/' || dirCopy[dlen - 1u] == '\\')) ? "" : "/";
        char filePath[JGDT_PATH_MAX_BYTES];
        int written = snprintf(
            filePath,
            sizeof(filePath),
            "%s%sshader-%016llx-%016llx.nvdbg",
            dirCopy,
            sep,
            (unsigned long long)id.id[0],
            (unsigned long long)id.id[1]
        );
        if (written > 0 && (size_t)written < sizeof(filePath)) {
            write_blob_file(filePath, pShaderDebugInfo, shaderDebugInfoSize);
        }
    }
}

static void aftermath_description_cb(
    PFN_GFSDK_Aftermath_AddGpuCrashDumpDescription addDescription,
    void *pUserData
) {
    (void)pUserData;
    if (addDescription == NULL) {
        return;
    }
    JgdtDescEntry snapshot[JGDT_MAX_DESCRIPTIONS];
    data_lock();
    memcpy(snapshot, g_descriptions, sizeof(snapshot));
    data_unlock();

    for (uint32_t i = 0u; i < JGDT_MAX_DESCRIPTIONS; i++) {
        if (snapshot[i].used) {
            addDescription(snapshot[i].key, snapshot[i].value);
        }
    }
}

static void aftermath_resolve_marker_cb(
    const void *pMarkerData,
    uint32_t markerDataSize,
    void *pUserData,
    PFN_GFSDK_Aftermath_ResolveMarker resolveMarker
) {
    (void)pUserData;
    if (resolveMarker == NULL) {
        return;
    }

    uint64_t markerId = 0ULL;
    if (markerDataSize == 0u) {
        markerId = (uint64_t)(uintptr_t)pMarkerData;
    } else if (markerDataSize == (uint32_t)sizeof(uint64_t) && pMarkerData != NULL) {
        memcpy(&markerId, pMarkerData, sizeof(uint64_t));
    } else {
        return;
    }

    if (markerId == 0ULL) {
        return;
    }

    char resolved[JGDT_MARKER_MAX_BYTES];
    uint32_t copyLen = 0u;
    int found = 0;

    data_lock();
    const JgdtMarkerSlot *slot = &g_marker_ring[markerId % JGDT_MARKER_RING_CAPACITY];
    if (slot->id == markerId && slot->len > 0u) {
        copyLen = slot->len;
        if (copyLen >= JGDT_MARKER_MAX_BYTES) {
            copyLen = JGDT_MARKER_MAX_BYTES - 1u;
        }
        memcpy(resolved, slot->text, copyLen);
        resolved[copyLen] = '\0';
        found = 1;
    }
    data_unlock();

    if (found) {
        resolveMarker(resolved, copyLen + 1u);
    }
}

static void aftermath_shader_debug_lookup_cb(
    const JgdtShaderDebugId *pIdentifier,
    PFN_GFSDK_Aftermath_SetData setShaderDebugInfo,
    void *pUserData
) {
    (void)pUserData;
    if (pIdentifier == NULL || setShaderDebugInfo == NULL) {
        return;
    }
    data_lock();
    for (uint32_t i = 0u; i < JGDT_MAX_SHADER_DEBUG; i++) {
        if (g_shader_blobs[i].used
            && g_shader_blobs[i].id.id[0] == pIdentifier->id[0]
            && g_shader_blobs[i].id.id[1] == pIdentifier->id[1]
            && g_shader_blobs[i].data != NULL
            && g_shader_blobs[i].size > 0u) {
            setShaderDebugInfo(g_shader_blobs[i].data, g_shader_blobs[i].size);
            break;
        }
    }
    data_unlock();
}

static inline const JgdtAftermathContext *as_ctx(uint64_t handle) {
    if (handle == 0ULL) {
        return NULL;
    }
    const JgdtAftermathContext *ctx = (const JgdtAftermathContext *)(uintptr_t)handle;
    if (atomic_load_explicit(&ctx->bound, memory_order_acquire) == 0) {
        return NULL;
    }
    return ctx;
}

#if defined(_WIN32)

static uint64_t bind_win_module(HMODULE mod, int ownsRef) {
    if (mod == NULL) {
        return 0ULL;
    }
    api_lock();
    if (atomic_load_explicit(&g_ctx.bound, memory_order_acquire) != 0) {
        api_unlock();
        if (ownsRef) {
            FreeLibrary(mod);
        }
        return (uint64_t)(uintptr_t)&g_ctx;
    }
    PFN_GFSDK_Aftermath_EnableGpuCrashDumps enableFn =
        (PFN_GFSDK_Aftermath_EnableGpuCrashDumps)(void *)GetProcAddress(mod, "GFSDK_Aftermath_EnableGpuCrashDumps");
    PFN_GFSDK_Aftermath_DisableGpuCrashDumps disableFn =
        (PFN_GFSDK_Aftermath_DisableGpuCrashDumps)(void *)GetProcAddress(mod, "GFSDK_Aftermath_DisableGpuCrashDumps");
    PFN_GFSDK_Aftermath_GetCrashDumpStatus statusFn =
        (PFN_GFSDK_Aftermath_GetCrashDumpStatus)(void *)GetProcAddress(mod, "GFSDK_Aftermath_GetCrashDumpStatus");
    if (enableFn == NULL || disableFn == NULL || statusFn == NULL) {
        api_unlock();
        if (ownsRef) {
            FreeLibrary(mod);
        }
        return 0ULL;
    }
    g_ctx.enable_crash_dumps = enableFn;
    g_ctx.disable_crash_dumps = disableFn;
    g_ctx.get_crash_dump_status = statusFn;
    g_ctx.get_shader_debug_id = (PFN_GFSDK_Aftermath_GetShaderDebugInfoIdentifier)(void *)GetProcAddress(
        mod, "GFSDK_Aftermath_GetShaderDebugInfoIdentifier"
    );
    g_ctx.create_decoder = (PFN_GFSDK_Aftermath_GpuCrashDump_CreateDecoder)(void *)GetProcAddress(
        mod, "GFSDK_Aftermath_GpuCrashDump_CreateDecoder"
    );
    g_ctx.destroy_decoder = (PFN_GFSDK_Aftermath_GpuCrashDump_DestroyDecoder)(void *)GetProcAddress(
        mod, "GFSDK_Aftermath_GpuCrashDump_DestroyDecoder"
    );
    g_ctx.generate_json = (PFN_GFSDK_Aftermath_GpuCrashDump_GenerateJSON)(void *)GetProcAddress(
        mod, "GFSDK_Aftermath_GpuCrashDump_GenerateJSON"
    );
    g_ctx.get_json = (PFN_GFSDK_Aftermath_GpuCrashDump_GetJSON)(void *)GetProcAddress(
        mod, "GFSDK_Aftermath_GpuCrashDump_GetJSON"
    );
    g_ctx.dx12_initialize = (PFN_GFSDK_Aftermath_DX12_Initialize)(void *)GetProcAddress(
        mod, "GFSDK_Aftermath_DX12_Initialize"
    );
    g_ctx.dx12_create_context_handle = (PFN_GFSDK_Aftermath_DX12_CreateContextHandle)(void *)GetProcAddress(
        mod, "GFSDK_Aftermath_DX12_CreateContextHandle"
    );
    g_ctx.release_context_handle = (PFN_GFSDK_Aftermath_ReleaseContextHandle)(void *)GetProcAddress(
        mod, "GFSDK_Aftermath_ReleaseContextHandle"
    );
    g_ctx.set_event_marker = (PFN_GFSDK_Aftermath_SetEventMarker)(void *)GetProcAddress(
        mod, "GFSDK_Aftermath_SetEventMarker"
    );
    g_ctx.dx12_register_resource = (PFN_GFSDK_Aftermath_DX12_RegisterResource)(void *)GetProcAddress(
        mod, "GFSDK_Aftermath_DX12_RegisterResource"
    );
    g_ctx.dx12_unregister_resource = (PFN_GFSDK_Aftermath_DX12_UnregisterResource)(void *)GetProcAddress(
        mod, "GFSDK_Aftermath_DX12_UnregisterResource"
    );
    atomic_store_explicit(&g_ctx.bound, 1, memory_order_release);
    api_unlock();
    return (uint64_t)(uintptr_t)&g_ctx;
}

static uint64_t try_win_load_path(const wchar_t *path) {
    if (path == NULL || path[0] == L'\0') {
        return 0ULL;
    }
    DWORD attrs = GetFileAttributesW(path);
    if (attrs == INVALID_FILE_ATTRIBUTES) {
        return 0ULL;
    }
    if ((attrs & FILE_ATTRIBUTE_DIRECTORY) != 0) {
        static const wchar_t *const kRelDlls[] = {
            L"GFSDK_Aftermath_Lib.x64.dll",
            L"lib\\x64\\GFSDK_Aftermath_Lib.x64.dll",
            L"GFSDK_Aftermath_Lib.dll",
        };
        size_t len = wcslen(path);
        for (size_t i = 0; i < sizeof(kRelDlls) / sizeof(kRelDlls[0]); i++) {
            size_t rlen = wcslen(kRelDlls[i]);
            wchar_t *buf = (wchar_t *)malloc((len + rlen + 4u) * sizeof(wchar_t));
            if (buf == NULL) {
                continue;
            }
            wcscpy(buf, path);
            if (len > 0u && buf[len - 1u] != L'\\' && buf[len - 1u] != L'/') {
                buf[len] = L'\\';
                wcscpy(buf + len + 1u, kRelDlls[i]);
            } else {
                wcscpy(buf + len, kRelDlls[i]);
            }
            HMODULE mod = LoadLibraryW(buf);
            free(buf);
            uint64_t handle = bind_win_module(mod, 1);
            if (handle != 0ULL) {
                return handle;
            }
        }
        return 0ULL;
    }
    return bind_win_module(LoadLibraryW(path), 1);
}

static uint64_t try_win_env_dir(const wchar_t *envName) {
    wchar_t buf[1024];
    DWORD len = GetEnvironmentVariableW(envName, buf, (DWORD)(sizeof(buf) / sizeof(buf[0])));
    if (len == 0 || len >= (DWORD)(sizeof(buf) / sizeof(buf[0]))) {
        return 0ULL;
    }
    return try_win_load_path(buf);
}

#elif defined(__linux__)

static uint64_t bind_linux_handle(void *so, int ownsRef) {
    if (so == NULL) {
        return 0ULL;
    }
    api_lock();
    if (atomic_load_explicit(&g_ctx.bound, memory_order_acquire) != 0) {
        api_unlock();
        if (ownsRef) {
            dlclose(so);
        }
        return (uint64_t)(uintptr_t)&g_ctx;
    }
    PFN_GFSDK_Aftermath_EnableGpuCrashDumps enableFn =
        (PFN_GFSDK_Aftermath_EnableGpuCrashDumps)dlsym(so, "GFSDK_Aftermath_EnableGpuCrashDumps");
    PFN_GFSDK_Aftermath_DisableGpuCrashDumps disableFn =
        (PFN_GFSDK_Aftermath_DisableGpuCrashDumps)dlsym(so, "GFSDK_Aftermath_DisableGpuCrashDumps");
    PFN_GFSDK_Aftermath_GetCrashDumpStatus statusFn =
        (PFN_GFSDK_Aftermath_GetCrashDumpStatus)dlsym(so, "GFSDK_Aftermath_GetCrashDumpStatus");
    if (enableFn == NULL || disableFn == NULL || statusFn == NULL) {
        api_unlock();
        if (ownsRef) {
            dlclose(so);
        }
        return 0ULL;
    }
    g_ctx.enable_crash_dumps = enableFn;
    g_ctx.disable_crash_dumps = disableFn;
    g_ctx.get_crash_dump_status = statusFn;
    g_ctx.get_shader_debug_id = (PFN_GFSDK_Aftermath_GetShaderDebugInfoIdentifier)dlsym(
        so, "GFSDK_Aftermath_GetShaderDebugInfoIdentifier"
    );
    g_ctx.create_decoder = (PFN_GFSDK_Aftermath_GpuCrashDump_CreateDecoder)dlsym(
        so, "GFSDK_Aftermath_GpuCrashDump_CreateDecoder"
    );
    g_ctx.destroy_decoder = (PFN_GFSDK_Aftermath_GpuCrashDump_DestroyDecoder)dlsym(
        so, "GFSDK_Aftermath_GpuCrashDump_DestroyDecoder"
    );
    g_ctx.generate_json = (PFN_GFSDK_Aftermath_GpuCrashDump_GenerateJSON)dlsym(
        so, "GFSDK_Aftermath_GpuCrashDump_GenerateJSON"
    );
    g_ctx.get_json = (PFN_GFSDK_Aftermath_GpuCrashDump_GetJSON)dlsym(
        so, "GFSDK_Aftermath_GpuCrashDump_GetJSON"
    );
    atomic_store_explicit(&g_ctx.bound, 1, memory_order_release);
    api_unlock();
    return (uint64_t)(uintptr_t)&g_ctx;
}

static uint64_t try_linux_load_path(const char *path) {
    if (path == NULL || path[0] == '\0') {
        return 0ULL;
    }
    struct stat st;
    if (stat(path, &st) == 0 && S_ISDIR(st.st_mode)) {
        static const char *const kRelSos[] = {
            "libGFSDK_Aftermath_Lib.x64.so",
            "lib/x64/libGFSDK_Aftermath_Lib.x64.so",
            "libGFSDK_Aftermath_Lib.so",
        };
        size_t len = strlen(path);
        for (size_t i = 0; i < sizeof(kRelSos) / sizeof(kRelSos[0]); i++) {
            size_t rlen = strlen(kRelSos[i]);
            char *buf = (char *)malloc(len + rlen + 4u);
            if (buf == NULL) {
                continue;
            }
            snprintf(
                buf,
                len + rlen + 4u,
                "%s%s%s",
                path,
                (len > 0u && path[len - 1u] == '/') ? "" : "/",
                kRelSos[i]
            );
            void *so = dlopen(buf, RTLD_NOW | RTLD_LOCAL);
            free(buf);
            uint64_t handle = bind_linux_handle(so, 1);
            if (handle != 0ULL) {
                return handle;
            }
        }
        return 0ULL;
    }
    return bind_linux_handle(dlopen(path, RTLD_NOW | RTLD_LOCAL), 1);
}

#endif

JGDT_EXPORT uint64_t jgdt_aftermath_attach(void) {
#if defined(_WIN32)
    uint64_t h = bind_win_module(GetModuleHandleW(L"GFSDK_Aftermath_Lib.x64.dll"), 0);
    if (h != 0ULL) {
        return h;
    }
    return bind_win_module(GetModuleHandleW(L"GFSDK_Aftermath_Lib.dll"), 0);
#elif defined(__linux__)
    uint64_t h = bind_linux_handle(dlopen("libGFSDK_Aftermath_Lib.x64.so", RTLD_NOW | RTLD_NOLOAD), 1);
    if (h != 0ULL) {
        return h;
    }
    return bind_linux_handle(dlopen("libGFSDK_Aftermath_Lib.so", RTLD_NOW | RTLD_NOLOAD), 1);
#else
    return 0ULL;
#endif
}

JGDT_EXPORT uint64_t jgdt_aftermath_load_default(void) {
    uint64_t attached = jgdt_aftermath_attach();
    if (attached != 0ULL) {
        return attached;
    }
#if defined(_WIN32)
    uint64_t h = bind_win_module(LoadLibraryW(L"GFSDK_Aftermath_Lib.x64.dll"), 1);
    if (h != 0ULL) {
        return h;
    }
    h = bind_win_module(LoadLibraryW(L"GFSDK_Aftermath_Lib.dll"), 1);
    if (h != 0ULL) {
        return h;
    }
    h = try_win_env_dir(L"NVSDK_AFTERMATH_DIR");
    if (h != 0ULL) {
        return h;
    }
    return try_win_env_dir(L"AFTERMATH_PATH");
#elif defined(__linux__)
    static const char *const kNames[] = {
        "libGFSDK_Aftermath_Lib.x64.so",
        "libGFSDK_Aftermath_Lib.so",
        "./libGFSDK_Aftermath_Lib.x64.so",
    };
    for (size_t i = 0; i < sizeof(kNames) / sizeof(kNames[0]); i++) {
        uint64_t h = bind_linux_handle(dlopen(kNames[i], RTLD_NOW | RTLD_LOCAL), 1);
        if (h != 0ULL) {
            return h;
        }
    }
    const char *envDir = getenv("NVSDK_AFTERMATH_DIR");
    if (envDir != NULL && envDir[0] != '\0') {
        uint64_t h = try_linux_load_path(envDir);
        if (h != 0ULL) {
            return h;
        }
    }
    envDir = getenv("AFTERMATH_PATH");
    if (envDir != NULL && envDir[0] != '\0') {
        return try_linux_load_path(envDir);
    }
    return 0ULL;
#else
    return 0ULL;
#endif
}

JGDT_EXPORT uint64_t jgdt_aftermath_load_path(const jgdt_os_char_t *explicitPath) {
    uint64_t attached = jgdt_aftermath_attach();
    if (attached != 0ULL) {
        return attached;
    }
#if defined(_WIN32)
    return try_win_load_path((const wchar_t *)explicitPath);
#elif defined(__linux__)
    return try_linux_load_path(explicitPath);
#else
    (void)explicitPath;
    return 0ULL;
#endif
}

JGDT_EXPORT void jgdt_aftermath_set_api_version_override(uint32_t version) {
    atomic_store_explicit(&g_api_version_override, version, memory_order_release);
}

JGDT_EXPORT uint32_t jgdt_aftermath_get_negotiated_api_version(uint64_t handle) {
    const JgdtAftermathContext *ctx = as_ctx(handle);
    if (ctx == NULL) {
        return 0u;
    }
    return ctx->negotiated_version;
}

static uint32_t pick_version_list(const JgdtAftermathContext *ctx, uint32_t *outVersions, uint32_t cap) {
    uint32_t count = 0u;
    uint32_t overrideVer = atomic_load_explicit(&g_api_version_override, memory_order_acquire);
    if (overrideVer != 0u) {
        if (cap > 0u) {
            outVersions[count++] = overrideVer;
        }
        return count;
    }
    if (ctx->negotiated_version != 0u) {
        if (cap > 0u) {
            outVersions[count++] = ctx->negotiated_version;
        }
        return count;
    }
    size_t n = sizeof(kCandidateVersions) / sizeof(kCandidateVersions[0]);
    for (size_t i = 0; i < n && count < cap; i++) {
        outVersions[count++] = kCandidateVersions[i];
    }
    return count;
}

JGDT_EXPORT int32_t jgdt_aftermath_enable_gpu_crash_dumps(
    uint64_t handle,
    const jgdt_os_char_t *dumpDir,
    uint32_t watchedApis,
    uint32_t featureFlags
) {
    const JgdtAftermathContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->enable_crash_dumps == NULL) {
        return (int32_t)JGDT_AFTERMATH_RESULT_NOT_AVAILABLE;
    }

    char dirUtf8[JGDT_PATH_MAX_BYTES];
    jgdt_copy_cstr(dirUtf8, sizeof(dirUtf8), ".", NULL);
    if (dumpDir != NULL) {
#if defined(_WIN32)
        const wchar_t *wdir = (const wchar_t *)dumpDir;
        if (wdir[0] != L'\0') {
            int n = WideCharToMultiByte(CP_UTF8, 0, wdir, -1, dirUtf8, (int)sizeof(dirUtf8), NULL, NULL);
            if (n <= 0) {
                jgdt_copy_cstr(dirUtf8, sizeof(dirUtf8), ".", NULL);
            }
        }
#else
        if (dumpDir[0] != '\0') {
            jgdt_copy_cstr(dirUtf8, sizeof(dirUtf8), dumpDir, NULL);
        }
#endif
    }

    data_lock();
    jgdt_copy_cstr(g_dump_dir_utf8, sizeof(g_dump_dir_utf8), dirUtf8, NULL);
    data_unlock();

    uint32_t versions[16];
    uint32_t vcount = pick_version_list(ctx, versions, 16u);
    uint32_t lastRes = JGDT_AFTERMATH_RESULT_FAIL_VERSION_MISMATCH;

    for (uint32_t i = 0u; i < vcount; i++) {
        uint32_t ver = versions[i];
        lastRes = ctx->enable_crash_dumps(
            ver,
            watchedApis,
            featureFlags,
            aftermath_gpu_crash_dump_cb,
            aftermath_shader_debug_info_cb,
            aftermath_description_cb,
            aftermath_resolve_marker_cb,
            NULL
        );
        if (lastRes == JGDT_AFTERMATH_RESULT_SUCCESS) {
            api_lock();
            if (g_ctx.negotiated_version == 0u) {
                g_ctx.negotiated_version = ver;
            }
            api_unlock();
            break;
        }
        if (lastRes != JGDT_AFTERMATH_RESULT_FAIL_VERSION_MISMATCH) {
            break;
        }
    }
    return (int32_t)lastRes;
}

JGDT_EXPORT int32_t jgdt_aftermath_disable_gpu_crash_dumps(uint64_t handle) {
    const JgdtAftermathContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->disable_crash_dumps == NULL) {
        return (int32_t)JGDT_AFTERMATH_RESULT_NOT_AVAILABLE;
    }
    return (int32_t)ctx->disable_crash_dumps();
}

JGDT_EXPORT void jgdt_aftermath_set_description(uint32_t key, const char *value) {
    data_lock();
    int32_t matchIdx = -1;
    int32_t freeIdx = -1;
    for (uint32_t i = 0u; i < JGDT_MAX_DESCRIPTIONS; i++) {
        if (g_descriptions[i].used && g_descriptions[i].key == key) {
            matchIdx = (int32_t)i;
            break;
        }
        if (!g_descriptions[i].used && freeIdx < 0) {
            freeIdx = (int32_t)i;
        }
    }

    if (value == NULL) {
        if (matchIdx >= 0) {
            g_descriptions[matchIdx].used = 0;
            g_descriptions[matchIdx].value[0] = '\0';
        }
        data_unlock();
        return;
    }

    int32_t target = matchIdx >= 0 ? matchIdx : freeIdx;
    if (target >= 0) {
        g_descriptions[target].used = 1;
        g_descriptions[target].key = key;
        jgdt_copy_cstr(g_descriptions[target].value, JGDT_DESC_MAX_BYTES, value, NULL);
    }
    data_unlock();
}

JGDT_EXPORT void jgdt_aftermath_clear_descriptions(void) {
    data_lock();
    memset(g_descriptions, 0, sizeof(g_descriptions));
    data_unlock();
}

JGDT_EXPORT int32_t jgdt_aftermath_get_crash_dump_status(uint64_t handle) {
    const JgdtAftermathContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->get_crash_dump_status == NULL) {
        return JGDT_AFTERMATH_STATUS_UNKNOWN;
    }
    uint32_t status = (uint32_t)JGDT_AFTERMATH_STATUS_UNKNOWN;
    uint32_t res = ctx->get_crash_dump_status(&status);
    if (res != JGDT_AFTERMATH_RESULT_SUCCESS) {
        return JGDT_AFTERMATH_STATUS_UNKNOWN;
    }
    return (int32_t)status;
}

JGDT_EXPORT int32_t jgdt_aftermath_get_dump_count(void) {
    data_lock();
    int32_t count = g_dump_count;
    data_unlock();
    return count;
}

JGDT_EXPORT char *jgdt_aftermath_get_last_dump_path(void) {
    data_lock();
    char *copy = g_last_dump_path[0] != '\0' ? jgdt_strdup_safe(g_last_dump_path) : NULL;
    data_unlock();
    return copy;
}

JGDT_EXPORT uint64_t jgdt_aftermath_record_marker(const char *label) {
    if (label == NULL) {
        return 0ULL;
    }
    data_lock();
    uint64_t id = g_next_marker_id++;
    if (id == 0ULL) {
        id = g_next_marker_id++;
    }
    JgdtMarkerSlot *slot = &g_marker_ring[id % JGDT_MARKER_RING_CAPACITY];
    slot->id = id;
    jgdt_copy_cstr(slot->text, JGDT_MARKER_MAX_BYTES, label, &slot->len);
    data_unlock();
    return id;
}

JGDT_EXPORT char *jgdt_aftermath_resolve_recorded_marker(uint64_t markerId) {
    if (markerId == 0ULL) {
        return NULL;
    }
    data_lock();
    const JgdtMarkerSlot *slot = &g_marker_ring[markerId % JGDT_MARKER_RING_CAPACITY];
    char *copy = (slot->id == markerId) ? jgdt_strdup_safe(slot->text) : NULL;
    data_unlock();
    return copy;
}

JGDT_EXPORT int32_t jgdt_aftermath_dx12_initialize(
    uint64_t handle,
    uint32_t featureFlags,
    uint64_t d3d12Device
) {
    const JgdtAftermathContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->dx12_initialize == NULL) {
        return (int32_t)JGDT_AFTERMATH_RESULT_NOT_AVAILABLE;
    }
    if (d3d12Device == 0ULL) {
        return (int32_t)JGDT_AFTERMATH_RESULT_FAIL_INVALID_PARAMETER;
    }
    uint32_t versions[16];
    uint32_t vcount = pick_version_list(ctx, versions, 16u);
    uint32_t lastRes = JGDT_AFTERMATH_RESULT_FAIL_VERSION_MISMATCH;
    for (uint32_t i = 0u; i < vcount; i++) {
        uint32_t ver = versions[i];
        lastRes = ctx->dx12_initialize(ver, featureFlags, (void *)(uintptr_t)d3d12Device);
        if (lastRes == JGDT_AFTERMATH_RESULT_SUCCESS) {
            api_lock();
            if (g_ctx.negotiated_version == 0u) {
                g_ctx.negotiated_version = ver;
            }
            api_unlock();
            break;
        }
        if (lastRes != JGDT_AFTERMATH_RESULT_FAIL_VERSION_MISMATCH) {
            break;
        }
    }
    return (int32_t)lastRes;
}

JGDT_EXPORT uint64_t jgdt_aftermath_dx12_create_context_handle(uint64_t handle, uint64_t d3d12CommandList) {
    const JgdtAftermathContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->dx12_create_context_handle == NULL || d3d12CommandList == 0ULL) {
        return 0ULL;
    }
    void *outCtx = NULL;
    uint32_t res = ctx->dx12_create_context_handle((void *)(uintptr_t)d3d12CommandList, &outCtx);
    return res == JGDT_AFTERMATH_RESULT_SUCCESS ? (uint64_t)(uintptr_t)outCtx : 0ULL;
}

JGDT_EXPORT int32_t jgdt_aftermath_release_context_handle(uint64_t handle, uint64_t contextHandle) {
    const JgdtAftermathContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->release_context_handle == NULL) {
        return (int32_t)JGDT_AFTERMATH_RESULT_NOT_AVAILABLE;
    }
    if (contextHandle == 0ULL) {
        return (int32_t)JGDT_AFTERMATH_RESULT_FAIL_INVALID_PARAMETER;
    }
    return (int32_t)ctx->release_context_handle((void *)(uintptr_t)contextHandle);
}

JGDT_EXPORT int32_t jgdt_aftermath_set_event_marker(uint64_t handle, uint64_t contextHandle, const char *label) {
    const JgdtAftermathContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->set_event_marker == NULL) {
        return (int32_t)JGDT_AFTERMATH_RESULT_NOT_AVAILABLE;
    }
    if (contextHandle == 0ULL || label == NULL) {
        return (int32_t)JGDT_AFTERMATH_RESULT_FAIL_INVALID_PARAMETER;
    }
    size_t len = strlen(label);
    return (int32_t)ctx->set_event_marker((void *)(uintptr_t)contextHandle, label, (uint32_t)(len + 1u));
}

JGDT_EXPORT int32_t jgdt_aftermath_set_event_marker_id(uint64_t handle, uint64_t contextHandle, uint64_t markerId) {
    const JgdtAftermathContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->set_event_marker == NULL) {
        return (int32_t)JGDT_AFTERMATH_RESULT_NOT_AVAILABLE;
    }
    if (contextHandle == 0ULL || markerId == 0ULL) {
        return (int32_t)JGDT_AFTERMATH_RESULT_FAIL_INVALID_PARAMETER;
    }
    return (int32_t)ctx->set_event_marker((void *)(uintptr_t)contextHandle, (const void *)(uintptr_t)markerId, 0u);
}

JGDT_EXPORT uint64_t jgdt_aftermath_dx12_register_resource(uint64_t handle, uint64_t d3d12Resource) {
    const JgdtAftermathContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->dx12_register_resource == NULL || d3d12Resource == 0ULL) {
        return 0ULL;
    }
    void *outRes = NULL;
    uint32_t res = ctx->dx12_register_resource((void *)(uintptr_t)d3d12Resource, &outRes);
    return res == JGDT_AFTERMATH_RESULT_SUCCESS ? (uint64_t)(uintptr_t)outRes : 0ULL;
}

JGDT_EXPORT int32_t jgdt_aftermath_dx12_unregister_resource(uint64_t handle, uint64_t resourceHandle) {
    const JgdtAftermathContext *ctx = as_ctx(handle);
    if (ctx == NULL || ctx->dx12_unregister_resource == NULL) {
        return (int32_t)JGDT_AFTERMATH_RESULT_NOT_AVAILABLE;
    }
    if (resourceHandle == 0ULL) {
        return (int32_t)JGDT_AFTERMATH_RESULT_FAIL_INVALID_PARAMETER;
    }
    return (int32_t)ctx->dx12_unregister_resource((void *)(uintptr_t)resourceHandle);
}

JGDT_EXPORT char *jgdt_aftermath_decode_to_json(
    uint64_t handle,
    const uint8_t *dumpData,
    int32_t dumpDataCount,
    uint32_t decoderFlags,
    uint32_t formatterFlags
) {
    const JgdtAftermathContext *ctx = as_ctx(handle);
    if (ctx == NULL
        || ctx->create_decoder == NULL
        || ctx->destroy_decoder == NULL
        || ctx->generate_json == NULL
        || ctx->get_json == NULL
        || dumpData == NULL
        || dumpDataCount <= 0) {
        return NULL;
    }

    uint32_t versions[16];
    uint32_t vcount = pick_version_list(ctx, versions, 16u);
    void *decoder = NULL;
    uint32_t res = JGDT_AFTERMATH_RESULT_FAIL_VERSION_MISMATCH;
    for (uint32_t i = 0u; i < vcount; i++) {
        uint32_t ver = versions[i];
        res = ctx->create_decoder(ver, dumpData, (uint32_t)dumpDataCount, &decoder);
        if (res == JGDT_AFTERMATH_RESULT_SUCCESS && decoder != NULL) {
            api_lock();
            if (g_ctx.negotiated_version == 0u) {
                g_ctx.negotiated_version = ver;
            }
            api_unlock();
            break;
        }
        decoder = NULL;
        if (res != JGDT_AFTERMATH_RESULT_FAIL_VERSION_MISMATCH) {
            break;
        }
    }
    if (res != JGDT_AFTERMATH_RESULT_SUCCESS || decoder == NULL) {
        return NULL;
    }

    uint32_t jsonSize = 0u;
    res = ctx->generate_json(
        decoder,
        decoderFlags,
        formatterFlags,
        aftermath_shader_debug_lookup_cb,
        NULL,
        NULL,
        NULL,
        &jsonSize
    );
    if (res != JGDT_AFTERMATH_RESULT_SUCCESS || jsonSize == 0u) {
        (void)ctx->destroy_decoder(decoder);
        return NULL;
    }

    char *jsonBuf = (char *)malloc((size_t)jsonSize + 1u);
    if (jsonBuf == NULL) {
        (void)ctx->destroy_decoder(decoder);
        return NULL;
    }
    res = ctx->get_json(decoder, jsonSize, jsonBuf);
    (void)ctx->destroy_decoder(decoder);
    if (res != JGDT_AFTERMATH_RESULT_SUCCESS) {
        free(jsonBuf);
        return NULL;
    }
    jsonBuf[jsonSize] = '\0';
    return jsonBuf;
}

JGDT_EXPORT void jgdt_aftermath_free_string(char *ptr) {
    free(ptr);
}
