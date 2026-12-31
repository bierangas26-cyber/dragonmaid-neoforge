# 26.1.2 验证记录 · 2026-12-31

[正式包](../download-cn/dragonmaid-neoforge-26.1.2-1.2.95_hotfix1-neoforge.1.jar) · [SHA-256](../download-cn/sha256.txt) · [上游原版](https://www.curseforge.com/minecraft/mc-mods/iaf-dragon-maid-companion/files/10572474)

使用 Java 25、Gradle 9.4.1、NeoForge 26.1.2.130 和冰火社区版 2.2.4。原作 JAR 的 SHA-256 为 `62029e6e2a04ca9d72340374fbf34a162138f9465a088acb39fd7fca0c27bba4`。

- 运行 `runGameTestServer` 并在隔离的 NeoForge 开发测试服中单独加载成品 JAR，龙女仆 33 项和原版 1 项均通过。包括 87 条配方（83 条主配方和 4 条新版染色配方）、龙晶重绑、五饰品槽、伙伴关系、衣柜、战斗名单与手喂野龙。
- 以临时测试驱动进入隔离单人世界，检查三种龙、两种性别、三个成长阶段共 18 组模型与翼膜、日常与坐姿动画。核对衣柜、装备、知识、关系界面与开局角色预览。在集成服务器上提交战斗名单后，读回僵尸主动攻击、骷髅仅反击两条规则。检查第三人称持刀、蓄力和第一人称释放。未手动走完整个新建世界流程，也未进行独立客户端多人联机。
- 客户端验证使用本地已有的原版资源缓存，部分新版原版音效与字幕未验证。Curios 与 Enigmatic Legacy 的印章联动未启用。

`tools/verify_jar.py` 校验正式包的版本、Java 字节码、Mixin 实体类、JSON、配方、龙钢刀剑、衣柜资源引用和 37 份翼膜模型的 SHA-256。CI 还会校验下载目录的文件摘要。

尚未覆盖所有材质组合、光影环境和长时间多人存档。移植测试使用独立世界。
