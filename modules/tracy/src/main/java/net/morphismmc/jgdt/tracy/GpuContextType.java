package net.morphismmc.jgdt.tracy;

/**
 * Graphics API context types matching Tracy's {@code GpuContextType} enum.
 */
public enum GpuContextType {
    INVALID(0),
    OPENGL(1),
    VULKAN(2),
    OPENCL(3),
    DIRECT3D12(4),
    DIRECT3D11(5),
    METAL(6),
    CUSTOM(7),
    CUDA(8),
    ROCPROF(9),
    WEBGPU(10);

    private final byte nativeValue;

    GpuContextType(int nativeValue) {
        this.nativeValue = (byte) nativeValue;
    }

    public byte nativeValue() {
        return nativeValue;
    }
}
