# 1.20.1 验证记录 · 2026-12-31

[正式包](../download-cn/dragonmaid-neoforge-1.20.1-1.2.95_hotfix1-neoforge.1.jar) · [SHA-256](../download-cn/sha256.txt) · [上游原版](https://www.curseforge.com/minecraft/mc-mods/iaf-dragon-maid-companion/files/10572474)

使用 Java 17、Gradle 8.14.7、NeoForge 47.1.106 和冰火社区版 1.3.4。原作 JAR 的 SHA-256 为 `62029e6e2a04ca9d72340374fbf34a162138f9465a088acb39fd7fca0c27bba4`。

- 使用 Forge 47.1.3 开发映射构建并重混淆，在 NeoForge 47.1.106 中测试。正式包可在冰火社区版 1.3.1-bugfix 和 1.3.4 的环境启动。独立客户端与本机 1.3.4 服务端完成登录、召唤冰龙和电龙、读取龙钢太刀及四件和服龙铠、检查召回台并正常停服。
- 用 `./gradlew clean build -PsmokeTests` 生成独立测试包，在临时服务端的 `mods` 目录中用它替换正式包。启动后应看到 `DRAGONMAID_SMOKE_PASS`。本次 1.3.4 检查通过 83 个配方、5 种附魔、12 个变体、2 种龙晶、12 个龙蛋、72 个外观目标、8 种印记、6 把龙钢刀剑，以及亲密度、战斗规则和诱饵。再用 `./gradlew clean build` 生成正式包。
- 测试环境未安装 Farmer's Delight。冰火社区版会记录 5 个 `iceandfire:delight/` 联动配方错误，龙女仆的 83 个配方均已加载。
- Windows 下有一次热重载期间的 NightConfig 重复键提示，指向 `humanoidMeleeMode`。检查落盘文件仅一个该键，完整解析正常，用同一份文件重新启动后未复现，文件摘要未变。

`tools/verify_jar.py` 校验正式包的版本、Java 字节码、Mixin 实体类、JSON、配方、龙钢刀剑、衣柜资源引用和 37 份翼膜模型的 SHA-256。CI 还会校验下载目录的文件摘要。

尚未覆盖所有材质组合、光影环境和长时间多人存档。移植测试使用独立世界。

## 1.2.7 历史记录

# 1.20.1 验证记录 · 2026-12-28

本次检查的正式包为 [dragonmaid-neoforge-1.20.1-1.2.7-neoforge.1.jar](../download-cn/dragonmaid-neoforge-1.20.1-1.2.7-neoforge.1.jar)，10,314,587 字节。SHA-256 请核对[校验文件](../download-cn/sha256.txt)。客户端与独立服务端的加载副本和本文件逐字节一致。

## 已验证

- 在 NeoForge 47.1.106、Java 17、Ice and Fire CE 1.3.1-bugfix 下完成联机、生成冰龙与电龙、检查主手武器、和服的头颈身尾四件装备、召回台方块与创造物品栏。测试场景通过命令设置龙的形态与装备。
- [单人开局](screenshots/20261228/starter.png)启用起始伙伴，创建普通难度的生存存档。[首次进入世界](screenshots/20261228/first-login.png)后，人形冰龙出现在身边，玩家获得手册和进度提示，保存退出正常。
- 两次独立服务端冒烟测试分别使用新配置与重启后的配置。验证了 69 条配方、4 种刀剑附魔的适用范围及各级数值、12 种初始龙及龙蛋、格挡起始帧、三圣龙晶和普通龙晶绑定。倒计时命令对火龙和电龙蛋设置剩余时间，对未冻结冰龙蛋返回预期提示。
- 正式包通过 `tools/verify_jar.py` 校验，含 85 项 Mixin 声明、SRG 映射表及 69 条配方，未包含测试订阅器或第三方模组 JAR。

[联机画面](screenshots/20261228/multiplayer.png) · [创造物品栏](screenshots/20261228/creative.png)

## 如何复查

按 [README](../README.md) 配置构建环境。执行 `gradlew.bat clean build -PsmokeTests`，只把输出的 `-smoke.jar` 和前置模组放到临时专用服务端，启动并检查日志。请勿将测试包放进玩家存档或与正式包并装。以下为成功标志。

```text
DRAGONMAID_SMOKE_PASS recipes=69 enchantments=4 variants=12 motion=true crystals=2 eggs=12
```

停止测试服后执行 `gradlew.bat clean build` 生成正式版。测试逻辑见 [PortSmokeTests.java](../src/smoke/java/com/example/dragonmaid/smoke/PortSmokeTests.java)。

## 已知限制

- 未安装 Farmer's Delight 时，CE 报出 5 条 `iceandfire:delight/` 烹饪配方解析错误。Dragon Maid 的 69 条配方全部载入。
- 首次写入配置时，Jupiter 可能提示无法为 `humanoidMeleeMode` 创建界面项。旧测试配置曾触发一次重复键重载异常。新配置和重启实测未复现，前后文件校验值一致，正式包测试中的 TOML 均可解析。
- 未逐项测试完整孵化过程、骑乘相机、光影兼容和多人长时间运行。使用通用渲染路径，光影环境下保守关闭人形龙遮挡剔除。
