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
- 暗改扩展（事件/属性层）：不可见属性微调、耐久损耗、饥饿、弹射物散布、苦力怕引信/爆炸半径、附魔台附魔池偏置、箱子 `LootGenerateEvent`、方块掉落、钓鱼、村民附魔书价格、暴击伤害近似、盾牌格挡修正、药水时长、铁砧费用、幼崽成长、怪物弹射精度、村民补货、怪物 despawn、隐蔽网络波动、鸡爪流判定（作用分/鸡爪值）。
平台差异：
- 没有 Mixin，伤害倍率走 `EntityDamageEvent`（护甲前近似），不如 Fabric 的护甲后秒杀精确。
- 没有实现：保护/锋利等附魔实际效果缩水；这项需要 NMS/内部 API。
- 0 条龙时会移除末地现有龙，但不会像 Fabric 那样锁死 `EnderDragonFight#tick`；返回祭坛不会主动开启，但没有硬封。

## NeoForge

- 把 `elomatch-neoforge-1.0.0.jar` 放进 `mods/`。
- 需要 NeoForge **26.3.0.119** 或更高 26.3 构建；不需要 Fabric API。
- 现在是事件 + Mixin 混合实现：`neoforge.mods.toml` 声明 `elomatch.mixins.json`，Fabric 那套属性/附魔/暴击/盾牌/耐久/苦力怕/村民/铁砧/成长 Mixin 已同步。
- 事件层保留：玩家登录/登出、维度切换、伤害后 ELO 记账、死亡保护、实体加载、服务端 tick、命令注册、怪物掉落。
- 命令/配置/数据文件与 Fabric 版同名：服务器根目录 `config/elomatch.json`、`config/elomatch-data.json`。
- 已在 NeoForge 26.3.0.119 专用服务端实测加载，Mixin 注入确认（LivingEntity/Player/Creeper/Villager/LootTable），`/elomatch help` 正常。
- 全 LootContext 偏置已通过 `LootTableMixin` 接上：箱子、钓鱼、方块、以物易物都会走玩家 ELO 偏置。
