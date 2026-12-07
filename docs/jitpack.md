# JitPack 构建

根目录的 `jitpack.yml` 先通过 SDKMAN 安装并选择 Temurin 25.0.1，再执行：

```sh
./gradlew publishToMavenLocal -Pjgdt.allTargets=true --no-daemon --no-parallel --max-workers=1
```

JDK 25 用于构建插件和 Multi-Release 类；基础 Java 类继续按上游配置生成 Java 8 字节码。
`jgdt.allTargets=true` 构建各模块声明的全部平台，Tracy 的 native 以独立 classifier 发布。
构建串行执行，生成主 Jar、sources、javadoc、POM 及 native 归档后写入 Maven Local，供 JitPack 收集。

使用者必须固定成功构建的提交或标签，并在接入前检查 JitPack 的模块列表、POM 和目标平台的 native 包。
禁止仅以 Git 推送成功判断 Maven 产物可用。JitPack 的构建日志必须显示成功，实际依赖下载必须成功。

JitPack 构建使用 `publishToMavenLocal`，上游远程 Maven 发布的签名检查继续保留。

## Gradle 接入

各模块的 group 为 `com.github.DHJComical.jgdt`，artifactId 保留 `jgdt-` 前缀。
将下面的 `<commit>` 替换为 JitPack 已成功构建的固定提交版本：

```groovy
repositories {
    maven { url = uri("https://jitpack.io") }
}

def jgdtVersion = "<commit>"

dependencies {
    implementation "com.github.DHJComical.jgdt:jgdt-profiler:${jgdtVersion}"
    implementation "com.github.DHJComical.jgdt:jgdt-jfr:${jgdtVersion}"
    implementation "com.github.DHJComical.jgdt:jgdt-tracy:${jgdtVersion}"
    runtimeOnly "com.github.DHJComical.jgdt:jgdt-tracy:${jgdtVersion}:natives-windows-x86_64"
}
```

Tracy 的 native classifier 包括 Windows、Linux、macOS 各自的 x86_64 和 aarch64，
格式为 `natives-<系统>-<架构>`，其中 macOS 使用 `macos`。
按目标平台引入需要的包；要分发所有平台时，必须显式包含六个 classifier。
其余模块为 `jgdt-renderdoc`、`jgdt-nvtx`、`jgdt-itt`、`jgdt-pix`、`jgdt-signpost`、`jgdt-aftermath`，
各自声明的 native 平台直接打包在模块主 Jar 内。

## 构建验证记录

2026-12-07，本地全平台 `publishToMavenLocal` 与 `build` 均通过，
模块测试 35 项，其中 34 项通过、1 项跳过，格式检查通过。
提交 `7398f6c` 在 JitPack 的 `latest` 镜像上构建成功，九个模块均被收集。
此前 `b2f7d42` 在 `default` 镜像上因 Zig 的 `manifest_stat Unexpected` 失败；
成功构建环境的内核为 Linux 6.8，工作目录和临时目录的 `statx` 调用均成功。
