# Dragon Maid Companion · 26.1.2 维护说明

上游为 [别思丶 / EvenFlowInShipGirl 的 1.2.95_hotfix1](https://www.curseforge.com/minecraft/mc-mods/iaf-dragon-maid-companion/files/10572474)。分支 `mc-26.1.2` 适配 NeoForge 26.1.2.130，冰火社区版 2.2.4。版本对应、安装和构建见 [README](README.md)，实际测试边界见[验证记录](docs/VERIFICATION.md)。

## 回归重点

- 衣柜目录 `data/dragonmaid/wardrobe` 引用了材质与几何文件。翼膜资源按文件原始字节匹配模型摘要，`.gitattributes` 禁止对几何文件转换换行符。
- 饰品和双手菜单总共 75 个槽位。检查五个饰品槽、主副手和快速转移边界。开局伙伴先设置年龄，再合并对应阶段的翅膀。
- 喂食诱饵时应只成长一次并保持野生。三圣龙晶需覆盖死亡解绑、重新绑定与模式保存。
- 测试时留意服务端是否真正完成所有 GameTest，检查启动及资源重载日志。再用独立客户端检查龙形和人形、联机装备、开局、染色与骑乘。
- 正式构建后运行 `tools/verify_jar.py`，同步 `download-cn` 成品和 SHA-256。只提交项目代码和资产，依赖、缓存、临时调试文件及测试世界均不随仓库分发。
