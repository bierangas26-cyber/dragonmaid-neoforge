# 交接文档（HANDOVER）— Dragon Maid Companion · Minecraft 1.21.1 / NeoForge 社区移植

> 交接日期：2026-12-22
> 当前开发分支：`port/1.2.7`（已推送 `origin/port/1.2.7`，**尚未合并进 `main`**）
> 当前已发布版本：`v1.2.0-beta.4-neoforge.1`（`main`、GitHub Release、download-cn）
> 本文件面向接手维护者：读完应能**构建成功、跑通 15 条 GameTest、知道哪些已验证 / 哪些是坑 / 下一步先做什么**。

---

## 0. 一分钟速览

| 项 | 现状 |
|---|---|
| 项目 | 非官方社区移植：把 1.20.1 Forge 的 *Dragon Maid Companion*（作者 **别思丶**）移植到 **MC 1.21.1 / NeoForge 21.1.248+**（开发编译目标 21.1.264）+ **Ice and Fire Community Edition 2.2**（不再需要 Citadel） |
| 上游版本 | **1.2.7**（2026-11-18 正式版）已移植完成：分支 `port/1.2.7`，提交 `a725337`（升级）+ `171aad3`（issue #1 修复）+ 3 个 docs 提交 `af608ef` |
| 构建 | ✅ `gradle clean build` 通过 → `build/libs/dragonmaid-neoforge-1.21.1-1.2.7-neoforge.1.jar`（10,345,018 B，sha256 `B1CBDC17…BE4809`） |
| 自动化测试 | ✅ `gradle runGameTestServer` **15/15** passed（9 个测试类） |
| 客户端实机 | 🟡 部分通过：新武器 / 召回台 / 人形龙 / 龙铠头饰 / 附魔注册已截图验收；骑乘相机、开局伙伴 UI、龙铠全套、附魔数值、动作帧未验证（见 §7） |
| 发布 | ❌ **1.2.7 尚未发布**：无 GitHub Release / 无 tag / `download-cn/` 仍是 1.2.0 旧 jar / `curseforge/` 文案仍是 1.2.0 |
| CurseForge | 截至 2026-11-08：项目 1778142「Changes made」、文件 Under Review（1.2.0-beta.4 送审中）；交接后请重新登录作者后台复核 |
| 旧工作区 | `D:\BaiduNetdiskDownload\projects\medieval-world\dragonmaid-port` 是 **1.2.0-beta.4 基线**的旧开发目录（已冻结）；1.2.7 的工作直接在公共仓库里做 |

**先读这 4 份**：
1. `docs/1.2.7-VERIFICATION.md`（1.2.7 验证记录 + 未完成项）
2. `docs/UPSTREAM-1.2.7-DELTA.md`（1.2.0→1.2.7 上游增量 + 移植建议）
3. `docs/PORT-BASELINE-1.2.0.md`（构建环境 / 源码结构 / 移植约定 / 测试资产）
4. `README.md` + `docs/ACCEPTANCE-TEST.md`（玩家侧说明 / 验收清单——注意版本滞后，见 §8.2）

---

## 1. 链接、账号与归属

| 项 | 值 |
|---|---|
| 公共仓库 | https://github.com/bierangas26-cyber/dragonmaid-neoforge （owner `bierangas26-cyber`） |
| 默认分支 | `main`（= 已发布 1.2.0-beta.4 状态，`bbeba7c`） |
| 开发分支 | `port/1.2.7`（`af608ef`，已推送；本地另有 tag `v1.2.7-neoforge.1-local` 未推送） |
| 已有 Release | `v1.1.0-beta.2-neoforge.1`、`v1.1.0-beta.2-neoforge.2`、`v1.2.0-beta.4-neoforge.1`（**没有 1.2.7**） |
| 中文镜像 | 仓库 `download-cn/`（目前只有 1.2.0-beta.4 jar + sha256.txt + README） |
| CurseForge 项目 | https://www.curseforge.com/minecraft/mc-mods/dragon-maid-companion-neoforge （项目 id **1778142**；slug `dragon-maid-companion-neoforge`） |
| 原作者 / 原 mod | **别思丶**；CurseForge 原项目 id **1752493**（IAF: Dragon Maid Companion） |
| 原作者许可 | 已获许可公开发布（非盈利）；见 `docs/AUTHOR-NOTE.md`、`LICENSE.md` |
| GitHub issue | #1「前置需求」已处理并关闭（NeoForge 下限放宽到 21.1.248，已在 21.1.248 实测启动） |

**授权红线（不可违反）**：必须署名原作者与原 mod；标注「社区移植（非官方）」；**保持免费**（不得收费 / 赞助解锁 / 付费下载）；原 mod 的贴图/模型/动画/音效/手册版权归原作者；若原作者发布官方 NeoForge 版本则停用本移植；第三方依赖 jar 不随仓库分发（见 `libs/README.md`）。

**账号与凭据**（交接时当面/私密交接，**不要写进仓库**）：
- GitHub 写权限：本机 `git` 凭据管理器已登录 `bierangas26-cyber`（`git push` 直接可用；未装 `gh` CLI）。
- CurseForge 作者后台：本机 Chrome（`C:\Users\LIUHZ\AppData\Local\Google\Chrome\Application\chrome.exe`）默认用户配置已登录；作者账号显示名 `user_pk6di0m6zekt2jhv`。
- DSH 历史会话仍在本机 `C:\Users\LIUHZ\.dsh`（交接不依赖它）。

---

## 2. 目录地图

### 2.1 公共仓库（**主工作区**，1.2.7 在这里）

```
D:\BaiduNetdiskDownload\projects\dragonmaid-neoforge-1.21.1
├─ build.gradle / settings.gradle / gradle.properties   ModDevGradle 2.0.141；runs: server / client / gameTestServer
├─ excluded.txt                                          1.21.1 下不参与编译的源文件清单
├─ libs/                                                 依赖 jar 放置处（*.jar 被 .gitignore 忽略；清单见 libs/README.md）
├─ src/main/java/com/example/dragonmaid/                 424 个 Java 文件
│   ├─ mixin/ + mixin/client/                            93 个 mixin（server 56 / client 37）
│   ├─ compat/ (jade, jei, net)                          Jade / JEI / 网络兼容
│   ├─ gametest/                                         9 个测试类 + GameTestSupport（15 条测试）
│   └─ accessory, advancement, animation, block, brewing, client, combat, command, config,
│      data, egg, entity, inventory, item, learning, menu, movement, network, particle,
│      petrification, recall, recipe, starter
├─ src/main/resources/                                   assets 617 + data 191（1.21 单数化目录）
├─ docs/                                                 见 §2.2
├─ curseforge/                                           CF 用 description / changelog / project-info / images（仍是 1.2.0 文案）
├─ download-cn/                                          中文下载目录（仍是 1.2.0-beta.4）
├─ run/                                                  开发运行目录（gitignore；现有 run/gametest，server/client 首次运行生成）
└─ build/libs/                                           构建产物
```

### 2.2 文档索引（哪份权威、哪份已过期）

| 文档 | 状态 | 说明 |
|---|---|---|
| `docs/1.2.7-VERIFICATION.md` | ✅ **最新权威** | 1.2.7 移植范围、构建/GameTest 证据、未完成/降级/未验证清单、客户端视觉验收（11-19） |
| `docs/UPSTREAM-1.2.7-DELTA.md` | ✅ 最新 | 1.2.0→1.2.7 类/资源/依赖增量、分组改动摘要、三档移植分类与复现方法 |
| `docs/PORT-BASELINE-1.2.0.md` | ✅ 基线权威 | 构建环境、源码结构、移植约定（IAF CE 映射 / 命名 / 网络 / 渲染 / 数据）、测试资产、已知缺口 |
| `docs/1.2-VERIFICATION.md`、`docs/ACCEPTANCE-TEST.md` | ⚠️ 1.2.0-beta.4 时代 | 验收清单 P0/P1 仍可参考，但版本/功能条目需按 1.2.7 更新 |
| `docs/GAMETEST-REPORT.md` | ⚠️ 1.2.0 时代（15 条测试说明仍有效） | 含 GameTest 环境搭建踩坑（模板、mock 玩家、payload 通道） |
| `docs/PORT-STATUS.md`、`PORT-GAP-AUDIT.md`、`IAF-CE-MAPPING.md`、`PORT-CLIENT.md`、`P0-P1-EVIDENCE.md`、`TASK*.md` | 📦 基线资料 | 1.20.1→1.21.1 的 API 映射与踩坑，移植新内容时查得到 |
| `docs/IAFCE-2.2-COMPAT.md` | 📦 参考 | IAF CE 2.2 的 `PartEntity` 改动与适配说明 |
| `docs/AUTHOR-NOTE.md` | ⚠️ 1.1 时代 | 给原作者的说明稿（可复用，但仓库链接/版本/数字要更新） |
| `README.md` | ⚠️ 部分过期 | 顶部 1.2.7 段是最新；「当前状态」表 / 环境要求 / 英文摘要仍是旧版（见 §8.2） |

### 2.3 其他本机目录（开发/验收用，**不在仓库里**）

| 路径 | 用途 |
|---|---|
| `D:\mc-model\work\_probe_dm` | **1.2.7 实机验收专用服务端目录**（NeoForge 21.1.264；`run_probe.bat`；mods 里是完整「中世纪世界」整合包 + 1.2.7 jar；日志 `probe.log`） |
| `D:\mc-model\work\_probe_dm_client` | **配套客户端目录**（`launch_low.py` 只读 `D:\pcl\.minecraft` 的库/资源启动；`acc_*.py` 是 RCON+截图验收脚本；`rcon_cmd.py`；截图 `shots/`） |
| `D:\mc-model\work\_port_src` | 移植期参考资料：反编译的上游 mod、IAF CE、Minecraft 1.21.1（`mc1211_src`）、NeoForge（`neoforge_src`）、`iaf22/` 等——做 javap 对照 / 查 API 用 |
| `D:\mc-model\work\_tools` | 通用自动化脚本：`rcon_exec.py` / `rc.py`（RCON）、`mcauto.ps1`（窗口定位/点击/按键/截图）、`mchover.ps1`、`mcshot_pid.ps1`、`mctype.ps1`、`cdp_lib.py` + `cf_*.py`（CurseForge 后台 CDP 自动化）等 |
| `D:\BaiduNetdiskDownload\projects\medieval-world\dragonmaid-port` | **1.2.0-beta.4 旧工作区**（旧 run/ 测试世界、旧工具脚本）；除对照外不再用于新版本 |
| `D:\mc-model\work\_hud_review` | 1.2.0 时代历史截图/证据 |
| `D:\BaiduNetdiskDownload\projects\dragonmaid-neoforge-1.21.1-source.zip` | 旧源码快照（1.1 时代，忽略） |

---

## 3. 构建与运行

### 3.1 环境（本机已装）

- **JDK 21**：`D:\pcl\voxy1.7\jdk\jdk21`（`JAVA_HOME` 指这里）
- **Gradle 8.8**（**没有 wrapper**）：`C:\Users\LIUHZ\.gradle\wrapper\dists\gradle-8.8-bin\dl7vupf4psengwqhwktix4v1\gradle-8.8\bin\gradle.bat`
- `gradle.properties` 写死了本机代理（`127.0.0.1:7897`，Clash）与 JDK 路径——**换机器要改/删**。
- 运行时依赖（放 `libs/`，被 gitignore；清单见 `libs/README.md`）：`iceandfire-2.2.jar`、`uranus-2.4.1-1.21.1-neoforge.jar`、`jupiter-2.3.7-1.21.1-neoforge.jar`、`geckolib-neoforge-1.21.1-4.9.2.jar`、`Patchouli-1.21.1-93-NEOFORGE.jar`、`architectury-13.0.11-neoforge.jar`；可选 `jei-1.21.1-neoforge-19.70.0.458.jar`、`Jade-1.21.1-NeoForge-15.10.6.jar`。

### 3.2 命令

```powershell
$env:JAVA_HOME = "D:\pcl\voxy1.7\jdk\jdk21"
$gradle = "C:\Users\LIUHZ\.gradle\wrapper\dists\gradle-8.8-bin\dl7vupf4psengwqhwktix4v1\gradle-8.8\bin\gradle.bat"
Set-Location D:\BaiduNetdiskDownload\projects\dragonmaid-neoforge-1.21.1

& $gradle clean build              # 产物 build/libs/dragonmaid-neoforge-1.21.1-<mod_version>.jar
& $gradle runGameTestServer        # headless GameTest，退出码 = 失败数（必须 15/15）
& $gradle runServer                # 开发服务端（run/server，--nogui，-Xmx2G）
& $gradle runClient                # 开发客户端（run/client，自动 quickPlay localhost:25615，-Xmx2G）
```

- `mod_version` 在 `gradle.properties`（当前 `1.2.7-neoforge.1`）；`neoforge_version=21.1.264`；`mods.toml` 声明 NeoForge 范围 `[21.1.248,)`（已在 21.1.248 实测启动）。
- 开发服务端默认端口 25615；RCON 端口/密码在 `run/server/server.properties` 里自行配置（旧 1.2.0 工作区用的是 25616 / `probepw`）。
- 1.2.7 构建产物：`build/libs/dragonmaid-neoforge-1.21.1-1.2.7-neoforge.1.jar`，10,345,018 B，sha256 `B1CBDC174F14C79868CD4EB64F2EACC68711E4DE660CF027F1918BB007BE4809`。
- `org.gradle.daemon=false`（每次冷启动约 20–30s）。

### 3.3 双客户端测试（可选）

`build.gradle` 的 runs 目前只有 server / client / gameTestServer。要复测「双客户端同步 / 重连」（1.2.0 时代做过），临时加一个 run 配置即可（**不必提交**）：

```groovy
client2 {
    client()
    gameDirectory = file('run/client2')
    programArguments.addAll '--quickPlayMultiplayer', 'localhost:25615', '--username', 'Dev2'
    jvmArguments.addAll '-Xms1G', '-Xmx2G', '-Dfile.encoding=UTF-8'
}
```

然后 `gradle runClient2`；`run/client2` 需从 `run/client` 拷 `mods/`（运行依赖 jar）、`options.txt`、`servers.dat`。玩家名不同才能同时在线（服务端 `online-mode=false`）。

---

## 4. 代码结构导览（读代码的入口）

### 4.1 核心结构

- **`mixin/DragonMixin.java`** 是移植中枢：让 `DragonBaseEntity` 实现 `DragonState` / `MiniatureForm.Holder` / `DragonBagPickupGoal.Holder`；负责状态持久化、形态切换、乘骑/停肩、人形导航/移动/水体、战斗、菜单打开等。改龙行为先看它。
- **`data/DragonForms.java`**：`state(dragon)` 取状态；`isHumanoid / modelScale / refresh…` 等常用入口。
- **`accessory/`**：饰品系统（5 槽 + 双手 + 龙背包 `DragonStorage` / `DragonStorageInventory`、`DragonAccessories`、`MiniatureForm`、`DragonHands`）。
- **`combat/`**：普通/人形/迷你形态战斗、刀剑/太刀/长枪、格挡/弹反、尾扫、龙息（`MovingBreaths` / `BreathProfile`）、护卫（`GuardEscort` / `HumanoidCombat`）等。
- **`recall/`**：召回号角 + 召回账本（`RecallLedger` / `RecallService` / `RecallPersistence` / `RecallCommandArchive` / 石化）。
- **`starter/`**：1.2.7 新增开局伙伴选择。
- **`network/`**：自定义 payload（协议 VERSION 21→23；含 `dragonmaid:compat`、HumanoidFlightInput / PlayerKatanaDraw / PlayerRiposte 等）。
- **`client/`**：屏幕（`AccessoryScreen` / `KnowledgeScreen` / `StarterCompanionScreen`、`DragonPanel`、各 renderer/model）。
- **`config/`**：`GlobalBalanceConfig` / `CompanionBalanceConfig` / `DragonMaidConfig`（1.2.7 双层配置）。
- **`data/DragonEvents.java`**：服务端 tick 钩子（自动进食、形态、恢复等）。
- **`mixin/` 分类**：龙本体（DragonMixin / Logic / Hands / MenuAccessor / Injury / PartInjury / Recall / Variant）、蛋性别（Fire / Ice / LightningDragonEggMixin）、迷你/停肩（Miniature* / Perch* / DragonShoulderMixin）、人形（Humanoid*）、水域（IceDragonWaterMixin）、武器/骑乘（PlayerHumanoidFlightMixin / Longsword* / Katana* / DragonMountRelogMixin 等）、兼容（ForgeConfig* @Pseudo、Jade / Statue 等）。
- **数据**：`src/main/resources/assets|data`；1.21 目录单数化（`recipe/`、`advancement/`、`loot_table/`、`tags/block|item/`、`enchantment/` 4 个数据驱动附魔）；构建期在 `build.gradle` 做 1.21 别名与 `item→id` 改写。

### 4.2 1.21.1 移植约定（踩过的坑，改代码必看）

- mixin 一律 `@Mixin(remap=false)` + **官方 slash 描述符**（`net/minecraft/…`）；目标类/方法/字段用 `javap` 对真实字节码确认。1.21.1 名称/签名与 1.20.1 不同：`isAddedToWorld→isAddedToLevel`、`hurtAndBreak` 需 `ServerLevel`、`AttributeModifier` 用 `ResourceLocation`、`ItemAbilities` 取代 `ToolActions`、附魔走数据组件等。
- 实体自定义状态保存在 **`addAdditionalSaveData` 顶层 `DragonMaid` 复合标签**（不是 `NeoForgeData`）；可用 `/summon … {DragonMaid:{Knowledge:300,…}}` 注入；键名见 `DragonMixin.dragonmaid$save`（`Knowledge / KnowledgeLevel / Miniature / MiniWorn / Humanoid / PickupMode / Accessories / Storage` 等）。
- 自定义 payload 发送前需客户端通道协商；**GameTest 里 mock 玩家连接没协商通道** → 用 `GameTestSupport.allowClientPayload(player, id)` 预置（如 `neoforge:sync_attachments`、`dragonmaid:compat`），否则 tick 会抛 `Payload … may not be sent to the client!`。
- 1.21 `ItemStack` 组件化（`DataComponents`、`STORED_ENCHANTMENTS`）；龙铠等非 `ArmorItem` 不能走原版装备槽逻辑（`/item replace … armor.*` 会被拒）。
- 上游 Forge 专用物品模型加载器（如 `forge:composite`）NeoForge 没有：1.2.7 的召回台物品模型已改成静态模型（见 `1.2.7-VERIFICATION §6.1`）。
- 7 个 `ForgeConfig*` 客户端 mixin 目标模组在 1.21.1 不存在 → `@Pseudo` 静默跳过（日志里 `AutoConfig` ClassNotFound 属预期）。
- 依赖基线 IAF CE **2.2**：`MultipartPartEntity → NeoForge PartEntity`；`eatFoodBonus` 已删（上游 1.20.1 本身就是空实现，无行为损失）；`DragonBaseEntity#refreshDirtyAttributes()` 取代旧属性刷新。
- 数据包 JSON 解析错误会在 `runGameTestServer` 启动阶段报出；新增 JSON 后务必跑一次。

---

## 5. 测试体系

### 5.1 GameTest（headless，15/15）

位置：`src/main/java/com/example/dragonmaid/gametest/`；模板：`data/dragonmaid/structure/gametest_empty.nbt`（5×5×5 空结构）。

```
gradle runGameTestServer
# 期望：========= 15 GAME TESTS COMPLETE … All 15 required tests passed :) / BUILD SUCCESSFUL
```

| 测试类 | 覆盖 |
|---|---|
| `DataLoadGameTests` | 配方 / 进度 / 标签等数据包加载 |
| `RecallHornGameTests` | 召回号角收放龙（UUID 不变） |
| `AccessoryGameTests` | 饰品槽 / 护甲加成 |
| `KnowledgeUpgradeGameTests` | 附魔书知识经验（1.21 STORED_ENCHANTMENTS 回归） |
| `AltarInteractionGameTests` | 召回祭坛开界面 |
| `PetrificationGameTests` | 石化→复原 round-trip（含 persistent-data 名称回归） |
| `MiniatureGameTests` | 仙灵之愿：缩小 / 停肩资格 / 移除恢复 |
| `BackpackGameTests` ×3 | 自动进食 / 拾取模式循环与过滤 / 知识解锁槽位 |
| `HumanoidWaterGameTests` ×2 | 人形水中 active / submerged / canDive / breathOrigin / travel + 干燥回退 |

要点（细节见 `GAMETEST-REPORT.md`）：`GameTestSupport.mockPlayer` 用 `makeMockServerPlayerInLevel()` 并传送到模板中心；测试 `finally` 里 `discard` 龙 + `releasePlayer`；payload 用 `allowClientPayload`；`helper.runAfterDelay(2, …)` 可等实体 tick 后再断言 `isInWater()` 这类 per-tick 标志；测试数变化时记得同步文档数字。

### 5.2 客户端实机验收（RCON + 截图自动化）

1. **服务端**：`D:\mc-model\work\_probe_dm\run_probe.bat`（NeoForge 21.1.264，整合包环境，含 1.2.7 jar；先把新 jar 拷进 `mods/`）。内存：服务端 `-Xmx2G~3G`、客户端 `-Xmx3G`；与 DSH 同机会吃内存，曾因内存崩溃，降内存 + 关 Voxy 后稳定。
2. **客户端**：`python D:\mc-model\work\_probe_dm_client\launch_low.py --quickPlayMultiplayer 127.0.0.1:<port>`（只读 `D:\pcl\.minecraft` 的库/资源，游戏目录 `_probe_dm_client`）。
3. **命令**：`_probe_dm_client\rcon_cmd.py`（或通用 `_tools\rcon_exec.py`）。常用：
   - `/dragonmaid get all|name|state|accessories|inventory|hunger|health [species] [name] [count]`
   - `/dragonmaid age|hunger set/add/remove <n> …`、`/dragonmaid teleport on|off|status`、`/dragonmaid egg remaining <seconds>`
   - summon 注入示例：`summon iceandfire:ice_dragon 0.5 -60 -2.0 {CustomName:'"Test"',NoAI:1b,TamedDragon:1b,AgeTicks:2400000,Variant:"sapphire",Owner:[I;…],DragonMaid:{Version:6,Knowledge:300,KnowledgeLevel:1,Miniature:1b,MiniWorn:1b,PickupMode:"OFF",Accessories:[…],Storage:[…]}}`（Owner 用玩家 UUID 的 int 数组：`/data get entity @p UUID`）
   - 注意：`/data merge entity` 改龙容器 `Items` 会触发实体重载；`/ride`、`/item replace … armor.*` 对人形龙/龙铠不成立（见 §7.1）。
4. **截图**：`_tools\mcshot_pid.ps1 -ProcId <pid> -Out <png>`（按 PID 抓窗口）；或者 `_probe_dm_client\acc_evening3.py` 这类脚本（EnumWindows 找窗口 + RCON + 截图）。
5. **证据**：1.2.7 截图在 `docs/screenshots/20261119-1.2.7/`；新证据按同样格式放 `docs/screenshots/<日期>-<版本>/` 并在验证文档里引用。

### 5.3 已知自动化限制（别硬刚）

- 模拟鼠标对 GUI 物品槽的拖拽/点击不稳定（1.2.0 时代验证过：背包自动进食/拾取走 RCON + NBT 注入，不依赖 GUI 拖拽）。
- 骑乘、开局伙伴页签等需真实输入/游戏内状态，RCON 强拉不成立；截图只能用窗口级截屏。
- 实时视觉类工具（如 see_now）可辅助盯屏，但精确点 GUI 用窗口截图 + 坐标更稳。

---

## 6. 版本历史与当前发布状态

| 版本 | 状态 | 备注 |
|---|---|---|
| `v1.1.0-beta.2-neoforge.1`（2026-11-01） | ✅ 已发布 | 首次移植（IAF CE 2.0） |
| `v1.1.0-beta.2-neoforge.2`（2026-11-07） | ✅ 已发布 | 适配 IAF CE 2.2（去 Citadel） |
| `v1.2.0-beta.4-neoforge.1`（2026-11-08） | ✅ 已发布（当前 public 版本） | 追平原版 1.2.0-beta.4；GitHub Release + download-cn + CF 送审；P0/P1 实机验证（15/15 GameTest、迷你化/停肩/自动进食/拾取/双端/重连等） |
| `1.2.7-neoforge.1`（2026-11-19 构建） | 🟡 **已移植，未发布** | 分支 `port/1.2.7`；本地 tag `v1.2.7-neoforge.1-local`；待办见 §7 / §8 |

**1.2.7 上游增量五大块**（详见 `UPSTREAM-1.2.7-DELTA.md`）：
1. 武器：刀 / 太刀 / 长剑 / 三叉戟四类 **32 件可合成** + 4 附魔（windstep / second_chance / steady_guard / deflection，数据驱动）；
2. 人形龙**自主飞行 + 载人骑乘**（`HumanoidFlight` 1179 行）；
3. **开局伙伴选择**（Starter 三件套 + `StarterCompanionScreen`）；
4. 四套龙铠（kimono / xia / viking / frostsilver）；
5. 召回台**方块实体** + 号角跨维度事务恢复。

移植落地：Java 342→**424**；mixin 69→**93**（server 56 / client 37）；资源 617 assets + 191 data；新增 47 物品、1 实体、1 粒子、4 附魔、若干 payload（协议 21→23）；`mods.toml` 下限放宽 `[21.1.248,)`（issue #1，21.1.248 实测启动 OK）。

---

## 7. 1.2.7 当前验证结论 & 未完成项

### 7.1 已验证（证据在 `docs/1.2.7-VERIFICATION.md` / `docs/screenshots/20261119-1.2.7/`）

- 构建通过；`runGameTestServer` **15/15**；服务端 56 个 mixin 全部应用、无 apply 失败；数据包 69 recipe / 99 advancement / 4 enchantment 全部加载；`javac --release 21` 0 error；43 个新/改 mixin 目标经 javap 静态校验全命中；47 个新物品 ↔ 模型/贴图/lang 0 缺失。
- 实机（隔离 probe 环境）：银太刀 / 龙血太刀第一、第三人称渲染正常；新物品图标、召回台方块与（修复后）物品模型正常；人形冰龙（含 kimono 龙铠头饰、翼膜/尾巴/发丝/龙角）渲染正常；附魔 `windstep` 可施加到银太刀、`deflection` 仅限长剑；创造栏/成就 toast 正常；NeoForge 21.1.248 服务端可启动。

### 7.2 未完成 / 降级 / 未验证（**交接后的主要工作**）

来自 `1.2.7-VERIFICATION §4 / §6.3`（按优先级）：

1. **客户端实机缺口**：开局伙伴页签/UI、骑乘相机（`HumanoidRidingCameraMixin` 等重写后未实机）、龙铠全套（neck/body/tail 未能通过 RCON 写入验证——`/item replace` 被拒、`data merge` 会重置实体）、连续翼膜/龙铠装饰网格外观、人形龙近景动作（已有一轮近景截图但动作幅度未确认）、背包 GUI 截图未成功。
2. **视觉降级**：连续翼膜 `RenderType` 未接实际渲染器；龙铠装饰网格未解析；人形龙武器姿态（`IceFemaleModel` 分支）与龙手武器渲染未搬；Iris/Oculus 兼容分支静默降级。
3. **附魔效果**：4 个附魔数据包可注册（`effects: {}`），数值/查询/tooltip 在代码里，但 1.21.1 `EnchantmentEffectComponents` 级效果未逐项重建 → 需游戏内实测数值是否与上游一致。
4. **`DragonState#dragonmaid$setBladeMotion(int,int)` 未进接口**：`DragonMixin` 已有同名方法但战斗代码用反射兜底；动作起始帧可能丢失 → 给接口加 1 行声明 + `@Override` 即可（minor）。
5. 有意的跳过（有字节码实证）：`PixieStealMixin`、`FireEggModelMixin`。
6. **发布未做**：见 §8。

### 7.3 建议下一步（按顺序）

1. 按 §8 发布 1.2.7（先确认客户端缺口是否阻塞发布；当前判断：核心渲染 OK，可先发 beta 再修细节，但需在 release notes 标明已知限制）。
2. 修 `setBladeMotion` 接口（1 行）。
3. 补附魔 effect 组件/数值验证、骑乘相机与开局伙伴 UI 实机。
4. 把 §7.2 降级项排期；更新所有过期文档（§8.2）。

---

## 8. 发布流程（1.2.7 待办 step-by-step）

### 8.1 发布清单

1. **最终构建**：干净构建 `gradle clean build`；记录 jar 大小 + sha256；确认 GameTest 15/15。
2. **合并分支**：`port/1.2.7` → `main`（或直接在 `port/1.2.7` 上发布；推荐合并，让 main 与最新源码一致）。注意两个分支的 `README.md` 不同（1.2.7 顶部已写「分支状态」），合并时保留 1.2.7 内容并改为「已发布」。
3. **更新仓库文档 / 下载物**：
   - `README.md`：1.2.7 段改成「已发布」+ Release 链接；修正过期段落（§8.2）。
   - `download-cn/`：放入 `dragonmaid-neoforge-1.21.1-1.2.7-neoforge.1.jar`、更新 `sha256.txt`、README 的版本/大小/哈希/新增内容；旧 jar 可留作历史或移除。
   - `curseforge/`：按 1.2.7 更新 `description.md` / `changelog.md` / `project-info.md`（英文在前，见 §9）；新截图放 `curseforge/images/`。
4. **GitHub Release**：新建 tag `v1.2.7-neoforge.1` + Release（正文置顶下载链接、Requirements、Verification 15/15、Known gaps、jar sha256），上传 jar 资产；确认 `https://github.com/bierangas26-cyber/dragonmaid-neoforge/releases/download/v1.2.7-neoforge.1/dragonmaid-neoforge-1.21.1-1.2.7-neoforge.1.jar` 可下载（HTTP 200 + 字节数一致）。
5. **CurseForge**：先复核 1.2.0 审核状态与项目当前状态；在项目 1778142 上传 1.2.7 文件（环境 Server+Client、NeoForge、Java 21、MC 1.21.1、Beta/Release 自定、显示名 `1.2.7-neoforge.1 (IAF CE 2.2)`、changelog 用 Markdown 模式）；上传后核对 CDN 文件 hash 与本地一致；等人工审核。
6. **收尾**：更新 README 渠道表（CurseForge 状态）、验证文档、推送 git tag；在 issue/公告同步。

### 8.2 README / 文档里已知的过期点（发布时顺手修）

- `README.md`「当前状态」表还是 1.1 时代的 10 项（R1–R7）；「安装」写 "IAF CE 2.0"（应为 2.2）；英文摘要写 1.1.0-beta.2 与 21.1.264；1.2.7 段「GitHub 推送待恢复」字样已过时（分支已推送）。
- `docs/ACCEPTANCE-TEST.md` 是 1.2.0-beta.4 的 P0/P1 清单，需按 1.2.7 新内容（武器/飞行/开局伙伴/龙铠/召回台/附魔）扩充。
- `docs/AUTHOR-NOTE.md` 是 1.1 时代（仓库地址还带旧后缀 `-1.21.1`）；如需再联系作者要更新。
- `curseforge/` 全部文案是 1.2.0 时代。

### 8.3 发布 / 自动化工具经验（本机）

- **GitHub**：`git` 凭据管理器已保存 token（`git push` 可用）；无 `gh` CLI。更新 Release 正文可用 GitHub API（token 从 `git credential fill` 取，**不要写进脚本/仓库**）——11-08 曾用类似方式更新过 1.2.0 正文。
- **CurseForge 作者后台**：Cloudflare 有 Turnstile 人机验证，自动化会被拦；用**本机默认 Chrome（作者已登录）**以 `--remote-debugging-port=9333` 启动，通过 CDP（`_tools\cdp_lib.py` + `cf_*.py`）读页面文本/点击；遇验证码页面需人工点一下复选框（或等）。`cf_stat_20261108.py` / `cf_read_status.py` 可参考读取 dashboard/files 状态；上传旧脚本按当时页面结构写的，**1.2.7 上传前先手动走一遍确认 UI**。
- **CF 文件替换**：不能直接改已上传文件的附件；流程是 archive 旧文件行 → 重新上传新文件（曾多次踩坑）；上传表单有时要两遍（第一遍保存、第二遍补下拉项）。
- **CF 描述语言顺序**：曾被退回「英文版本必须放在其它语言之前」→ 描述/更新日志必须 **English first**；同时遵守作者署名/非商用。
- CF 公共页在过审前是 404（正常）；审核状态看作者后台 Dashboard（`Changes made` / `Under Review` / `Approved`）。

---

## 9. 已知坑与经验（精简版，详细见各 docs）

**构建 / 环境**
- 没有 wrapper：用上面固定 Gradle 路径；`JAVA_HOME` 必须 JDK 21；`gradle.properties` 的代理 `127.0.0.1:7897` 换机器要改。
- `run/`、`build/`、`libs/*.jar` 都被 gitignore；clean checkout 后先补 `libs/`。
- 游戏进程开着时 `gradle clean` 会删不掉 jar（Windows 文件锁）→ 先关游戏进程。
- 内存：probe 服务端 + 客户端 + DSH 同机运行时给服务端 2G、客户端 3G；否则会崩。

**1.21.1 移植**
- 见 §4.2；重点：mixin 描述符/重映射、顶层 `DragonMaid` NBT、payload 协商（GameTest `allowClientPayload`）、数据组件/附魔、物品模型 loader、tags 单数化。
- IAF CE 2.2 的 `PartEntity` 变化（`DragonPartInjuryMixin`）与 `refreshDirtyAttributes`；蛋性别 mixin 依赖 IAF 内部字段（Fire/Ice/LightningDragonEggMixin）。
- 冰蛋 = 下方蓝冰（BLUE_ICE）→ 雌；火蛋 = 灵魂火 + 维度判定；雷电 = 红石信号 1–7 雄 / 8–15 雌 / 0 随机（详见 `1.2-VERIFICATION.md`）。

**测试 / 自动化**
- GameTest 专用服务器没有客户端连接协商 → payload 需 `allowClientPayload`；测试实体要 `discard` 且 `releasePlayer`；`isInWater()` 等 per-tick 状态要等 tick（`runAfterDelay`）。
- RCON：`/data merge entity` 改容器会重置实体；`/ride`、`/item replace … armor.*` 对龙/龙铠不成立；`/dragonmaid get …` 的 `count` 是 1/2/3/all，`species` 是 fire/ice/lightning/all。
- 世界必须有人在线 / forceload 才会 tick（1.2.0 验证蛋孵化时踩过）；创造模式下部分交互不同。
- 窗口截图/点击：`mcauto.ps1` 用窗口矩形坐标（含标题栏 29px）；模拟点击对物品栏槽位不稳，按钮/命令更稳。
- 实时视觉插件（see_now 等）只是辅助；常驻唤醒会持续消耗，记得关闭。

**文档**
- 大量旧文档是 1.2.0/1.1 时代的——以 `1.2.7-VERIFICATION.md`、`UPSTREAM-1.2.7-DELTA.md`、`PORT-BASELINE-1.2.0.md` 为准；README 只认顶部 1.2.7 段。

---

## 10. 待办清单（交接后）

### P0（发布阻塞 / 优先）
- [ ] 1.2.7 发布：合并 / 构建 / 记录 sha、GitHub Release `v1.2.7-neoforge.1`、`download-cn` 更新、README 状态改「已发布」、`curseforge/` 文案更新、CF 上传并跟进审核。
- [ ] 复核 CurseForge 当前状态（1.2.0 审核结果）；已过审则直接上 1.2.7，被退则按审核意见改。
- [ ] `DragonState` 补 `dragonmaid$setBladeMotion` 接口声明 + `DragonMixin` `@Override`（1 行修复）。

### P1（1.2.7 深度验收）
- [ ] 客户端实机补齐：开局伙伴 UI、骑乘相机、龙铠全套外观（需真实装备流程）、连续翼膜/装饰网格、人形武器姿态/龙手武器渲染、动作帧连拍。
- [ ] 4 个数据驱动附魔的实际数值/效果验证（`EnchantmentEffectComponents` 对齐）。
- [ ] 视觉降级项排期（连续翼膜 RenderType、龙铠装饰网格、Iris 兼容）。
- [ ] 长跑 / 多人压力 / 整合包兼容抽测。

### P2（文档与维护）
- [ ] 更新 `docs/ACCEPTANCE-TEST.md` 到 1.2.7（加武器/飞行/开局伙伴/龙铠/召回台/附魔）。
- [ ] 清理 README 过期段落（当前状态表、环境要求、英文摘要、安装依赖 2.0→2.2）。
- [ ] 更新 `docs/AUTHOR-NOTE.md`（仓库链接、版本、验证数字）。
- [ ] 同步 `GAMETEST-REPORT.md`、`1.2-VERIFICATION.md` 旧措辞到 1.2.7。
- [ ] 跟进新 issue（#1 已关）；观察上游是否 1.2.8+（上游 1.2.7 为 2026-11-18 发布）。

---

## 11. 交接检查清单（接手第一小时）

1. 读本文档 + `docs/1.2.7-VERIFICATION.md` + `docs/PORT-BASELINE-1.2.0.md`。
2. `git status` / `git log --oneline -8`：确认在 `port/1.2.7`、工作区干净。
3. 确认 `libs/` 齐全 → `gradle clean build` → 核对 jar 大小/sha256 → `gradle runGameTestServer` 看到 15/15。
4. 打开 https://github.com/bierangas26-cyber/dragonmaid-neoforge 确认 main / port/1.2.7 与 Releases 状态。
5. 登录 CurseForge 作者后台确认项目 1778142 状态（Chrome 默认配置已登录；Cloudflare 验证需人工点）。
6. 与交接人确认账号/凭据交接（GitHub token、CF 登录、原作者联系渠道）；确认非商用/署名红线。
7. 按 §8 开始 1.2.7 发布；遇到与文档不符的现状，**以仓库/实测为准并回写文档**。

---

## 12. 关键数字速查

| 项 | 值 |
|---|---|
| MC / NeoForge | 1.21.1 / 21.1.264 开发（运行下限 21.1.248） |
| Java | 21 |
| 依赖 | IAF CE 2.2（+ uranus 2.4.1 / jupiter 2.3.7）、GeckoLib 4.9.2、Patchouli 1.21.1-93；可选 Jade 15.10.6 / JEI |
| 1.2.7 源码 | 424 Java；93 mixin（server 56 / client 37）；assets 617 + data 191 |
| 1.2.7 jar（本地构建） | `dragonmaid-neoforge-1.21.1-1.2.7-neoforge.1.jar`，10,345,018 B，sha256 `B1CBDC174F14C79868CD4EB64F2EACC68711E4DE660CF027F1918BB007BE4809` |
| 1.2.0 已发布 jar | `dragonmaid-neoforge-1.21.1-1.2.0-beta.4-neoforge.1.jar`，7,267,457 B，sha256 `048FE70382DF6E7BF0E10978CAF7AEB9EF9DE06E484C8E67C9FB58D3F1EBCD00` |
| GameTest | 15/15，9 个测试类 |
| 上游 1.2.7 jar | `dragonmaid-1.2.7.jar`（CF file id 9682023），10,309,731 B，sha256 `1D315508B7845AB02723B18A1554145B4DB0ECF9EDE1A075E029576246D57D80` |
