#ifndef JGDT_EXPORT_H
#define JGDT_EXPORT_H

#include <stdint.h>

/* Export visibility and OS path character typedef for the plain-C ABI consumed
 * by Panama FFM downcalls and the thin JNI shell. Core sources must not depend
 * on JNI headers so they can also be compiled and unit-tested without a JDK. */

#if defined(_WIN32)
#  define JGDT_EXPORT __declspec(dllexport)
typedef uint16_t jgdt_os_char_t;
#else
#  define JGDT_EXPORT __attribute__((visibility("default")))
typedef char jgdt_os_char_t;
#endif

#endif /* JGDT_EXPORT_H */
