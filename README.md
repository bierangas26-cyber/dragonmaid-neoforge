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

## 本分支 · 1.21.1

本版补齐了人形龙手持武器、动作、翼膜和龙铠装饰。修复了空手同步导致的联机异常、人形阴影过大、起始伙伴预览被背景遮挡等问题。刀剑附魔、龙血升级、三圣龙晶和开局伙伴和手册发放均有回归测试。

[安装和校验](download-cn/README.md) · [实测记录](docs/VERIFICATION.md) · [维护说明](HANDOVER.md) · [1.2.0 旧版](https://github.com/bierangas26-cyber/dragonmaid-neoforge/releases/tag/v1.2.0-beta.4-neoforge.1)

首次完成「新的旅程」进度默认会获得一本手册。已完成进度的旧存档不会重复发放，可用一本书和一份冰火传说手稿无序合成手册。

![1.21.1 联机实测，两套龙铠、刀剑和召回台](docs/screenshots/20261228/multiplayer.png)

### 从源码构建

准备 JDK 21 和 Gradle 8.8，按 [libs 清单](libs/README.md) 放置编译依赖。在仓库根目录执行以下命令，校验脚本需要 Python 3.11 或更高版本。

```shell
gradle clean build runGameTestServer
python tools/verify_jar.py build/libs/dragonmaid-neoforge-1.21.1-1.2.7-neoforge.1.jar
```

## 署名与使用

请保留原作与作者署名，注明非官方社区移植。原作贴图、模型、动画、音效及手册等资产版权归原作者所有。仅限免费、非商业使用，禁止收费分发或付费解锁。请优先使用作者发布的官方版本。详见[使用条款](LICENSE.md)。

Unofficial, non-commercial NeoForge port of Dragon Maid Companion 1.2.7 by 别思丶 / EvenFlowInShipGirl. All rights to the original assets remain with their creator.
