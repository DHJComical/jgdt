#ifndef JGDT_RENDERDOC_H
#define JGDT_RENDERDOC_H

#include <stdint.h>
#include "jgdt_export.h"

#ifdef __cplusplus
extern "C" {
#endif

/* Plain-C ABI for jgdt_renderdoc: consumed by the Java 22+ Panama FFM fast
 * path and by the thin JNI shell in jgdt_renderdoc_jni.c. No JNI types appear
 * here.
 *
 * *_utf8 entry points take modified/standard UTF-8; *_utf16 takes UTF-16 code
 * units (jchar-compatible) so the JNI shell keeps full path fidelity on
 * Windows. */

JGDT_EXPORT uint64_t jgdt_renderdoc_attach(void);
JGDT_EXPORT uint64_t jgdt_renderdoc_load_utf8(const char *pathUtf8);
JGDT_EXPORT uint64_t jgdt_renderdoc_load_utf16(const uint16_t *pathUtf16);
JGDT_EXPORT int32_t jgdt_renderdoc_enable_vulkan_implicit_layer(void);
JGDT_EXPORT uint64_t jgdt_renderdoc_device_pointer_from_vk_instance(uint64_t vkInstance);
JGDT_EXPORT void jgdt_renderdoc_get_api_version(uint64_t handle, int32_t *outVersion3);
JGDT_EXPORT int32_t jgdt_renderdoc_set_capture_option_u32(uint64_t handle, int32_t option, int32_t value);
JGDT_EXPORT int32_t jgdt_renderdoc_set_capture_option_f32(uint64_t handle, int32_t option, float value);
JGDT_EXPORT int32_t jgdt_renderdoc_get_capture_option_u32(uint64_t handle, int32_t option);
JGDT_EXPORT float jgdt_renderdoc_get_capture_option_f32(uint64_t handle, int32_t option);
JGDT_EXPORT void jgdt_renderdoc_set_focus_toggle_keys(uint64_t handle, const int32_t *keys, int32_t count);
JGDT_EXPORT void jgdt_renderdoc_set_capture_keys(uint64_t handle, const int32_t *keys, int32_t count);
JGDT_EXPORT int32_t jgdt_renderdoc_get_overlay_bits(uint64_t handle);
JGDT_EXPORT void jgdt_renderdoc_mask_overlay_bits(uint64_t handle, int32_t andMask, int32_t orMask);
JGDT_EXPORT void jgdt_renderdoc_remove_hooks(uint64_t handle);
JGDT_EXPORT void jgdt_renderdoc_unload_crash_handler(uint64_t handle);
JGDT_EXPORT void jgdt_renderdoc_set_capture_file_path_template(uint64_t handle, const char *pathTemplate);
JGDT_EXPORT const char *jgdt_renderdoc_get_capture_file_path_template(uint64_t handle);
JGDT_EXPORT int32_t jgdt_renderdoc_get_num_captures(uint64_t handle);
JGDT_EXPORT int32_t jgdt_renderdoc_get_capture(uint64_t handle, uint32_t index, char *pathBuf, uint32_t *pathLenInOut, uint64_t *outTimestamp);
JGDT_EXPORT void jgdt_renderdoc_set_capture_file_comments(uint64_t handle, const char *filePath, const char *comments);
JGDT_EXPORT int32_t jgdt_renderdoc_is_target_control_connected(uint64_t handle);
JGDT_EXPORT int32_t jgdt_renderdoc_launch_replay_ui(uint64_t handle, int32_t connectTargetControl, const char *cmdline);
JGDT_EXPORT int32_t jgdt_renderdoc_show_replay_ui(uint64_t handle);
JGDT_EXPORT void jgdt_renderdoc_set_active_window(uint64_t handle, uint64_t device, uint64_t wndHandle);
JGDT_EXPORT void jgdt_renderdoc_trigger_capture(uint64_t handle);
JGDT_EXPORT void jgdt_renderdoc_trigger_multi_frame_capture(uint64_t handle, int32_t numFrames);
JGDT_EXPORT void jgdt_renderdoc_start_frame_capture(uint64_t handle, uint64_t device, uint64_t wndHandle);
JGDT_EXPORT int32_t jgdt_renderdoc_is_frame_capturing(uint64_t handle);
JGDT_EXPORT int32_t jgdt_renderdoc_end_frame_capture(uint64_t handle, uint64_t device, uint64_t wndHandle);
JGDT_EXPORT int32_t jgdt_renderdoc_discard_frame_capture(uint64_t handle, uint64_t device, uint64_t wndHandle);
JGDT_EXPORT void jgdt_renderdoc_set_capture_title(uint64_t handle, const char *title);
JGDT_EXPORT int32_t jgdt_renderdoc_set_object_annotation_string(uint64_t handle, uint64_t device, uint64_t objectPtr, const char *key, const char *value);
JGDT_EXPORT int32_t jgdt_renderdoc_set_object_annotation_scalar(uint64_t handle, uint64_t device, uint64_t objectPtr, const char *key, int32_t type, int64_t ival, double dval);
JGDT_EXPORT int32_t jgdt_renderdoc_set_gl_object_annotation_string(uint64_t handle, uint64_t device, uint32_t glIdentifier, uint32_t glName, const char *key, const char *value);
JGDT_EXPORT int32_t jgdt_renderdoc_clear_gl_object_annotation(uint64_t handle, uint64_t device, uint32_t glIdentifier, uint32_t glName, const char *key);
JGDT_EXPORT int32_t jgdt_renderdoc_set_command_annotation_string(uint64_t handle, uint64_t device, uint64_t queueOrCmdBuf, const char *key, const char *value);
JGDT_EXPORT int32_t jgdt_renderdoc_set_command_annotation_scalar(uint64_t handle, uint64_t device, uint64_t queueOrCmdBuf, const char *key, int32_t type, int64_t ival, double dval);
JGDT_EXPORT int32_t jgdt_renderdoc_set_command_annotation_float_vec(uint64_t handle, uint64_t device, uint64_t queueOrCmdBuf, const char *key, const float *vec, int32_t len);
JGDT_EXPORT int32_t jgdt_renderdoc_set_command_annotation_int_vec(uint64_t handle, uint64_t device, uint64_t queueOrCmdBuf, const char *key, const int32_t *vec, int32_t len);

#ifdef __cplusplus
} /* extern "C" */
#endif

#endif /* JGDT_RENDERDOC_H */
