# Better F1-Dynamic HUD

适配 **Minecraft 26.4 / Fabric** 的客户端模组：把原版 F1 的“显示 / 隐藏 HUD 与双手”两态切换，扩展为三态循环。

## 三种模式（按 F1 循环切换）

| 模式 | 双手 | HUD |
| --- | --- | --- |
| 1. 默认 | 显示 | 显示（原版行为） |
| 2. 隐藏 HUD 与双手 | 隐藏 | 隐藏（原版 F1） |
| 3. 智能 HUD | 保留 | 平时隐藏；滑动滚轮或按 1-9 切换手持物品时上浮出现，停留一段时间后下浮消失 |

第三模式下，每次切换手持物品都会重新计时；HUD 上浮、下浮都有滑动动画。

## 依赖

- Minecraft 26.4
- Fabric Loader 0.20.1+
- Java 25
- [Cloth Config](https://modrinth.com/mod/cloth-config) 26.4.162+（**必需**，配置由它的 AutoConfig 提供）
- [Mod Menu](https://modrinth.com/mod/modmenu)（可选，装了才能在模组列表里直接点开配置界面）

## 配置

配置项很少，所以没有另写配置界面，直接使用 Cloth Config：

- 装了 Mod Menu：`Mod Menu -> Better F1-Dynamic HUD -> 配置`
- 没装 Mod Menu：手动编辑游戏目录下的 `config/better-f1-dynamic-hud.json`

```json
{
  "stayTimeMs": 2000,
  "slideDistance": 20,
  "showSpeed": 160,
  "hideSpeed": 120
}
```

| 字段 | 含义 | 默认 | 范围 |
| --- | --- | --- | --- |
| `stayTimeMs` | 切换手持物品后 HUD 停留多久再消失（毫秒） | 2000 | 100-30000 |
| `slideDistance` | 上浮/下浮的滑动距离（GUI 像素） | 20 | 1-200 |
| `showSpeed` | 上浮速度（像素/秒） | 160 | 20-2000 |
| `hideSpeed` | 下浮速度（像素/秒） | 120 | 20-2000 |

> 给玩家的提示：本模组依赖 Cloth Config，不需要也不会生成额外的配置代码；请通过 Mod Menu 里的配置按钮修改，或直接编辑 `config/better-f1-dynamic-hud.json` 后重启游戏。

配置界面与选项文本已提供 `en_us`、`zh_cn`、`zh_tw`、`ja_jp` 四种语言。

## 构建

```bash
./gradlew build
```

产物：`build/libs/better-f1-dynamic-hud-26.4-beta-1.0.1.jar`。

开发预览：`./gradlew runClient`（`gradle.properties` 中已配置本机 JDK 25 路径，换机器时改 `org.gradle.java.home`）。

## 实现说明

- `HudMixin`
  - 拦截 `Hud.toggle()`（原版 F1 的调用点），改为三态循环，并只在“隐藏 HUD 与双手”模式下把 `isHidden` 置为 `true`。
  - 智能模式不再取消整个 `Hud.extractRenderState`，而是只用 `@WrapOperation` 包装每个 HUD 元素的绘制调用：隐藏阶段跳过这些元素，显示阶段给它们加上纵向偏移；暗角、细雪冰霜、传送门、反胃、望远镜等镜头特效（`extractCameraOverlays`）和睡觉遮罩始终按原版固定绘制，既不会消失，也不会跟着 HUD 平移（避免全屏纹理边缘露出淡色弧线/色差）。
  - 隐藏阶段同时抑制 F3 调试覆盖层。
- `MinecraftMixin`：客户端 tick 末尾轮询 `Inventory.getSelectedSlot()`，槽位变化（滚轮或 1-9 等）即触发浮现并刷新停留计时。
- `HudModeManager`：三态状态机与滑动动画（按真实帧间隔推进，因此速度单位是像素/秒，不受帧率影响）。
- `HudConfig` + Cloth Config AutoConfig：读写 `config/better-f1-dynamic-hud.json`。
- `ModMenuIntegration`：仅在装有 Mod Menu 时加载，提供配置界面入口。

## 协议

本项目采用 [MITNC-1.0（MIT + NO CLAUDE）](LICENSE) 源码可用许可（SPDX：`LicenseRef-MITNC-1.0`，非 OSI 开源协议）。
