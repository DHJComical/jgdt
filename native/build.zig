const std = @import("std");

const Lang = enum { c, cpp };

const License = struct {
    /// Path relative to the dependency package root (or repo root for repo_licenses).
    from: []const u8,
    /// Installed path relative to prefix, under META-INF/licenses/.
    to: []const u8,
};

const DepSpec = struct {
    /// Dependency name as declared in build.zig.zon. Fetched lazily, only when
    /// a module that references it is actually compiled.
    zon_name: []const u8,
    /// Include directories added to the compile, relative to package root.
    includes: []const []const u8 = &.{},
    /// C/C++ sources compiled into the library, relative to package root.
    sources: []const []const u8 = &.{},
    /// Upstream license files installed into META-INF/licenses/.
    licenses: []const License = &.{},
};

const ModuleSpec = struct {
    lang: Lang,
    /// Handwritten native core sources, relative to this file's directory (native/).
    sources: []const []const u8,
    /// Extra include directories relative to native/.
    includes: []const []const u8 = &.{},
    /// Extra per-module C/C++ flags (defines, warning suppressions).
    flags: []const []const u8 = &.{},
    windows_libs: []const []const u8 = &.{},
    linux_libs: []const []const u8 = &.{},
    macos_libs: []const []const u8 = &.{},
    dep: ?DepSpec = null,
    /// Repo-local files installed into META-INF/licenses/ (e.g. the vendored PIX header license).
    repo_licenses: []const License = &.{},
};

const specs = std.StaticStringMap(ModuleSpec).initComptime(.{
    .{ "tracy", ModuleSpec{
        .lang = .cpp,
        .sources = &.{
            "../modules/tracy/native/src/jgdt_tracy.cpp",
            "../modules/tracy/native/src/jgdt_tracy_client.cpp",
        },
        .flags = &.{
            "-DTRACY_ENABLE",
            "-DTRACY_ON_DEMAND",
            "-DTRACY_FIBERS",
            "-DTRACY_NO_CALLSTACK",
            "-DTRACY_NO_SYSTEM_TRACING",
            "-Wno-unused-parameter",
            "-Wno-missing-field-initializers",
        },
        .windows_libs = &.{ "ws2_32", "dbghelp", "advapi32", "user32", "ole32", "secur32" },
        .linux_libs = &.{ "pthread", "dl" },
        .macos_libs = &.{"pthread"},
        .dep = .{
            .zon_name = "tracy",
            .includes = &.{"public"},
            .licenses = &.{
                .{ .from = "LICENSE", .to = "tracy/LICENSE" },
                .{ .from = "public/libbacktrace/LICENSE", .to = "libbacktrace/LICENSE" },
            },
        },
    } },
    .{ "itt", ModuleSpec{
        .lang = .c,
        .sources = &.{
            "../modules/itt/native/src/jgdt_itt.c",
        },
        .flags = &.{
            "-Wno-unused-parameter",
            "-Wno-unused-function",
            "-Wno-sign-compare",
            "-Wno-missing-field-initializers",
        },
        .linux_libs = &.{ "dl", "pthread" },
        .macos_libs = &.{"pthread"},
        .dep = .{
            .zon_name = "ittapi",
            .includes = &.{ "include", "src/ittnotify" },
            .sources = &.{"src/ittnotify/ittnotify_static.c"},
            .licenses = &.{
                .{ .from = "LICENSES/BSD-3-Clause.txt", .to = "ittapi/BSD-3-Clause.txt" },
                .{ .from = "LICENSES/GPL-2.0-only.txt", .to = "ittapi/GPL-2.0-only.txt" },
            },
        },
    } },
    .{ "nvtx", ModuleSpec{
        .lang = .c,
        .sources = &.{
            "../modules/nvtx/native/src/jgdt_nvtx.c",
        },
        .linux_libs = &.{"dl"},
        .dep = .{
            .zon_name = "nvtx",
            .includes = &.{"c/include"},
            .licenses = &.{
                .{ .from = "LICENSE.txt", .to = "nvtx/LICENSE.txt" },
            },
        },
    } },
    .{ "pix", ModuleSpec{
        .lang = .c,
        .sources = &.{
            "../modules/pix/native/src/jgdt_pix.c",
        },
        .includes = &.{"../modules/pix/native/include"},
        .repo_licenses = &.{
            .{ .from = "../modules/pix/native/include/PIX-LICENSE.txt", .to = "pix/PIX-LICENSE.txt" },
        },
    } },
    .{ "renderdoc", ModuleSpec{
        .lang = .c,
        .sources = &.{
            "../modules/renderdoc/native/src/jgdt_renderdoc.c",
        },
        .windows_libs = &.{"advapi32"},
        .linux_libs = &.{"dl"},
        .dep = .{
            .zon_name = "renderdoc",
            .includes = &.{"renderdoc/api/app"},
            .licenses = &.{
                .{ .from = "LICENSE.md", .to = "renderdoc/LICENSE.md" },
            },
        },
    } },
    .{ "signpost", ModuleSpec{
        .lang = .c,
        .sources = &.{
            "../modules/signpost/native/src/jgdt_signpost.c",
        },
        .macos_libs = &.{"pthread"},
    } },
    .{ "aftermath", ModuleSpec{
        .lang = .c,
        .sources = &.{
            "../modules/aftermath/native/src/jgdt_aftermath.c",
        },
        .linux_libs = &.{ "dl", "pthread" },
    } },
});

const common_flags: []const []const u8 = &.{
    "-fvisibility=hidden",
    "-Wall",
    "-Wextra",
};

const windows_defines: []const []const u8 = &.{
    "-DWIN32_LEAN_AND_MEAN",
    "-DUNICODE",
    "-D_UNICODE",
};

pub fn build(b: *std.Build) void {
    const target = b.standardTargetOptions(.{});
    const optimize = b.standardOptimizeOption(.{});

    const module_name = b.option(
        []const u8,
        "module",
        "Native module to compile (tracy/itt/nvtx/pix/renderdoc/signpost/aftermath). Omit to fetch dependencies only.",
    ) orelse return;

    const spec = specs.get(module_name) orelse
        std.debug.panic("unknown -Dmodule value '{s}'; expected one of: tracy, itt, nvtx, pix, renderdoc, signpost, aftermath", .{module_name});

    const fetch_only = b.option(
        bool,
        "fetch_only",
        "Only trigger lazy dependency fetch for -Dmodule without configuring compilation.",
    ) orelse false;

    // All -D options must be registered before the lazyDependency early
    // return below: zig validates the command line at the end of every
    // configure pass, including passes that abort early because a lazy
    // dependency is not fetched yet. Options registered only after that
    // point are reported as "invalid option" on a cold package cache,
    // which kills the run before the dependency can be fetched.
    // Required-value validation is deferred until after the fetch.
    const libname = b.option([]const u8, "libname", "Output library base name") orelse
        b.fmt("jgdt_{s}", .{module_name});
    const jdk_include = b.option([]const u8, "jdk_include", "Path to $JAVA_HOME/include");
    const jni_md = b.option([]const u8, "jni_md", "Directory containing generated jni_md.h");
    const jni_headers = b.option([]const u8, "jni_headers", "Directory containing javac -h generated headers");
    const jni_c = b.option([]const u8, "jni_c", "Path to generated jgdt_<mod>_jni.c");
    const c_abi_include = b.option([]const u8, "c_abi_include", "Directory containing generated jgdt_<mod>.h");
    const install_subdir = b.option(
        []const u8,
        "install_subdir",
        "Install directory for the shared library, relative to prefix",
    ) orelse "lib";

    const dep: ?*std.Build.Dependency = if (spec.dep) |d|
        b.lazyDependency(d.zon_name, .{}) orelse return
    else
        null;

    if (fetch_only) return;

    const jdk_include_dir = jdk_include orelse
        std.debug.panic("missing -Djdk_include", .{});
    const jni_md_dir = jni_md orelse
        std.debug.panic("missing -Djni_md", .{});
    const jni_headers_dir = jni_headers orelse
        std.debug.panic("missing -Djni_headers", .{});
    const jni_c_path = jni_c orelse
        std.debug.panic("missing -Djni_c", .{});
    const c_abi_include_dir = c_abi_include orelse
        std.debug.panic("missing -Dc_abi_include", .{});

    const mod = b.createModule(.{
        .target = target,
        .optimize = optimize,
        .link_libc = true,
        .link_libcpp = spec.lang == .cpp,
        .strip = true,
        .pic = true,
    });

    mod.addIncludePath(b.path("common"));
    mod.addIncludePath(.{ .cwd_relative = c_abi_include_dir });
    mod.addIncludePath(.{ .cwd_relative = jdk_include_dir });
    mod.addIncludePath(.{ .cwd_relative = jni_md_dir });
    mod.addIncludePath(.{ .cwd_relative = jni_headers_dir });
    for (spec.includes) |inc| {
        mod.addIncludePath(b.path(inc));
    }

    var flags: std.ArrayList([]const u8) = .empty;
    flags.appendSlice(b.allocator, common_flags) catch @panic("OOM");
    flags.append(b.allocator, switch (spec.lang) {
        .c => "-std=c11",
        .cpp => "-std=c++17",
    }) catch @panic("OOM");
    flags.appendSlice(b.allocator, spec.flags) catch @panic("OOM");
    if (target.result.os.tag == .windows) {
        flags.appendSlice(b.allocator, windows_defines) catch @panic("OOM");
    }

    mod.addCSourceFiles(.{
        .files = spec.sources,
        .flags = flags.items,
        .language = switch (spec.lang) {
            .c => .c,
            .cpp => .cpp,
        },
    });

    // Generated JNI shell always compiles as C11 (even for C++ modules like tracy).
    var cflags: std.ArrayList([]const u8) = .empty;
    for (flags.items) |f| {
        if (std.mem.eql(u8, f, "-std=c++17") or std.mem.eql(u8, f, "-std=c11")) continue;
        cflags.append(b.allocator, f) catch @panic("OOM");
    }
    cflags.append(b.allocator, "-std=c11") catch @panic("OOM");
    mod.addCSourceFile(.{
        .file = .{ .cwd_relative = jni_c_path },
        .flags = cflags.items,
        .language = .c,
    });

    if (dep) |d| {
        const dep_spec = spec.dep.?;
        for (dep_spec.includes) |inc| {
            mod.addIncludePath(d.path(inc));
        }
        for (dep_spec.sources) |src| {
            mod.addCSourceFile(.{
                .file = d.path(src),
                .flags = cflags.items,
                .language = .c,
            });
        }
        for (dep_spec.licenses) |lic| {
            const install_file = b.addInstallFile(
                d.path(lic.from),
                b.fmt("META-INF/licenses/{s}", .{lic.to}),
            );
            b.getInstallStep().dependOn(&install_file.step);
        }
    }

    for (spec.repo_licenses) |lic| {
        const install_file = b.addInstallFile(
            b.path(lic.from),
            b.fmt("META-INF/licenses/{s}", .{lic.to}),
        );
        b.getInstallStep().dependOn(&install_file.step);
    }

    const libs = switch (target.result.os.tag) {
        .windows => spec.windows_libs,
        .linux => spec.linux_libs,
        .macos => spec.macos_libs,
        else => &.{},
    };
    for (libs) |lib| {
        mod.linkSystemLibrary(lib, .{});
    }

    const lib = b.addLibrary(.{
        .linkage = .dynamic,
        .name = libname,
        .root_module = mod,
    });
    const install = b.addInstallArtifact(lib, .{
        .dest_dir = .{ .override = .{ .custom = install_subdir } },
        .implib_dir = .disabled,
        .pdb_dir = .disabled,
    });
    b.getInstallStep().dependOn(&install.step);
}
