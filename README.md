# Dragon Maid Companion · 冰火社区版移植

原作者为 **别思丶 / EvenFlowInShipGirl**。这是基于 [原作 1.2.95_hotfix1](https://www.curseforge.com/minecraft/mc-mods/iaf-dragon-maid-companion/files/10572474) 的非官方 NeoForge 社区移植 **1.2.95_hotfix1-neoforge.1**，仅供免费、非商业使用。

## 选择对应的 Minecraft 版本

| Minecraft | 成品 | NeoForge 测试版本 | Java | 冰火社区版 | 源码 |
| --- | --- | --- | --- | --- | --- |
| 26.1.2 | [下载 JAR](https://github.com/bierangas26-cyber/dragonmaid-neoforge/raw/refs/heads/mc-26.1.2/download-cn/dragonmaid-neoforge-26.1.2-1.2.95_hotfix1-neoforge.1.jar) | 26.1.2.130 | 25 | [2.2.4](https://www.curseforge.com/minecraft/mc-mods/iceandfire-ce/files/10680274) | [mc-26.1.2](https://github.com/bierangas26-cyber/dragonmaid-neoforge/tree/mc-26.1.2) |
| 1.21.1 | [下载 JAR](https://github.com/bierangas26-cyber/dragonmaid-neoforge/raw/refs/heads/main/download-cn/dragonmaid-neoforge-1.21.1-1.2.95_hotfix1-neoforge.1.jar) | 21.1.264 | 21 | [2.2.4](https://www.curseforge.com/minecraft/mc-mods/iceandfire-ce/files/10680262) | [main](https://github.com/bierangas26-cyber/dragonmaid-neoforge/tree/main) |
| 1.20.1 | [下载 JAR](https://github.com/bierangas26-cyber/dragonmaid-neoforge/raw/refs/heads/mc-1.20.1/download-cn/dragonmaid-neoforge-1.20.1-1.2.95_hotfix1-neoforge.1.jar) | 47.1.106 | 17 | [1.3.4](https://www.curseforge.com/minecraft/mc-mods/iceandfire-ce/files/10680244) | [mc-1.20.1](https://github.com/bierangas26-cyber/dragonmaid-neoforge/tree/mc-1.20.1) |

请先备份存档，在同一实例中移除已有的 `dragonmaid`，再将对应 JAR 和前置模组放入 `mods`。客户端和服务端应使用相同版本。每个 Minecraft 版本使用独立的游戏目录。

- **26.1.2** 使用 Uranus 3.0、Jupiter 2.4.3、GeckoLib 5.5.3、Patchouli 26.1-94。
- **1.21.1** 使用 Uranus 2.4.1、Jupiter 2.3.7、GeckoLib 4.9.2、Patchouli 1.21.1-93、Architectury 13.0.11。
- **1.20.1** 使用 Uranus 2.2.6-bugfix.2、Jupiter 2.3.7、GeckoLib 4.8.5、Patchouli 1.20.1-85。使用 Forge 1.20.1 版前置，CE 自带 Architectury。

Jade 和 JEI 可选。本版暂未启用依赖 Curios 与 Enigmatic Legacy 的旧世终焉印联动。 第三方模组请从各自项目获取。

## 本次更新

新增龙镜与衣柜、伙伴关系界面、战斗名单、印章、野龙诱饵、龙钢长剑与太刀、速拔附魔。服务龙铠可染色，饰品界面预留五格，实际可用数量随龙的成长和知识等级变化。

首次完成「新的旅程」进度时，默认会获得一本手册。已经完成进度的旧存档可以用一本书和一份冰火传说手稿无序合成。

[安装和文件校验](download-cn/README.md) · [验证记录](docs/VERIFICATION.md) · [使用条款](LICENSE.md)

![冰、火、电三种人形龙](docs/screenshots/20261231/companions.png)

[中文衣柜](docs/screenshots/20261231/wardrobe.png) · [五个饰品槽](docs/screenshots/20261231/equipment.png) · [战斗名单](docs/screenshots/20261231/combat.png)

## 从源码构建 26.1.2

使用 JDK 25、Gradle 9.4.1，按 [libs 清单](libs/README.md) 放好依赖。校验脚本使用 Python 3.11 或更新版本。

```shell
gradle clean build runGameTestServer
python tools/verify_jar.py build/libs/dragonmaid-neoforge-26.1.2-1.2.95_hotfix1-neoforge.1.jar
```

26.1.2 使用 Java 25 和 GeckoLib 5。请勿混用旧版客户端、前置模组或资源包。

请保留作者和原作署名，注明社区移植身份。原作贴图、模型、动画、音效和手册的版权归原作者所有。禁止收费分发或付费解锁。若原作者发布官方适配版，请优先使用官方版本。

Unofficial, non-commercial NeoForge port of Dragon Maid Companion by 别思丶 / EvenFlowInShipGirl. All rights to the original assets remain with their creator.
