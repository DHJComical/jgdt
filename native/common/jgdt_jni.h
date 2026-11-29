#ifndef JGDT_JNI_H
#define JGDT_JNI_H

#include <jni.h>
#include <stdbool.h>
#include <stddef.h>
#include <stdint.h>
#include <stdlib.h>

#include "jgdt_export.h"

/* Stack-buffered JNI string marshalling helpers (C11).
 * Uses GetStringLength + GetStringRegion so that:
 *  - UTF-8 uses standard RFC-3629 UTF-8 (matching FFM Arena.allocateFrom),
 *  - UTF-16 is always explicitly NUL-terminated (unlike GetStringChars),
 *  - Typical strings (< 120 UTF-16 code units for UTF-8, < 264 for UTF-16)
 *    incur zero heap allocations. */

static inline void jgdt_throw_oom(JNIEnv *env) {
    if (!(*env)->ExceptionCheck(env)) {
        jclass oom = (*env)->FindClass(env, "java/lang/OutOfMemoryError");
        if (oom != NULL) {
            (*env)->ThrowNew(env, oom, "Native string marshalling out of memory");
        }
    }
}

typedef struct jgdt_utf8_buf {
    const char *ptr;
    char *heap;
    char stack[512];
} jgdt_utf8_buf;

static inline void jgdt_encode_utf16_to_utf8(const jchar *u16, jsize u16_len, char *dst) {
    for (jsize i = 0; i < u16_len; i++) {
        uint32_t c = (uint32_t)u16[i];
        if (c < 0x80u) {
            *dst++ = (char)c;
        } else if (c < 0x800u) {
            *dst++ = (char)(0xC0u | (c >> 6));
            *dst++ = (char)(0x80u | (c & 0x3Fu));
        } else if (c >= 0xD800u && c <= 0xDBFFu && (i + 1) < u16_len) {
            uint32_t c2 = (uint32_t)u16[i + 1];
            if (c2 >= 0xDC00u && c2 <= 0xDFFFu) {
                uint32_t cp = 0x10000u + (((c - 0xD800u) << 10) | (c2 - 0xDC00u));
                *dst++ = (char)(0xF0u | (cp >> 18));
                *dst++ = (char)(0x80u | ((cp >> 12) & 0x3Fu));
                *dst++ = (char)(0x80u | ((cp >> 6) & 0x3Fu));
                *dst++ = (char)(0x80u | (cp & 0x3Fu));
                i++;
            } else {
                *dst++ = (char)0xEFu;
                *dst++ = (char)0xBFu;
                *dst++ = (char)0xBDu;
            }
        } else if (c >= 0xD800u && c <= 0xDFFFu) {
            *dst++ = (char)0xEFu;
            *dst++ = (char)0xBFu;
            *dst++ = (char)0xBDu;
        } else {
            *dst++ = (char)(0xE0u | (c >> 12));
            *dst++ = (char)(0x80u | ((c >> 6) & 0x3Fu));
            *dst++ = (char)(0x80u | (c & 0x3Fu));
        }
    }
    *dst = '\0';
}

static inline bool jgdt_acquire_utf8(JNIEnv *env, jstring str, jgdt_utf8_buf *out) {
    out->ptr = NULL;
    out->heap = NULL;
    if (str == NULL) {
        return true;
    }
    jsize u16_len = (*env)->GetStringLength(env, str);
    if (u16_len <= 0) {
        out->stack[0] = '\0';
        out->ptr = out->stack;
        return true;
    }
    if (u16_len <= 120) {
        jchar u16[120];
        (*env)->GetStringRegion(env, str, 0, u16_len, u16);
        if ((*env)->ExceptionCheck(env)) {
            return false;
        }
        jgdt_encode_utf16_to_utf8(u16, u16_len, out->stack);
        out->ptr = out->stack;
        return true;
    }
    if ((size_t)u16_len > (SIZE_MAX - 1u) / 3u) {
        jgdt_throw_oom(env);
        return false;
    }
    jchar *u16_heap = (jchar *)malloc((size_t)u16_len * sizeof(jchar));
    if (u16_heap == NULL) {
        jgdt_throw_oom(env);
        return false;
    }
    char *utf8_heap = (char *)malloc((size_t)u16_len * 3u + 1u);
    if (utf8_heap == NULL) {
        free(u16_heap);
        jgdt_throw_oom(env);
        return false;
    }
    (*env)->GetStringRegion(env, str, 0, u16_len, u16_heap);
    if ((*env)->ExceptionCheck(env)) {
        free(u16_heap);
        free(utf8_heap);
        return false;
    }
    jgdt_encode_utf16_to_utf8(u16_heap, u16_len, utf8_heap);
    free(u16_heap);
    out->heap = utf8_heap;
    out->ptr = utf8_heap;
    return true;
}

static inline void jgdt_release_utf8(jgdt_utf8_buf *buf) {
    if (buf->heap != NULL) {
        free(buf->heap);
        buf->heap = NULL;
    }
    buf->ptr = NULL;
}

typedef struct jgdt_utf16_buf {
    const uint16_t *ptr;
    uint16_t *heap;
    uint16_t stack[264];
} jgdt_utf16_buf;

static inline bool jgdt_acquire_utf16(JNIEnv *env, jstring str, jgdt_utf16_buf *out) {
    out->ptr = NULL;
    out->heap = NULL;
    if (str == NULL) {
        return true;
    }
    jsize len = (*env)->GetStringLength(env, str);
    if (len < 0) {
        len = 0;
    }
    if (len < 264) {
        if (len > 0) {
            (*env)->GetStringRegion(env, str, 0, len, (jchar *)out->stack);
            if ((*env)->ExceptionCheck(env)) {
                return false;
            }
        }
        out->stack[len] = 0;
        out->ptr = out->stack;
        return true;
    }
    if ((size_t)len > (SIZE_MAX / sizeof(uint16_t)) - 1u) {
        jgdt_throw_oom(env);
        return false;
    }
    uint16_t *heap = (uint16_t *)malloc(((size_t)len + 1u) * sizeof(uint16_t));
    if (heap == NULL) {
        jgdt_throw_oom(env);
        return false;
    }
    (*env)->GetStringRegion(env, str, 0, len, (jchar *)heap);
    if ((*env)->ExceptionCheck(env)) {
        free(heap);
        return false;
    }
    heap[len] = 0;
    out->heap = heap;
    out->ptr = heap;
    return true;
}

static inline void jgdt_release_utf16(jgdt_utf16_buf *buf) {
    if (buf->heap != NULL) {
        free(buf->heap);
        buf->heap = NULL;
    }
    buf->ptr = NULL;
}

#if defined(_WIN32)
typedef jgdt_utf16_buf jgdt_os_str_buf;

static inline bool jgdt_acquire_os_str(JNIEnv *env, jstring str, jgdt_os_str_buf *out) {
    return jgdt_acquire_utf16(env, str, out);
}

static inline void jgdt_release_os_str(jgdt_os_str_buf *buf) {
    jgdt_release_utf16(buf);
}
#else
typedef jgdt_utf8_buf jgdt_os_str_buf;

static inline bool jgdt_acquire_os_str(JNIEnv *env, jstring str, jgdt_os_str_buf *out) {
    return jgdt_acquire_utf8(env, str, out);
}

static inline void jgdt_release_os_str(jgdt_os_str_buf *buf) {
    jgdt_release_utf8(buf);
}
#endif

static inline jstring jgdt_new_jstring_utf8(JNIEnv *env, const char *utf8) {
    if (utf8 == NULL) {
        return NULL;
    }
    size_t byte_len = 0;
    bool pure_ascii = true;
    while (utf8[byte_len] != '\0') {
        if ((uint8_t)utf8[byte_len] >= 0x80u) {
            pure_ascii = false;
        }
        byte_len++;
    }
    if (pure_ascii) {
        return (*env)->NewStringUTF(env, utf8);
    }
    jchar stack[264];
    jchar *heap = NULL;
    jchar *buf = stack;
    if (byte_len > 264u) {
        if (byte_len > (size_t)INT32_MAX || byte_len > SIZE_MAX / sizeof(jchar)) {
            jgdt_throw_oom(env);
            return NULL;
        }
        heap = (jchar *)malloc(byte_len * sizeof(jchar));
        if (heap == NULL) {
            jgdt_throw_oom(env);
            return NULL;
        }
        buf = heap;
    }
    jsize u16_len = 0;
    const uint8_t *p = (const uint8_t *)utf8;
    const uint8_t *end = p + byte_len;
    while (p < end) {
        uint8_t b0 = p[0];
        if (b0 < 0x80u) {
            buf[u16_len++] = (jchar)b0;
            p += 1;
        } else if (b0 >= 0xC2u && b0 <= 0xDFu && (p + 1) < end) {
            uint8_t b1 = p[1];
            if ((b1 & 0xC0u) == 0x80u) {
                buf[u16_len++] = (jchar)(((uint32_t)(b0 & 0x1Fu) << 6) | (uint32_t)(b1 & 0x3Fu));
                p += 2;
            } else {
                buf[u16_len++] = 0xFFFDu;
                p += 1;
            }
        } else if (b0 >= 0xE0u && b0 <= 0xEFu && (p + 2) < end) {
            uint8_t b1 = p[1];
            uint8_t b2 = p[2];
            bool valid = ((b1 & 0xC0u) == 0x80u) && ((b2 & 0xC0u) == 0x80u)
                && !(b0 == 0xE0u && b1 < 0xA0u)
                && !(b0 == 0xEDu && b1 >= 0xA0u);
            if (valid) {
                uint32_t cp = ((uint32_t)(b0 & 0x0Fu) << 12)
                    | ((uint32_t)(b1 & 0x3Fu) << 6)
                    | (uint32_t)(b2 & 0x3Fu);
                buf[u16_len++] = (jchar)cp;
                p += 3;
            } else {
                buf[u16_len++] = 0xFFFDu;
                p += 1;
            }
        } else if (b0 >= 0xF0u && b0 <= 0xF4u && (p + 3) < end) {
            uint8_t b1 = p[1];
            uint8_t b2 = p[2];
            uint8_t b3 = p[3];
            bool valid = ((b1 & 0xC0u) == 0x80u)
                && ((b2 & 0xC0u) == 0x80u)
                && ((b3 & 0xC0u) == 0x80u)
                && !(b0 == 0xF0u && b1 < 0x90u)
                && !(b0 == 0xF4u && b1 > 0x8Fu);
            if (valid) {
                uint32_t cp = ((uint32_t)(b0 & 0x07u) << 18)
                    | ((uint32_t)(b1 & 0x3Fu) << 12)
                    | ((uint32_t)(b2 & 0x3Fu) << 6)
                    | (uint32_t)(b3 & 0x3Fu);
                uint32_t adj = cp - 0x10000u;
                buf[u16_len++] = (jchar)(0xD800u + (adj >> 10));
                buf[u16_len++] = (jchar)(0xDC00u + (adj & 0x3FFu));
                p += 4;
            } else {
                buf[u16_len++] = 0xFFFDu;
                p += 1;
            }
        } else {
            buf[u16_len++] = 0xFFFDu;
            p += 1;
        }
    }
    jstring result = (*env)->NewString(env, buf, u16_len);
    free(heap);
    return result;
}

#endif /* JGDT_JNI_H */
