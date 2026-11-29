#include <stdbool.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>

#if defined(_WIN32)
#include <windows.h>
#endif

#include "jgdt_pix.h"

#if defined(_WIN32)

typedef struct PIXEventsBlockInfo PIXEventsBlockInfo;

typedef struct PIXEventsThreadInfo {
    PIXEventsBlockInfo *block;
    uint64_t *biasedLimit;
    uint64_t *destination;
} PIXEventsThreadInfo;

typedef PIXEventsThreadInfo *(WINAPI *PFN_PIXGetThreadInfo)(void);
typedef uint64_t (WINAPI *PFN_PIXEventsReplaceBlock)(PIXEventsThreadInfo *threadInfo, bool getEarliestTime);
typedef void (WINAPI *PFN_PIXReportCounter)(const wchar_t *name, float value);
typedef void (WINAPI *PFN_PIXNotifyWakeFromFenceSignal)(HANDLE eventHandle);

typedef HRESULT (WINAPI *PFN_PIXBeginCapture2)(DWORD captureFlags, const void *captureParameters);
typedef HRESULT (WINAPI *PFN_PIXEndCapture)(BOOL discard);
typedef DWORD (WINAPI *PFN_PIXGetCaptureState)(void);
typedef HRESULT (WINAPI *PFN_PIXGpuCaptureNextFrames)(const wchar_t *fileName, UINT32 numFrames);
typedef HRESULT (WINAPI *PFN_PIXSetTargetWindow)(HWND hwnd);

typedef struct JgdtPixContext {
    HMODULE runtime_mod;
    HMODULE capturer_mod;
    PFN_PIXGetThreadInfo get_thread_info;
    PFN_PIXEventsReplaceBlock replace_block;
    PFN_PIXReportCounter report_counter;
    PFN_PIXNotifyWakeFromFenceSignal notify_wake;
    PFN_PIXBeginCapture2 begin_capture2;
    PFN_PIXEndCapture end_capture;
    PFN_PIXGetCaptureState get_capture_state;
    PFN_PIXGpuCaptureNextFrames gpu_capture_next_frames;
    PFN_PIXSetTargetWindow set_target_window;
} JgdtPixContext;

static JgdtPixContext g_pix = { 0 };

/* Serializes bind/probe/init writes to g_pix. Readers on the per-frame event
 * path stay lock-free: each function pointer is checked individually before
 * use, so a partially published context degrades gracefully rather than
 * crashing. */
static SRWLOCK g_pix_lock = SRWLOCK_INIT;

#define PIX_EVENT_END_EVENT   0x00
#define PIX_EVENT_BEGIN_EVENT 0x01
#define PIX_EVENT_SET_MARKER  0x02

#define PIX_EVENT_METADATA_HAS_COLOR      0xF0
#define PIX_EVENT_METADATA_STRING_IS_ANSI 0x02

/* Bit 32 of the color argument tags a palette index produced by
 * Pix.colorIndex() — unreachable by 32-bit ARGB colors. Per pix3.h, an
 * indexed event emits no color QWORD; the index rides in the metadata
 * byte's high nibble via PIXEncodeIndexColor ((index & 7) << 4). */
#define PIX_COLOR_INDEX_TAG (1ULL << 32)

#define PIX_EVENTS_SAFE_FAST_COPY_QWORDS 62
#define PIX_EVENTS_BLOCK_END_MARKER      0x00000000000FFF80ULL

static inline uint64_t pix_timestamp(void) {
#if defined(__x86_64__) || defined(_M_X64) || defined(__i386__) || defined(_M_IX86)
    return __builtin_ia32_rdtsc();
#elif defined(__aarch64__) || defined(_M_ARM64)
    uint64_t val = 0;
    __asm__ __volatile__("mrs %0, cntvct_el0" : "=r"(val));
    return val;
#else
    LARGE_INTEGER li;
    QueryPerformanceCounter(&li);
    return (uint64_t)li.QuadPart;
#endif
}

static inline uint64_t pix_encode_event_info(
    uint64_t timestamp,
    uint8_t eventType,
    uint8_t eventSize,
    uint8_t eventMetadata
) {
    return ((timestamp & 0x00000FFFFFFFFFFFULL) << 20)
        | (((uint64_t)eventType & 0x1FULL) << 7)
        | (((uint64_t)eventMetadata & 0xFFULL) << 12)
        | ((uint64_t)eventSize & 0x7FULL);
}

static void pix_copy_ansi_string(uint64_t **destination, const uint64_t *limit, const char *str) {
    uint64_t *dest = *destination;
    if (str == NULL) {
        if (dest < limit) {
            *dest++ = 0ULL;
        }
        *destination = dest;
        return;
    }
    while (dest < limit) {
        uint64_t c = (uint8_t)str[0];
        if (!c) {
            *dest++ = 0ULL;
            break;
        }
        uint64_t x = c;
        c = (uint8_t)str[1];
        if (!c) { *dest++ = x; break; }
        x |= c << 8;
        c = (uint8_t)str[2];
        if (!c) { *dest++ = x; break; }
        x |= c << 16;
        c = (uint8_t)str[3];
        if (!c) { *dest++ = x; break; }
        x |= c << 24;
        c = (uint8_t)str[4];
        if (!c) { *dest++ = x; break; }
        x |= c << 32;
        c = (uint8_t)str[5];
        if (!c) { *dest++ = x; break; }
        x |= c << 40;
        c = (uint8_t)str[6];
        if (!c) { *dest++ = x; break; }
        x |= c << 48;
        c = (uint8_t)str[7];
        if (!c) { *dest++ = x; break; }
        x |= c << 56;
        *dest++ = x;
        str += 8;
    }
    *destination = dest;
}

static void pix_bind_runtime(HMODULE mod) {
    if (mod == NULL) {
        return;
    }
    AcquireSRWLockExclusive(&g_pix_lock);
    g_pix.runtime_mod = mod;
    if (g_pix.get_thread_info == NULL) {
        g_pix.get_thread_info = (PFN_PIXGetThreadInfo)(void *)GetProcAddress(mod, "PIXGetThreadInfo");
    }
    if (g_pix.replace_block == NULL) {
        g_pix.replace_block = (PFN_PIXEventsReplaceBlock)(void *)GetProcAddress(mod, "PIXEventsReplaceBlock");
    }
    if (g_pix.report_counter == NULL) {
        g_pix.report_counter = (PFN_PIXReportCounter)(void *)GetProcAddress(mod, "PIXReportCounter");
    }
    if (g_pix.notify_wake == NULL) {
        g_pix.notify_wake = (PFN_PIXNotifyWakeFromFenceSignal)(void *)GetProcAddress(mod, "PIXNotifyWakeFromFenceSignal");
    }
    ReleaseSRWLockExclusive(&g_pix_lock);
}

static void pix_bind_capturer(HMODULE mod) {
    if (mod == NULL) {
        return;
    }
    AcquireSRWLockExclusive(&g_pix_lock);
    g_pix.capturer_mod = mod;
    if (g_pix.begin_capture2 == NULL) {
        g_pix.begin_capture2 = (PFN_PIXBeginCapture2)(void *)GetProcAddress(mod, "PIXBeginCapture2");
    }
    if (g_pix.end_capture == NULL) {
        g_pix.end_capture = (PFN_PIXEndCapture)(void *)GetProcAddress(mod, "PIXEndCapture");
    }
    if (g_pix.get_capture_state == NULL) {
        g_pix.get_capture_state = (PFN_PIXGetCaptureState)(void *)GetProcAddress(mod, "PIXGetCaptureState");
    }
    if (g_pix.gpu_capture_next_frames == NULL) {
        g_pix.gpu_capture_next_frames = (PFN_PIXGpuCaptureNextFrames)(void *)GetProcAddress(mod, "PIXGpuCaptureNextFrames");
    }
    if (g_pix.set_target_window == NULL) {
        g_pix.set_target_window = (PFN_PIXSetTargetWindow)(void *)GetProcAddress(mod, "PIXSetTargetWindow");
    }
    ReleaseSRWLockExclusive(&g_pix_lock);
}

static void pix_probe_attached_modules(void) {
    pix_bind_runtime(GetModuleHandleW(L"WinPixEventRuntime.dll"));
    HMODULE gpu = GetModuleHandleW(L"WinPixGpuCapturer.dll");
    if (gpu != NULL) {
        pix_bind_capturer(gpu);
    }
    HMODULE timing = GetModuleHandleW(L"WinPixTimingCapturer.dll");
    if (timing != NULL) {
        pix_bind_capturer(timing);
    }
}

static HMODULE pix_find_latest_in_program_files(const wchar_t *dllName) {
    wchar_t progFiles[1024];
    DWORD len = GetEnvironmentVariableW(L"ProgramFiles", progFiles, (DWORD)(sizeof(progFiles) / sizeof(progFiles[0])));
    if (len == 0 || len >= (DWORD)(sizeof(progFiles) / sizeof(progFiles[0]) - 64)) {
        return NULL;
    }
    wchar_t pattern[1200];
    wcscpy(pattern, progFiles);
    wcscat(pattern, L"\\Microsoft PIX\\*");

    WIN32_FIND_DATAW fd;
    HANDLE hFind = FindFirstFileW(pattern, &fd);
    if (hFind == INVALID_HANDLE_VALUE) {
        return NULL;
    }
    wchar_t bestDir[260];
    bestDir[0] = L'\0';
    do {
        if ((fd.dwFileAttributes & FILE_ATTRIBUTE_DIRECTORY) != 0 &&
            wcscmp(fd.cFileName, L".") != 0 &&
            wcscmp(fd.cFileName, L"..") != 0) {
            if (bestDir[0] == L'\0' || wcscmp(fd.cFileName, bestDir) > 0) {
                wcsncpy(bestDir, fd.cFileName, (sizeof(bestDir) / sizeof(bestDir[0])) - 1);
                bestDir[(sizeof(bestDir) / sizeof(bestDir[0])) - 1] = L'\0';
            }
        }
    } while (FindNextFileW(hFind, &fd));
    FindClose(hFind);

    if (bestDir[0] == L'\0') {
        return NULL;
    }
    wchar_t fullPath[1400];
    wcscpy(fullPath, progFiles);
    wcscat(fullPath, L"\\Microsoft PIX\\");
    wcscat(fullPath, bestDir);
    wcscat(fullPath, L"\\");
    wcscat(fullPath, dllName);
    return LoadLibraryW(fullPath);
}

static void pix_emit_cpu_event(uint8_t eventType, uint64_t color, const char *nameUtf8) {
    if (g_pix.get_thread_info == NULL || g_pix.replace_block == NULL) {
        return;
    }
    PIXEventsThreadInfo *ti = g_pix.get_thread_info();
    if (ti == NULL || ti->biasedLimit == NULL) {
        return;
    }
    uint64_t *limit = ti->biasedLimit;
    uint64_t *destination = ti->destination;
    uint64_t time;
    if (destination < limit) {
        time = pix_timestamp();
    } else {
        time = g_pix.replace_block(ti, false);
        if (time == 0) {
            return;
        }
        destination = ti->destination;
        limit = ti->biasedLimit;
        if (destination == NULL || limit == NULL || destination >= limit) {
            return;
        }
    }

    limit += PIX_EVENTS_SAFE_FAST_COPY_QWORDS;
    /* eventSize is a 7-bit field capping an event at 127 QWORDs (eventInfo +
     * color + string); bound the string copy so a long name cannot overflow
     * the field and corrupt every following event in the block. */
    const uint64_t *eventMax = ti->destination + 127;
    if (eventMax < limit) {
        limit = eventMax;
    }
    uint64_t *eventDest = destination++;
    uint8_t metadata = PIX_EVENT_METADATA_STRING_IS_ANSI;
    if (color & PIX_COLOR_INDEX_TAG) {
        /* Indexed palette color: no color QWORD; index in metadata nibble. */
        metadata |= ((uint8_t)color & 0x7u) << 4;
    } else {
        *destination++ = color;
        metadata |= PIX_EVENT_METADATA_HAS_COLOR;
    }
    pix_copy_ansi_string(&destination, limit, nameUtf8 != NULL ? nameUtf8 : "");
    if (destination > ti->destination + 2) {
        /* A truncated string may end without a NUL byte; forcing the last
         * byte to zero terminates it (bytes after an earlier NUL are
         * don't-care padding for PIX readers). */
        destination[-1] &= 0x00FFFFFFFFFFFFFFULL;
    }
    *destination = PIX_EVENTS_BLOCK_END_MARKER;

    uint8_t eventSize = (uint8_t)(destination - ti->destination);
    *eventDest = pix_encode_event_info(time, eventType, eventSize, metadata);
    ti->destination = destination;
}

static void pix_emit_cpu_end_event(void) {
    if (g_pix.get_thread_info == NULL || g_pix.replace_block == NULL) {
        return;
    }
    PIXEventsThreadInfo *ti = g_pix.get_thread_info();
    if (ti == NULL || ti->biasedLimit == NULL) {
        return;
    }
    uint64_t *limit = ti->biasedLimit;
    uint64_t *destination = ti->destination;
    uint64_t time;
    if (destination < limit) {
        time = pix_timestamp();
    } else {
        time = g_pix.replace_block(ti, false);
        if (time == 0) {
            return;
        }
        destination = ti->destination;
        limit = ti->biasedLimit;
        if (destination == NULL || limit == NULL || destination >= limit) {
            return;
        }
    }
    *destination++ = pix_encode_event_info(time, PIX_EVENT_END_EVENT, 1, 0);
    *destination = PIX_EVENTS_BLOCK_END_MARKER;
    ti->destination = destination;
}

static uint64_t current_ctx_handle(void) {
    if (g_pix.get_thread_info != NULL || g_pix.begin_capture2 != NULL || g_pix.report_counter != NULL) {
        return (uint64_t)(uintptr_t)&g_pix;
    }
    return 0;
}

#endif // _WIN32

JGDT_EXPORT void jgdt_pix_begin_event_utf8(uint64_t handle, uint64_t color, const char *nameUtf8) {
#if defined(_WIN32)
    if (handle != 0ULL && nameUtf8 != NULL) {
        pix_emit_cpu_event(PIX_EVENT_BEGIN_EVENT, color, nameUtf8);
    }
#else
    (void)handle; (void)color; (void)nameUtf8;
#endif
}

JGDT_EXPORT void jgdt_pix_end_event(uint64_t handle) {
#if defined(_WIN32)
    if (handle != 0ULL) {
        pix_emit_cpu_end_event();
    }
#else
    (void)handle;
#endif
}

JGDT_EXPORT void jgdt_pix_set_marker_utf8(uint64_t handle, uint64_t color, const char *nameUtf8) {
#if defined(_WIN32)
    if (handle != 0ULL && nameUtf8 != NULL) {
        pix_emit_cpu_event(PIX_EVENT_SET_MARKER, color, nameUtf8);
    }
#else
    (void)handle; (void)color; (void)nameUtf8;
#endif
}

JGDT_EXPORT uint64_t jgdt_pix_attach(void) {
#if defined(_WIN32)
    pix_probe_attached_modules();
    return current_ctx_handle();
#else
    return 0ULL;
#endif
}

JGDT_EXPORT uint64_t jgdt_pix_load_utf16(const uint16_t *pathUtf16) {
#if defined(_WIN32)
    const wchar_t *wpath = (const wchar_t *)pathUtf16;
    pix_probe_attached_modules();
    if (wpath != NULL && wpath[0] != L'\0') {
        DWORD attrs = GetFileAttributesW(wpath);
        if (attrs != INVALID_FILE_ATTRIBUTES && (attrs & FILE_ATTRIBUTE_DIRECTORY) != 0) {
            size_t len = wcslen(wpath);
            wchar_t *buf = (wchar_t *)malloc((len + 64) * sizeof(wchar_t));
            if (buf != NULL) {
                wcscpy(buf, wpath);
                if (len > 0 && buf[len - 1] != L'\\' && buf[len - 1] != L'/') {
                    buf[len++] = L'\\';
                }
                wcscpy(buf + len, L"WinPixEventRuntime.dll");
                pix_bind_runtime(LoadLibraryW(buf));
                free(buf);
            }
        } else {
            pix_bind_runtime(LoadLibraryW(wpath));
        }
        return current_ctx_handle();
    }

    /* An empty explicit path counts as "attempted and failed": keep whatever the
     * probe found but never fall back to a default bind. Only a NULL path
     * triggers the default bind below. */
    if (wpath != NULL) {
        return current_ctx_handle();
    }

    if (g_pix.runtime_mod == NULL) {
        HMODULE mod = LoadLibraryW(L"WinPixEventRuntime.dll");
        if (mod == NULL) {
            mod = pix_find_latest_in_program_files(L"WinPixEventRuntime.dll");
        }
        pix_bind_runtime(mod);
    }
    return current_ctx_handle();
#else
    (void)pathUtf16;
    return 0ULL;
#endif
}

JGDT_EXPORT int32_t jgdt_pix_load_capturer(int32_t gpuCapturer) {
#if defined(_WIN32)
    const wchar_t *dll = gpuCapturer != 0 ? L"WinPixGpuCapturer.dll" : L"WinPixTimingCapturer.dll";
    HMODULE mod = GetModuleHandleW(dll);
    if (mod == NULL) {
        mod = LoadLibraryW(dll);
    }
    if (mod == NULL) {
        mod = pix_find_latest_in_program_files(dll);
    }
    if (mod != NULL) {
        pix_bind_capturer(mod);
        return 1;
    }
    return 0;
#else
    (void)gpuCapturer;
    return 0;
#endif
}

JGDT_EXPORT void jgdt_pix_report_counter_utf16(uint64_t handle, const uint16_t *nameUtf16, float value) {
#if defined(_WIN32)
    if (handle != 0ULL && nameUtf16 != NULL && g_pix.report_counter != NULL) {
        g_pix.report_counter((const wchar_t *)nameUtf16, value);
    }
#else
    (void)handle; (void)nameUtf16; (void)value;
#endif
}

JGDT_EXPORT int32_t jgdt_pix_begin_capture_utf16(uint64_t handle, int32_t flags, const uint16_t *fileNameUtf16) {
#if defined(_WIN32)
    if (handle == 0ULL || g_pix.begin_capture2 == NULL) {
        return (int32_t)E_FAIL;
    }
    if (fileNameUtf16 == NULL) {
        return (int32_t)g_pix.begin_capture2((DWORD)flags, NULL);
    }
    /* PIXCaptureParameters/TimingCaptureParameters grew fields in newer
     * WinPixEventRuntime releases; pass an oversized zeroed buffer so the
     * runtime never reads past our stack allocation. */
    struct {
        const wchar_t *FileName;
        uint8_t Padding[512 - sizeof(const wchar_t *)];
    } params;
    memset(&params, 0, sizeof(params));
    params.FileName = (const wchar_t *)fileNameUtf16;
    return (int32_t)g_pix.begin_capture2((DWORD)flags, &params);
#else
    (void)handle; (void)flags; (void)fileNameUtf16;
    return -1;
#endif
}

JGDT_EXPORT int32_t jgdt_pix_end_capture(uint64_t handle, int32_t discard) {
#if defined(_WIN32)
    if (handle == 0ULL || g_pix.end_capture == NULL) {
        return (int32_t)E_FAIL;
    }
    return (int32_t)g_pix.end_capture(discard != 0 ? TRUE : FALSE);
#else
    (void)handle; (void)discard;
    return -1;
#endif
}

JGDT_EXPORT int32_t jgdt_pix_get_capture_state(uint64_t handle) {
#if defined(_WIN32)
    if (handle == 0ULL || g_pix.get_capture_state == NULL) {
        return 0;
    }
    return (int32_t)g_pix.get_capture_state();
#else
    (void)handle;
    return 0;
#endif
}

JGDT_EXPORT int32_t jgdt_pix_gpu_capture_next_frames_utf16(uint64_t handle, const uint16_t *fileNameUtf16, int32_t numFrames) {
#if defined(_WIN32)
    if (handle == 0ULL || g_pix.gpu_capture_next_frames == NULL || fileNameUtf16 == NULL) {
        return (int32_t)E_FAIL;
    }
    return (int32_t)g_pix.gpu_capture_next_frames((const wchar_t *)fileNameUtf16, (UINT32)numFrames);
#else
    (void)handle; (void)fileNameUtf16; (void)numFrames;
    return -1;
#endif
}

JGDT_EXPORT int32_t jgdt_pix_set_target_window(uint64_t handle, uint64_t hwnd) {
#if defined(_WIN32)
    if (handle == 0ULL || g_pix.set_target_window == NULL) {
        return (int32_t)E_FAIL;
    }
    return (int32_t)g_pix.set_target_window((HWND)(uintptr_t)hwnd);
#else
    (void)handle; (void)hwnd;
    return -1;
#endif
}
