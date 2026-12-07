# Tracy 连接编号

`Tracy.connectionId()` 返回当前采集连接的编号；未连接或 native 不可用时返回零。
按需采集每次重连都会产生新编号。JNI 和 Java 25 FFM 读取同一个 native 连接状态。

异步 GPU 查询必须记录开始时的非零编号，结束区间和发送时间戳前必须再次比较编号。
编号不同意味着结果属于已结束的采集，必须丢弃该结果并释放宿主查询资源。
禁止把旧查询时间戳发送给新连接，否则 Tracy 会因找不到对应 GPU 区间而崩溃。

本地修复版本为 `jgdt-tracy:0.15.0-0.1.0-local-session.1`。
主 Jar 必须搭配相同版本的 native，旧 native 不包含连接编号入口。

2026-12-07，绑定生成器测试、Tracy 模块测试及六平台 native 构建通过。
Actinium 最终 DEBUG Jar 在 Java 21 JNI 和 Java 25 FFM 下各完成两次官方采集器连接，
延迟 GPU 查询跨连接测试和捕获文件 GPU 导出检查通过。
