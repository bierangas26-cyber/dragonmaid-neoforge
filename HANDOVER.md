# Dragon Maid Companion 社区移植维护说明

更新于 2026-12-28。上游版本为 1.2.7，原作者为别思丶 / EvenFlowInShipGirl。本仓库维护非官方、免费、非商业移植，保留署名和原作版权声明。第三方依赖不随仓库分发。用户安装入口见 [README](README.md)。

## 分支与构建

| 分支 | 环境 | 验证 |
| --- | --- | --- |
| `main` 与 `port/1.2.7` | Minecraft 1.21.1、NeoForge 21.1.264、IAF CE 2.2、JDK 21、Gradle 8.8 | [25 项 GameTest、联机与新世界实测](docs/VERIFICATION.md) |
| [mc-1.20.1](https://github.com/bierangas26-cyber/dragonmaid-neoforge/tree/mc-1.20.1) | Minecraft 1.20.1、NeoForge 47.1.106、IAF CE 1.3.1-bugfix、JDK 17 | [专用服冒烟测试和客户端实测](https://github.com/bierangas26-cyber/dragonmaid-neoforge/blob/mc-1.20.1/docs/VERIFICATION.md) |

两个分支使用不同的映射、资源路径与网络 API，各自维护 `download-cn/`、`libs/README.md` 和 `tools/verify_jar.py`。请按目标分支的 README 构建。1.21.1 的 GameTest 优先从 `libs/` 读取前置，亦可用 `-PgametestModsDir=路径` 指定备用目录。

## 1.21.1 代码入口

- `mixin/DragonMixin.java` 实现 `data/DragonState.java`。实体持久化状态存于顶层 `DragonMaid` 复合标签。双手同步由 `compat/StackCodec.java` 处理，需覆盖左右手分别为空和同时为空的情况。
- `combat/BladeMotion.java` 记录动作开始的游戏刻。刀剑附魔的适用范围、权重和花费见 `data/dragonmaid/enchantment/`，参数读取与战斗结算分别见 `item/BladeEnchantments.java` 和 `combat/`。
- `client/IceFemaleModel.java`、`IceFemaleRenderer.java`、`IceFemaleEquipmentLayer.java` 分别处理动作、渲染和装备。`HumanoidShadowMixin` 按人形比例计算阴影，避免修改 CE 共享渲染器状态。
- `client/StarterCompanionScreen.java` 与 `starter/` 管理开局预览和伙伴交付。1.21.1 的 `Screen.render` 自带背景绘制，预览和文字应在其后画出。
- `recall/` 负责召回账本与恢复流程。三圣龙晶见 `item/TrinityDragonGemItem.java`，改动后应复测重绑与连续模式。
- `gametest/` 和 `starter/StarterDeliveryGameTests.java` 存放回归测试。新的自定义数据包测试若使用模拟玩家，要确认对应通道已协商。

## 交付复查

1. 执行 [README 中的构建命令](README.md)，核对测试数量、游戏日志、最终包内版本和依赖范围。
2. 在独立实例中使用正式包进入专用服。复测人形龙单手武器、四件龙铠、召回台及新建世界时的伙伴选项。使用临时存档测试，避免修改常用存档。
3. 更新本分支的 JAR、SHA-256 和验证记录。从 GitHub 下载后复核散列，旧构建仅按文件名可能无法区分。
4. 后续建议优先覆盖长时间多人骑乘与战斗、不同光影和所有龙铠材质。对照上游时参考 [1.2.7 增量](docs/UPSTREAM-1.2.7-DELTA.md)和 [CE 2.2 兼容说明](docs/IAFCE-2.2-COMPAT.md)。

早期交接稿保存在 Git 历史中。版本、安装和测试结论以当前分支的 README、验收记录和校验值为准。
