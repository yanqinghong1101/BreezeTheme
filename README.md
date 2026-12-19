# 🍃 BreezeTheme · 清风主题

> **120Hz 原生交互式动态壁纸 & 磨砂玻璃联动桌面小组件**  
> 清新治愈 × 萌宠治愈 × 未来科技 · 零广告 · 零联网权限 · 保留系统原生全面屏手势

[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-3DDC84?logo=android&logoColor=white)](#下载与安装)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)](#技术栈与本地构建)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](#技术栈与本地构建)
[![Privacy](https://img.shields.io/badge/Network%20Permission-None%20(100%25%20Offline)-0D9488)](#纯净与省电设计)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

---

## ✨ 简介

**清风主题（BreezeTheme）** 是一款专为高刷安卓手机（尤其是小米 HyperOS 等保留原生全面屏手势的系统）打造的轻量级交互主题应用。  
它不替换系统桌面、不破坏全面屏手势，通过 **原生 GPU 硬件加速 `WallpaperService` + 配色实时联动的磨砂玻璃桌面小组件**，同时为桌面和锁屏带来 120Hz 实时物理交互动画。

---

## 🎨 15 套精选主题（清新治愈 × 萌宠治愈 × 未来科技）

### 清新治愈系列（6 套）
| 主题 | 视觉风格 | 默认粒子 |
| :--- | :--- | :--- |
| **🍃 薄荷晨露 (Mint Dew)** | 冰透薄荷绿与晨雾柔光 | 🫧 晶莹水泡 |
| **☁️ 晴空海盐 (Sea Salt)** | 清透天青与轻盈流云 | ✨ 星光微尘 |
| **🌸 初春樱雾 (Sakura Mist)** | 浅粉瓷白与微风花瓣 | 🌸 飘落樱瓣 |
| **🌿 雨后森息 (Forest Mist)** | 鼠尾草绿与林间光尘 | 🍃 清风叶影 |
| **🍑 蜜桃苏打 (Peach Soda)** | 奶油蜜桃与柠檬气泡 | 🫧 晶莹水泡 |
| **🌙 月光冰川 (Moonlight Ice)** | 护眼深色冷月与极光微星 | ✨ 星光微尘 |

### 🐾 萌宠治愈系列（5 套 · 内置实时互动小动物）
| 主题 | 专属动态萌宠与交互 | 默认粒子 |
| :--- | :--- | :--- |
| **🐱 奶霜猫咪 (Cream Cat)** | 软萌奶猫：眨眼、耳朵轻抖、摇尾巴、视线追随指尖 | 🐾 软萌肉垫 |
| **🐕 晴日柴犬 (Sunny Shiba)** | 暖阳柴柴：标志豆豆眉、红项圈金铃铛、开心吐舌摇尾 | 🐾 软萌肉垫 |
| **🐰 草莓兔兔 (Berry Bunny)** | 垂耳软萌兔：怀抱草莓爱心、摸头歪耳弹跳 | 💕 元气爱心 |
| **🐼 竹林团子 (Bamboo Panda)** | 圆滚滚小熊猫：耳畔竹叶摇曳、星星眼与害羞腮红 | 🍃 清风叶影 |
| **🐳 星海蓝鲸 (Dream Whale)** | 护眼深海小蓝鲸：畅游星空、摆尾喷水花、星海鱼群伴游 | 🐟 星海小鱼 |

### 未来科技系列（4 套）
| 主题 | 视觉风格 | 默认特效 |
| :--- | :--- | :--- |
| **⚡ 赛博光网 (Cyber Neon)** | 黑曜石底 + 电光青/品红极光 + 3D 透视赛博网格 | 🌐 神经光网 |
| **💠 量子矩阵 (Quantum Matrix)** | 深邃翡翠黑 + 全息雷达脉冲环 | ⚡ 赛博光流 |
| **🌌 深空星穹 (Deep Space)** | 暗物质星云紫蓝 + 3D 透视网格 | ⬡ 全息六边 |
| **🔷 全息银白 (Holo Pulse)** | 亮色极简未来主义 + 电光蓝光网 | 🌐 神经光网 |

---

## ⚡ 核心交互动画亮点

- **🐾 实时互动萌宠引擎**：5 款原生矢量绘制的可爱小动物自带呼吸起伏、自然眨眼与摇尾/抖耳动作；手指滑动时**小动物眼神会实时追随你的指尖**，轻点或双击屏幕摸头即可触发**开心眯眼 `^ ^`、弹簧跳跃、害羞腮红与环绕爱心波纹**。
- **🌐 神经网络指尖光束**：在科技主题或「神经光网」模式下，悬浮节点自动织成激光连线，手指按住或滑动屏幕时，周围节点会实时向指尖射出高亮能量光束并产生微引力吸附。
- **💧 触控水波 / HUD 脉冲锁定**：
  - 清新主题下轻点桌面激起多层晶莹玻璃水波涟漪；
  - 科技主题下轻点触发**旋转分段式全息 HUD 锁定光环 + 十字准星冲击波**；
  - **双击任意空白处**释放全屏超脉冲爆发与双倍粒子飞散。
- **🧭 3D 陀螺仪视差 & 桌面切屏联动**：倾斜手机或左右滑动切屏时，多层极光、3D 透视网格、流体波浪与前景粒子呈现自然景深视差。
- **🧊 联动磨砂玻璃桌面小组件（2 款）**：
  - **清风磨砂灵动时钟（4×2）**：原生 `TextClock` 零耗电走时 + 时段问候语 + 点击右上角即可秒切主题；
  - **一键换肤胶囊（2×1）**：放在桌面轻点一下，无需打开 App 即可让桌面壁纸、锁屏壁纸与所有小组件同步换肤。
- **🎛️ 丝滑应用微交互**：420ms 全局色域平滑过渡（`animateColorAsState`）、弹簧按压回弹（`Spring`）、触感震动反馈（Haptics）、全屏纯享互动模式与随机换肤骰子。

---

## 📦 下载与安装

### 直接下载安装包（推荐）
- 最新版已签名 APK：**[`releases/BreezeTheme-v1.4.1.apk`](releases/BreezeTheme-v1.4.1.apk)**（约 10 MB，支持 Android 8.0 ~ Android 17+）
- 也可在右侧 [GitHub Releases](../../releases) 页面下载最新正式版。

### 使用方法
1. 安装 `BreezeTheme-v1.4.1.apk` 并打开 **清风主题 Breeze**；
2. 挑选喜欢的「清新治愈」「萌宠治愈」或「未来科技」主题，支持自定义 10 种粒子类型、密度、速度与各项交互开关；
3. 点击底部 **「一键应用到桌面与锁屏」**：
   - 小米 HyperOS 机型会自动调起系统动态壁纸选择器，点选 **「清风 · 交互动态主题壁纸」→ 应用** 即可；
4. 点击 **「添加磨砂时钟组件」 / 「添加一键换肤胶囊」**，把配套小组件固定到手机桌面：
   - 若小米 HyperOS 首次拦截了添加弹窗，应用会自动检测并弹出引导卡片，点击 **「去开启权限」** 将 **「桌面快捷方式」** 设为「始终允许」后返回，即可自动弹出系统确认窗口并带实时主题预览。

### 💡 小米 HyperOS 混搭小贴士（免 Root 最佳体验）
- 如需修改原位置系统应用图标或全手机全局字体，可直接在小米自带的 **「主题壁纸 → 我的 → 混搭」** 中单独应用喜欢的官方图标包与全局字体，再配合 **清风主题 Breeze** 的 120Hz 交互动态壁纸与磨砂小组件，两者互不冲突且完整保留系统原生全面屏手势。

---

## 🔒 纯净与省电设计

- **100% 离线零广告**：`AndroidManifest.xml` 中不申请且显式移除了 `INTERNET` 与 `ACCESS_NETWORK_STATE` 权限，无任何数据收集或广告 SDK。
- **智能休眠零后台耗电**：动态壁纸通过 `Choreographer` 对齐屏幕 VSync 原生刷新率，并在 `onVisibilityChanged(false)`（息屏或打开任意 App 时）立即注销渲染回调与加速度传感器监听。

---

## 🛠️ 技术栈与本地构建

- **语言与框架**：Kotlin 2.0.21 + Jetpack Compose (Material 3)
- **渲染引擎**：原生 Android `Canvas` + `SurfaceHolder.lockHardwareCanvas()` GPU 加速 + `Choreographer` VSync 物理粒子与弹簧插值引擎
- **系统集成**：`WallpaperService`、`SensorManager`、`AppWidgetProvider`、`AppWidgetManager.requestPinAppWidget()`

### 本地编译
```bash
# 确保本机已安装 JDK 17+ 和 Android SDK 34，并在项目根目录配置 local.properties (sdk.dir=...)
gradle assembleDebug
# 或构建 Release 包
gradle assembleRelease
```

---

## 📄 开源协议

本项目基于 [MIT License](LICENSE) 开源。
