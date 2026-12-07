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
