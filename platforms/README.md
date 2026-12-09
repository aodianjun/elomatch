# 多平台包

同一套 ELO 逻辑的三个平台构建：

| 平台 | 产物 | 运行环境 |
| --- | --- | --- |
| Fabric | `dist/elomatch-fabric-1.0.0.jar` | Minecraft 26.3 + Fabric Loader 0.20.1 + Fabric API 0.169.0+26.3 |
| Bukkit | `dist/elomatch-bukkit-1.0.0.jar` | Spigot/Paper 26.3 |
| Paper | `dist/elomatch-paper-1.0.0.jar` | Paper 26.3 |
| NeoForge | `dist/elomatch-neoforge-1.0.0.jar` | NeoForge 26.3.0.119+ |

## 构建

在 `elomatch/` 根目录：

```bash
./gradlew -p platforms :bukkit:build :paper:build :neoforge:build
```

Bukkit/Paper 从 PaperMC Maven 拉 `paper-api:26.3.build.214-stable`。
NeoForge 使用本地 `platforms/neoforge/libs/` 编译类路径（Minecraft 26.3 official jar + NeoForge universal + FML/bus + 运行库），该目录未提交；需要重建时从 Fabric 的 `compileClasspath` 与 BMCLAPI 的 NeoForge Maven 补齐。

## Bukkit / Paper

- 把对应 jar 丢进 `plugins/`。
- 主命令 `/elomatch`，别名 `/elo`。
- 数据文件：`plugins/ELO-Matchmaking/config.yml`、`data.yml`。
- 命令：`status`、`mode`、`set`、`reset`、`reroll`、`help`。
- 已用 Paper 26.3 build 273 实测：两个 jar 都能加载、命令可执行。
平台差异：
- 没有 Mixin，伤害倍率走 `EntityDamageEvent`（护甲前近似），不如 Fabric 的护甲后秒杀精确。
- 隐藏模式的回血压制、蓄力吞暴击没有实现（Bukkit 没有对应事件）。
- 0 条龙时会移除末地现有龙，但不会像 Fabric 那样锁死 `EnderDragonFight#tick`；返回祭坛不会主动开启，但没有硬封。

## NeoForge

- 把 `elomatch-neoforge-1.0.0.jar` 放进 `mods/`。
- 需要 NeoForge **26.3.0.119** 或更高 26.3 构建；不需要 Fabric API。
- 事件驱动实现：`LivingDamageEvent.Pre/Post`、`LivingDeathEvent`、`LivingHealEvent`、`LivingDropsEvent`、`EntityJoinLevelEvent`、`ServerTickEvent.Post`、`RegisterCommandsEvent`。
- 命令/配置/数据文件与 Fabric 版同名：服务器根目录 `config/elomatch.json`、`config/elomatch-data.json`。
- 没有 Mixin，因此暗改的“护甲后伤害”“蓄力吞暴击”改用事件近似；明改的首领盲盒、0/3 龙、村民交易、掉落、刷怪都保留。
- 已编译通过；已在 NeoForge 26.3.0.119 专用服务端实测加载，`/elomatch help` 正常执行。
