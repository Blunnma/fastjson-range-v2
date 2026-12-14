# 壁纸动态效果（克制版）设计与实现

> 实现文件：`src/main/resources/static/range/wallpaper-fx.js`（约 190 行，无依赖）
> 样式挂载：`range.html` 中 `body::before`（网格层）+ `<canvas id="wpFx">`（可选微光）

## 一、设计取向：安静、克制、不抢焦点

| 项 | 做法 | 为什么 |
|---|---|---|
| 主体动效 | **只有壁纸网格做轻微视差跟随**，最大位移 5px | 肉眼可感知但不产生"页面在动"的错觉 |
| 涟漪 | **已移除** | 扩散环视觉噪声大，抢内容 |
| 光晕 | **已关闭**（`GLOW:false`），纯视差，Canvas 层直接 `display:none` | 完全无光效，最安静 |
| 回落 | 鼠标静止 700ms 后视差缓慢回中 | 避免"突然停住"的僵硬感 |

## 二、实现思路（性能优先）

### 1. 网格独立成层，用 transform 而不是 background-position
```css
body::before{
  content:''; position:fixed; inset:-20px; pointer-events:none; z-index:0;
  background-image:var(--wp-gridL); background-size:40px 40px;
  transform:translate3d(var(--wp-px),var(--wp-py),0);
  will-change:transform;
}
```
- `translate3d` 走**合成器线程**，只重合成不重绘，比改 `background-position`（触发整页背景重绘）便宜一个数量级；
- `body` 的背景里已去掉 grid 图层，避免双层网格叠加产生摩尔纹。

### 2. 视差映射
```js
nx = (mouseX / W - 0.5) * 2;        // -1..1
tgtX = -nx * MAX_SHIFT;             // 反向跟随，最大 ±5px
curX += (tgtX - curX) * EASE;       // 0.06 阻尼，约 0.3s 到位
```

### 3. 微光（可选，默认开启但极弱）
- 只遍历 `GLOW_RADIUS = 64px` 内的节点；
- 亮度 `GLOW_ALPHA(0.10) × glow × t²`，节点半径仅 `1.05 + 0.4t`；
- **无外圈光晕、无涟漪环**；
- 脏矩形只清 64px 见方区域，成本可忽略。

### 4. 静帧即停
```js
var settled = curX === tgtX && curY === tgtY && glow === 0;
if (settled) { running = false; return; }
```
鼠标不动 → 视差回中、微光衰减到 0 → 停止 `requestAnimationFrame`，**静置 0 CPU**。

### 5. 降级
- `prefers-reduced-motion: reduce` → 关闭；
- `pointer: coarse`（触屏）→ 关闭，省电；
- 标签页隐藏 / 窗口失焦 → 停止。

## 三、可调参数（`WP_FX`）

| 参数 | 默认 | 说明 | 建议区间 |
|---|---|---|---|
| `MAX_SHIFT` | **5** | 壁纸视差最大位移(px) | 2（几乎无感）~ 8（明显但仍克制） |
| `EASE` | 0.06 | 视差插值系数 | 0.03 更慢更稳 / 0.12 更跟手 |
| `IDLE_FADE` | 700 | 静止多久开始回中(ms) | 500~1200 |
| `GLOW` | **false** | 是否保留微光（当前为纯视差） | 想要一点点光就设 `true` |
| `GLOW_RADIUS` | 64 | 微光半径(px) | 40~90 |
| `GLOW_ALPHA` | 0.10 | 微光峰值亮度 | 0.06~0.14 |
| `GLOW_NODE_R` | 1.05 | 节点基础半径 | 1.0~1.2 |
| `MAX_DPR` | 1.5 | 像素比上限 | 1.5~2 |

控制台实时调：`WP_FX.MAX_SHIFT = 8`（下一帧生效）。
只想保留纯视差：`WP_FX.GLOW = false`。

## 四、与旧版对比

| 维度 | 旧版（涟漪版） | 新版（克制版） |
|---|---|---|
| 光标处峰值 alpha | 0.62 | **0.10** |
| 影响半径 | 165px | **64px** |
| 涟漪环 | 240px/s 扩散，最多 4 个 | **无** |
| 外圈微光 | 有（3.2× 半径） | **无** |
| 视差 | 无 | **±5px transform** |
| 视觉感受 | 明显、活泼 | 安静、几乎不抢注意力 |

## 五、性能
- 视差：纯 `transform` 合成，无重绘；
- 微光：单帧最多约 `(2×64/40)² ≈ 10` 个节点，可忽略；
- 静止：完全停帧。

实测（1600×1050，持续移动）：帧间隔稳定 16.6ms，60fps 无掉帧。
