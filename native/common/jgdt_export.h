#ifndef JGDT_EXPORT_H
#define JGDT_EXPORT_H

/* Export visibility for the plain-C ABI consumed by Panama FFM downcalls.
 * The JNI layer keeps using JNIEXPORT/JNICALL from <jni.h>; core sources must
 * not depend on JNI headers so they can also be compiled and unit-tested
 * without a JDK. */

#if defined(_WIN32)
#  define JGDT_EXPORT __declspec(dllexport)
#else
#  define JGDT_EXPORT __attribute__((visibility("default")))
#endif

#endif /* JGDT_EXPORT_H */
