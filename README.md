<p align="center">
  <a href="https://github.com/maple-days"><img src="https://github.com/maple-days.png?size=96" width="56" alt="Maple Days"></a>
</p>

<p align="center">
  <sub><b>Maple Days</b> · 《打脸日常》整合包 mod · Minecraft 1.12.2</sub>
</p>

# BladeIcons

把每一把拔刀剑**预先烘成一张 128×128 的图标**，物品界面里直接贴图——翻拔刀剑物品栏/HEI 不再卡顿。

支援 Minecraft **1.12.2** ｜ **仅客户端** ｜ 需要 **SlashBlade**

---

## 为什么需要它

拔刀剑的刀不走普通物品图标，而是走 `TileEntityItemStackRenderer` **每把都渲染完整 3D 模型**（3k–7k 顶点），每种刀还有独立贴图。

装十几个附属之后，一屏 40 个物品栏位 = 40 次模型绑定 + 40 次贴图切换，翻到那一页必然卡一下。

本 mod 把这件事拆成两半：

1. **烘一次**：把每把刀渲染进离屏缓冲，存成 PNG
2. **以后只贴图**：物品界面里直接画那张 PNG，不再碰 3D 模型

世界里的掉落物、手持、展示框**仍然走原版 3D 渲染**——只有 GUI 被替换。

## 特性

- **只影响 GUI**：物品栏、容器、HEI、创造模式物品栏；世界里完全不变化
- **按需烘焙**：启动后对比缓存，缺哪张补哪张，每帧只烘 1 张，不卡启动
- **等加载完再烘**：入队后延迟 8 秒 + 先渲染一次预热，避免拍到"模型还没加载"的空壳
- **自动核验**：烘完 12 秒后再烘一次对比，结果不同就用新的（防止早期版本拍错）
- **每把刀独立**：缓存键是「注册名 + meta + ModelName + TextureName」的内容签名，刀魂等材料不会混进来
- **可热调**：图标大小与偏移能在游戏里用命令调，不必重启
- **缺失即回退**：没有图标的刀仍然显示原 3D 模型，不会出现紫黑方块

## 命令

`/bladeicons`（客户端命令）

| 子命令 | 说明 |
|---|---|
| `status` | 查看启用状态、缓存数、队列长度、包裹物品数、GUI 调用与绘制计数 |
| `auto on\|off` | 开关"自动补缺" |
| `build [all]` | 把所有刀排进烘焙队列；带 `all` 会先清空缓存 |
| `tune scale <值>` | 图标缩放（1.0 = 贴图边长对应 1.5 个槽位） |
| `tune offx\|offy <值>` | 图标偏移，单位是槽位 |
| `dump` | 导出 `config/mfn_bladeicons/dump.tsv`，列出每个缓存键对应的物品与 NBT |
| `clear` | 清空所有缓存图标并清空队列 |

## 配置

`config/bladeicons.cfg`

```ini
[general]
    B:enabled=true          # 是否在 GUI 里用图标替代 3D
    B:autoBake=true         # 自动补缺
    B:debug=false
    I:size=128              # 图标边长（32–512），改后需重烘
    S:blacklist <           # 注册名含这些词的不当作刀
        proudsoul
        ...
     >

[tuning]
    F:iconScale=1.0
    F:iconOffsetX=0.5
    F:iconOffsetY=0.5
    I:bakeDelayMs=8000      # 入队后延迟多久再烘
    I:verifyDelayMs=12000   # 烘完多久再核验
```

> `blacklist` **不要**加 `wrapper`——那是「包装状态的刀」，本身就是刀（利刀无名 / 无铭 系列）。

## 缓存位置

```
config/mfn_bladeicons/
  icons/<key>.png      烘焙出来的图标
  icons/<key>.sig      该图标属于哪个"签名"，用于归属校验
  dump.tsv             /bladeicons dump 的产物
```

`<key>` 是签名哈希，`<sig>` 是完整签名（注册名|meta|ModelName|TextureName）。绘制前会比对签名，不一致就作废重烘——这样即使哈希撞了，也不会显示成别人的刀。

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

`BladeItemRenderer` 满足两个条件才贴图，否则原样交回：`currentScreen != null`（在 GUI 里）与「有缓存图标」。

**不能用 `glBegin`。** 这套渲染栈（Nothirium / RenderLib）运行在 OpenGL Core Profile，`glBegin` 属于废弃 API，**调用不报错但什么都不画**。图标用私有 `BufferBuilder` + `WorldVertexBufferUploader` 绘制；也不能复用 `Tessellator.getInstance()`，原版 `RenderItem` 正在使用它。

**TEISR 的坐标空间。** 被调用时上游已套好 `translate(8,8) + scale(1,-1) + scale(16,16)`，槽位范围是 −0.5…0.5、y 轴翻转。所以图标以模型单位绘制，并靠 `iconOffset` 补偿原点偏移（默认 0.5 / 0.5）。

**烘焙用 1.5 个槽位的范围。** 原版渲染会略微溢出槽位，只截 16×16 会缺角；现在按 24 单位渲染，贴图边长对应 1.5 个槽位。

**失败退避。** 某些键注定读不到文件，逐帧重试会刷屏；失败后该键 30 秒内不再尝试，但仍保留自愈能力。

## 已知限制

- 首次启动需要烘完全部图标（约 129 把刀，半分钟左右）
- 只有「被识别为刀」的物品才有图标；识别规则见 `blacklist` 与继承链判断
- 缓存键格式变动后需要 `/bladeicons clear` + `build` 重烘

## 许可

MIT
