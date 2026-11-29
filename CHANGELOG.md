# CHANGELOG

## [0.6.3] - 2026-11-29

### Fixed
- 改用调用栈判定（`mezz.jei.gui.overlay.*` → 图标，`mezz.jei.gui.recipes.*` → 模型）。
  之前用「容器槽位之后」的时间点判断，无法区分 JEI 列表与配方页，导致
  生存模式下列表不显示图标、配方页里列表也变成模型

## [0.6.2] - 2026-11-29

### Fixed
- 删掉「JEI 界面整页用图标」的分支：JEI 配方页应该显示模型

## [0.6.1] - 2026-11-29

### Fixed
- 判定机制从「在 DrawScreenEvent.Post 前后开括号」改为「绘制顺序」（槽位之后算覆盖层）。
  实测括号开了 7762 次而替换数为 0，说明 HEI 的列表不在那个时间窗口内

## [0.6.0] - 2026-11-29

### Added
- 替换策略 `policy`：`CREATIVE_AND_JEI`（默认）/ `CREATIVE_ONLY` / `ALL_GUI`
- 用事件优先级识别 JEI/HEI 的绘制时段（`RenderContext` + `RenderContextHandler`），不依赖 Mixin
- 配置项 `skipDamaged`：耐久不满的刀可强制走模型
- `status` 增补策略、JEI 括号次数、创造/JEI/旧行为三路替换计数、回退计数

### Changed
- 默认行为从"任何界面都贴图"改为"只有创造物品栏与 JEI 贴图"。
  生存物品栏、工作台、箱子恢复 3D 模型，因此耐久菱形与断刀材质重新可见，
  物品栏背景里的人物模型也不会再"手持一张贴图"

## [0.5.1] - 2026-11-23

### Fixed
- 加载失败重试退避：注定读不到的键 30 秒内不再尝试，避免每帧刷计数器

## [0.5.0] - 2026-11-23

### Added
- `blacklist` 改为配置项，排除刀魂、符纸、材料等非刀物品
- 缓存键改为内容签名（注册名 + meta + ModelName + TextureName），并写入 `.sig` 旁注做归属校验

### Fixed
- 刀魂被当作刀烘焙，与真刀共用图标
- 签名包含会变化的显示名，导致同一把刀反复失效重烘

## [0.4.1] - 2026-11-23

### Fixed
- 恢复被误排除的 `wrapper`（包装状态的刀，利刀无名 / 无铭系列）
- `collectAll` 按缓存键去重，避免同一把刀被多个物品重复枚举

## [0.4.0] - 2026-11-23

### Removed
- 删除 `frame` 调试命令与 `debugFrame` 配置项（该功能从未正常工作）

## [0.3.4] - 2026-11-23

### Fixed
- 图标偏移默认值改为 0.5 / 0.5
- 修正配置项类型（`iconScale` / `iconOffset` 由字符串改为浮点）

## [0.3.2] - 2026-11-23

### Fixed
- `ConcurrentModificationException`：核验逻辑改为两段式，先收集到期键再处理

## [0.3.0] - 2026-11-23

### Added
- 烘焙核验机制：烘完 12 秒后二次烘焙，结果不同则覆盖
- 烘焙延迟默认提升到 8 秒，并在取像素前先预热渲染一次

## [0.2.0] - 2026-11-23

### Added
- `tune` 命令（scale / offx / offy）与三个调参配置

## [0.1.6] - 2026-11-23

### Fixed
- 图标不可见：改用私有 `BufferBuilder` + `WorldVertexBufferUploader`
  （`glBegin` 在 Core Profile 下静默失效；共享 `Tessellator` 会被原版 `RenderItem` 占用）

## [0.1.0] - 2026-11-23

### Added
- 首版：包装 `TileEntityItemStackRenderer`，离屏烘焙 128×128 图标并缓存