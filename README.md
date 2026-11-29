<p align="center">
  <a href="https://github.com/maple-days"><img src="https://github.com/maple-days.png?size=96" width="56" alt="Maple Days"></a>
</p>

<p align="center">
  <sub><b>Maple Days</b> · 《打脸日常》整合包 mod · Minecraft 1.12.2</sub>
</p>

# BladeIcons

把每一把拔刀剑**预先烘成一张 128×128 的图标**，在需要看列表的地方直接贴图——翻拔刀剑物品栏 / HEI 不再卡顿。

支援 Minecraft **1.12.2** ｜ **仅客户端** ｜ 需要 **SlashBlade**

---

## 为什么需要它

拔刀剑的刀不走普通物品图标，而是走 `TileEntityItemStackRenderer` **每把都渲染完整 3D 模型**（3k–7k 顶点），每种刀还有独立贴图。

装十几个附属之后，一屏 40 个栏位 = 40 次模型绑定 + 40 次贴图切换，翻到那一页必然卡一下。

本 mod 把这件事拆成两半：

1. **烘一次**：把每把刀渲染进离屏缓冲，存成 PNG
2. **需要时只贴图**：直接画那张 PNG，不再碰 3D 模型

## 三种替换策略（重点）

**只替换"看列表"的场合**，其它地方一律保留 3D 模型。这样既能解决卡顿，又不会丢掉拔刀剑在模型里表达的信息（耐久菱形、断刀换材质）。

| 策略 | 创造模式物品栏 | JEI / HEI 面板 | 生存物品栏 / 容器 | 世界 / 手持 / 人物模型 |
|---|---|---|---|---|
| `CREATIVE_AND_JEI`（默认） | 图标 | 图标 | **模型** | 模型 |
| `CREATIVE_ONLY` | 图标 | 模型 | 模型 | 模型 |
| `ALL_GUI`（旧行为） | 图标 | 图标 | 图标 | 模型 |

默认策略下：

> **JEI 配方页里的物品用 3D 模型**，只有「物品列表」用图标。
> 这两条在 JEI 里是两套代码（`gui.overlay` vs `gui.recipes`），下面「实现说明」会讲怎么区分。



- 创造模式那一栏不卡了
- JEI 里翻拔刀剑列表不卡了（这是最卡的地方）
- 生存物品栏、工作台、箱子照常显示模型，能看耐久与断刀状态
- 打开物品栏时，背景里的人物模型和手持物也是模型，不会出现"贴图贴在手上"

## 特性

- **按需烘焙**：启动后对比缓存，缺哪张补哪张，每帧只烘 1 张，不卡启动
- **等加载完再烘**：入队后延迟 8 秒 + 先渲染一次预热，避免拍到"模型还没加载"的空壳
- **自动核验**：烘完 12 秒后再烘一次对比，结果不同就用新的（防止把半加载状态烘进去）
- **每把刀独立**：缓存键是「注册名 + meta + ModelName + TextureName」的内容签名，刀魂、符纸、材料不会混进来
- **归属校验**：每个图标旁附一个 `.sig`，绘制前比对签名，不一致就作废重烘——即使哈希撞了也不会显示成别人的刀
- **可热调**：图标大小与偏移能在游戏里用命令调，不必重启
- **缺失即回退**：没有图标的刀仍然显示原 3D 模型，不会出现紫黑方块

## 命令

`/bladeicons`（客户端命令）

| 子命令 | 说明 |
|---|---|
| `status` | 策略、缓存数、队列、包裹物品数、JEI 括号次数、替换/回退计数 |
| `auto on\|off` | 开关"自动补缺" |
| `build [all]` | 把所有刀排进烘焙队列；带 `all` 会先清空缓存 |
| `tune scale <值>` | 图标缩放（1.0 = 贴图边长对应 1.5 个槽位） |
| `tune offx\|offy <值>` | 图标偏移，单位是槽位 |
| `dump` | 导出 `config/mfn_bladeicons/dump.tsv`，列出每个缓存键对应的物品与 NBT |
| `clear` | 清空所有缓存图标并清空队列 |

`status` 里的三个计数器是排查用的：

```
创造/ JEI/ 旧行为: 12 / 340 / 0     ← 三处替换分别发生了多少次
回退模型: 2100                       ← 有多少次判定为"该用模型"
JEI 括号: 340                        ← JEI 绘制时段被识别到多少次
```

如果 `JEI 括号` 一直是 0，说明 JEI 不是在我们罩住的那个事件里画的。

## 配置

`config/bladeicons.cfg`

```ini
[general]
    B:enabled=true                 # 总开关
    S:policy=CREATIVE_AND_JEI      # CREATIVE_AND_JEI / CREATIVE_ONLY / ALL_GUI
    B:skipDamaged=false            # 耐久不满的刀是否强制用模型
    B:autoBake=true                # 自动补缺
    I:size=128                     # 图标边长（32–512），改后需重烘
    S:blacklist <                  # 注册名含这些词的不当作刀
        proudsoul
        ...
     >

[tuning]
    F:iconScale=1.0
    F:iconOffsetX=0.5              # 已按 1.5 槽位的绘制范围校准
    F:iconOffsetY=0.5
    I:bakeDelayMs=8000             # 入队后延迟多久再烘
    I:verifyDelayMs=12000          # 烘完多久再核验
```

> `blacklist` **不要**加 `wrapper`——那是「包装状态的刀」，本身就是刀（利刀无名 / 无铭 系列）。

## 缓存位置

```
config/mfn_bladeicons/
  icons/<key>.png      烘焙出来的图标
  icons/<key>.sig      该图标属于哪个"签名"，用于归属校验
  dump.tsv             /bladeicons dump 的产物
```

`<key>` 是签名哈希，`<sig>` 是完整签名。绘制前比对签名，不一致就作废重烘。

## 兼容性

| 项 | 值 |
|---|---|
| Minecraft | 1.12.2 |
| 加载器 | Forge 14.23.5.2847+ / Cleanroom |
| 环境 | **仅客户端**（服务器不需要装） |
| 前置 | [SlashBlade](https://www.curseforge.com/minecraft/mc-mods/slashblade)（`required-after:flammpfeil.slashblade`） |
| 编译目标 | Java 8 |

## 构建

```bash
./gradlew build
# 产物：build/libs/BladeIcons-<version>.jar
```

## 实现说明

**拦截点在渲染器，不在模型层。** 用原版公开 API 包住物品的 `TileEntityItemStackRenderer`：

```java
TileEntityItemStackRenderer old = item.getTileEntityItemStackRenderer();
item.setTileEntityItemStackRenderer(new BladeItemRenderer(old));
```

`BladeItemRenderer` 决定贴图还是交回 delegate，判定逻辑集中在 `RenderPolicy`。

**怎么知道「现在是 JEI 在画」。** 这一块先后试过三种做法，前两种都不行：

| 做法 | 结果 |
|---|---|
| 看「有没有打开界面」 | 生存物品栏、手持、人物模型全被替换 |
| 看「容器槽位画完了没有」 | JEI 列表与配方页**都在槽位之后画**，时间上分不开 |
| **看调用栈（当前实现）** | 精确区分 |

现在按调用者判断：

```java
StackTraceElement[] stack = Thread.currentThread().getStackTrace();
for (前 40 帧) {
    if (类名以 "mezz.jei.gui.overlay." 开头)  return true;   // 物品列表 → 图标
    if (类名以 "mezz.jei.gui.recipes." 开头)  return false;  // 配方页 → 模型
}
```

HEI 的类名刚好按包分开了这两条路径，这是它自己结构给的便利。代价是每次物品绘制要取一次栈（约 5–20 µs）。

**不能用 `glBegin`。** 这套渲染栈（Nothirium / RenderLib）运行在 OpenGL Core Profile，`glBegin` 属于废弃 API，**调用不报错但什么都不画**。图标用私有 `BufferBuilder` + `WorldVertexBufferUploader` 绘制；也不能复用 `Tessellator.getInstance()`，原版 `RenderItem` 正在使用它。

**TEISR 的坐标空间。** 被调用时上游已套好 `translate(8,8) + scale(1,-1) + scale(16,16)`，槽位范围是 −0.5…0.5、y 轴翻转。所以图标以模型单位绘制，并靠 `iconOffset` 补偿原点偏移（默认 0.5 / 0.5）。

**烘焙用 1.5 个槽位的范围。** 原版渲染会略微溢出槽位，只截 16×16 会缺角；现在按 24 单位渲染，贴图边长对应 1.5 个槽位。

**失败退避。** 某些键注定读不到文件，逐帧重试会刷屏；失败后该键 30 秒内不再尝试，但仍保留自愈能力。

## 已知限制

- 首次启动需要烘完全部图标（实测约 129 把刀，半分钟左右）
- 只有「被识别为刀」的物品才有图标；识别规则见 `blacklist` 与继承链判断
- 缓存键格式变动后需要 `/bladeicons clear` + `build` 重烘
- `CREATIVE_AND_JEI` 依赖 JEI 的绘制入口位置；若某个 JEI 版本换了事件，`JEI 括号` 计数会掉到 0，届时需要调整挂钩点
- 图标是"全新状态"的快照；破损状态的刀在 `skipDamaged=true` 时会回退到模型

## 许可

MIT
