# Dragon Maid Companion · NeoForge 社区移植

原作 **Dragon Maid Companion 1.2.7** 由 **别思丶 / EvenFlowInShipGirl** 创作。这里提供非官方、免费、非商业的 NeoForge 移植版 **1.2.7-neoforge.1**。

## 按游戏版本下载

| Minecraft | 成品 | NeoForge | Java | 冰火传说社区版 | 源码 |
| --- | --- | --- | --- | --- | --- |
| 1.21.1 | [下载 1.21.1 JAR](https://github.com/bierangas26-cyber/dragonmaid-neoforge/raw/refs/heads/main/download-cn/dragonmaid-neoforge-1.21.1-1.2.7-neoforge.1.jar) | 21.1.248 起，推荐 21.1.264 | 21 | 2.2 | [main](https://github.com/bierangas26-cyber/dragonmaid-neoforge/tree/main) |
| 1.20.1 | [下载 1.20.1 JAR](https://github.com/bierangas26-cyber/dragonmaid-neoforge/raw/refs/heads/mc-1.20.1/download-cn/dragonmaid-neoforge-1.20.1-1.2.7-neoforge.1.jar) | 47.1.106 | 17 | 1.3.1-bugfix | [mc-1.20.1](https://github.com/bierangas26-cyber/dragonmaid-neoforge/tree/mc-1.20.1) |

先备份存档。移除同一实例中旧版或原版的 `dragonmaid`，把对应的 JAR 和下表同一行的前置模组放入游戏的 `mods/`。联机时客户端和服务端都要安装。两个 Minecraft 版本请使用独立实例。

| Minecraft | 已验证的前置组合 |
| --- | --- |
| 1.21.1 | Ice and Fire Community Edition 2.2、Uranus 2.4.1、Jupiter 2.3.7、GeckoLib 4.9.2、Patchouli 1.21.1-93、Architectury 13.0.11 |
| 1.20.1 | Ice and Fire Community Edition 1.3.1-bugfix、Uranus 2.2.6-bugfix.2、Jupiter 2.3.7、GeckoLib 4.8.5、Patchouli 1.20.1-85 |

1.20.1 的前置使用 Forge 1.20.1 构建，CE 已内嵌 Architectury。1.21.1 使用 NeoForge 构建，CE 2.2 无需 Citadel。两版的 Jade 和 JEI 均为可选。第三方模组请从各自项目获取。

## 本分支 · 1.20.1

修复了 NeoForge 正式环境下的龙面板交互、顶点字段映射、三圣龙晶绑定以及火龙蛋模型的加热判断。龙蛋倒计时命令会识别冰龙蛋，未冻结的冰龙蛋会给出提示。

[安装和校验](download-cn/README.md) · [实测记录](docs/VERIFICATION.md) · [构建所需文件](libs/README.md)

![1.20.1 联机实测，两套龙铠、刀剑和召回台](docs/screenshots/20261228/multiplayer.png)

### 从源码构建

按 [libs 清单](libs/README.md) 放置第三方依赖，让 Gradle 能找到 JDK 17 和 21。构建使用 Gradle 8.14.7 和 LegacyForge 47.1.3 映射，输出 Java 17 字节码。在仓库根目录执行以下命令，校验脚本需要 Python 3.11 或更高版本。

```powershell
.\gradlew.bat clean build
python tools/verify_jar.py build/libs/dragonmaid-neoforge-1.20.1-1.2.7-neoforge.1.jar
```

冒烟测试使用独立的 `-smoke.jar`，操作步骤见[实测记录](docs/VERIFICATION.md)。给玩家使用的文件名中不含 `-smoke`。

## 署名与使用

请保留原作与作者署名，注明非官方社区移植。原作贴图、模型、动画、音效及手册等资产版权归原作者所有。仅限免费、非商业使用，禁止收费分发或付费解锁。请优先使用作者发布的官方版本。详见[使用条款](LICENSE.md)。

Unofficial, non-commercial NeoForge port of Dragon Maid Companion 1.2.7 by 别思丶 / EvenFlowInShipGirl. All rights to the original assets remain with their creator.
