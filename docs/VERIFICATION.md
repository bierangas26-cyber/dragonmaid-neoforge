# 1.21.1 验证记录 · 2026-12-31

[正式包](../download-cn/dragonmaid-neoforge-1.21.1-1.2.95_hotfix1-neoforge.1.jar) · [SHA-256](../download-cn/sha256.txt) · [上游原版](https://www.curseforge.com/minecraft/mc-mods/iaf-dragon-maid-companion/files/10572474)

使用 Java 21、Gradle 8.8、NeoForge 21.1.264 和冰火社区版 2.2.4。原作 JAR 的 SHA-256 为 `62029e6e2a04ca9d72340374fbf34a162138f9465a088acb39fd7fca0c27bba4`。

- NeoForge 21.1.264 下，分别使用 CE 2.2 和 2.2.4 运行游戏测试，均为 33/33。覆盖配方与进度、五类附魔、印章升级、龙铠染色、三圣龙晶重绑、五饰品槽、伙伴关系、衣柜存档、战斗名单、诱饵和手喂野龙。
- CE 2.2.4 下，NeoForge 21.1.264 客户端进入 21.1.248 本机专用服。召唤冰龙和电龙，核对冰龙的龙钢太刀、四件和服龙铠与召回台。修正模型字节后，客户端资源重载未再报告翼膜摘要不匹配。
- 正式包在加载 Curios 9.5.1、Enigmatic Legacy Plus 1.1.3 和 Caelus 7.0.1 的专用服中通过启动及召回台检查。未逐步实测可选联动的完整仪式。

`tools/verify_jar.py` 校验正式包的版本、Java 字节码、Mixin 实体类、JSON、配方、龙钢刀剑、衣柜资源引用和 37 份翼膜模型的 SHA-256。CI 还会校验下载目录的文件摘要。

尚未覆盖所有材质组合、光影环境和长时间多人存档。移植测试使用独立世界。

## 1.2.7 历史记录

# 1.21.1 验证记录 · 2026-12-28

本次验证的 [dragonmaid-neoforge-1.21.1-1.2.7-neoforge.1.jar](../download-cn/dragonmaid-neoforge-1.21.1-1.2.7-neoforge.1.jar) 为 10,376,542 字节。请使用[校验文件](../download-cn/sha256.txt)区分同版本号的早期本地构建。本地专用服务端和客户端加载的副本与该文件逐字节一致。

## 构建与自动化

使用 JDK 21、Gradle 8.8、NeoForge 21.1.264 和 Ice and Fire CE 2.2。按 [README](../README.md) 配置依赖后，执行 `gradle clean build runGameTestServer`。最终构建结果为 `BUILD SUCCESSFUL`，游戏测试报告 `All 25 required tests passed`。

- [刀剑测试](../src/main/java/com/example/dragonmaid/gametest/BladeGameTests.java)覆盖附魔台适用性、四种附魔各级参数、原版附魔加成、龙血升级和动作起始帧。战斗代码负责结算效果，避免为同一效果再叠加数据包伤害。
- [伙伴测试](../src/main/java/com/example/dragonmaid/gametest/CompanionGameTests.java)和[交付测试](../src/main/java/com/example/dragonmaid/starter/StarterDeliveryGameTests.java)覆盖十二种龙、三圣龙晶重绑和模式保留、双手空槽的四种组合、起始号角的归属和单次释放，以及首次进服赠送手册、重登不再赠送的行为。
- [数据加载测试](../src/main/java/com/example/dragonmaid/gametest/DataLoadGameTests.java)检查服务端是否实际加载配方。[成品检查脚本](../tools/verify_jar.py)检查 69 条配方、93 项 Mixin 声明、Java 21 字节码、物品模型、JSON 与模组元数据。

## 实机验收

| 场景 | 结果 |
| --- | --- |
| [首次发放](screenshots/20261228/guide-login.png)与[手册打开](screenshots/20261228/guide.png) | 最终包用全新测试玩家登录。服务端读取到第一格恰好有一本 `dragonmaid:dragon_maid_guide`，客户端可右键打开中文手册。 |
| [本机联机](screenshots/20261228/multiplayer.png) | 21.1.264 客户端加入 21.1.248 专用服务端。通过命令生成两条人形龙，确认单手持剑与武士刀、和服及霜银龙铠、翼膜、阴影与召回台。读取冰龙装备数据确认头、颈、身、尾四件齐全。 |
| [创造模式物品页](screenshots/20261228/creative.png) | 复查模组分类、图标和中文显示。此截图来自修正起始窗口之前的同轮构建。 |
| [起始伙伴](screenshots/20261228/starter.png)和[饰品选择](screenshots/20261228/accessories.png) | 进入创建世界界面，开启伙伴，切换种类、颜色、属性页及外表页，选择饰品并确认槽位回填。修正二次绘制背景后，标题、字段和模型均可见。 |
| [单人新存档](screenshots/20261228/first-login.png) | 在独立生存世界首次登录，收到伙伴提示，身边生成了设置中的紫晶色人形电龙。保存并正常退出。 |

开局界面、单人初次进入及手持武士刀的联机截图来自补发手册前的同轮构建。最终联机回合的客户端和服务端均无 ERROR 或 FATAL 记录。可选的 AutoConfig 和 Forge Config Screens 未安装，会有缺少可选类的警告。

## 覆盖边界

尚未逐帧验证空战与骑乘相机、所有材质组合、光影兼容和长时间多人负载。CE 的龙蛋和小精灵实现与旧版不同，旧的 `PixieStealMixin` 和 `FireEggModelMixin` 未在 1.21.1 启用。历史迁移记录见 [1.2.7-VERIFICATION.md](1.2.7-VERIFICATION.md)。
