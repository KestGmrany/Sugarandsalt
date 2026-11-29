# 砂糖と塩 / Sugarandsalt

一个 Android 端的图片超分（放大）与抠图工具，基于 Kotlin + Jetpack Compose，界面使用 [Miuix](https://github.com/compose-miuix-ui/miuix) 的 Glass 组件。

## 功能

- **超分放大**：支持 ONNX Runtime（`.onnx` / `.ort`）与 ncnn（`.param` + `.bin`）两种引擎
- **抠图**：`task = "matting"` 的模型输出带 alpha 通道的前景图
- **模型管理**：以 zip 模型包导入，支持一个包内含多个变体（如 x2 / x3 / x4），可查看每个模型的输入规格、切块参数、来源与许可
- **模型切换**：首页左上角模型菜单，多版本模型展开二级菜单选择；当前选择的模型会持久化，重启后自动恢复
- **输出控制**：输出格式 PNG / JPEG / WebP（有损）、输出质量 90 / 95 / 100、可选"跟随原格式"；选择抠图模型时强制 PNG 并锁定上述选项，避免 alpha 丢失
- **图片处理**：相册选图、处理前后对比、图片详情、图片对比、保存到相册（`Pictures/Sugarandsalt`）、删除
- **外观**：玻璃（Glass）风格、深浅色主题、透明/模糊效果与背景采样

## 界面

| 页面 | 说明 |
| --- | --- |
| 首页 | 选择模型、选图、开始处理、保存 / 删除、进入图片库、分屏对比 |
| 图片库 | 已处理图片列表，进入图片详情 |
| 图片详情 / 图片对比 | 查看单图信息、前后对比 |
| 模型管理 / 模型详情 | 导入、删除、查看模型包与变体 |
| 设置 | 主题、NCNN 参数、ONNX 参数、关于 |

## 环境要求

- JDK 21
- Android SDK：`compileSdk 37`、`minSdk 33`、`targetSdk 37`
- Android NDK `30.0.16248370`、CMake `4.5.0`（ncnn 桥接层）
- 仅构建 `arm64-v8a`（ncnn 预编译库与 JNI 目前只提供该 ABI）
- Gradle 9.9.1（随 wrapper 提供），AGP 9.5.1，Kotlin 2.4.21

## 构建

1. 在项目根目录创建 `local.properties`（不要提交）：

   ```properties
   sdk.dir=/path/to/android-sdk
   ndk.dir=/path/to/android-ndk
   cmake.dir=/path/to/android-sdk/cmake/4.5.0
   ```

2. 构建 Debug 包：

   ```bash
   ./gradlew :app:assembleDebug
   ```

产物位于 `app/build/outputs/apk/debug/`。

## 模型包格式

模型以 zip 形式导入，解压到应用私有目录 `filesDir/models/<包目录>/`。包根目录需要 `info.json`（或直接被识别为单模型的模型文件），字段定义见 `ModelManifest`：

```json
{
  "schema": 1,
  "id": "realesrgan-x4plus",
  "name": "RealESRGAN x4plus",
  "engine": "ncnn",
  "task": "upscale",
  "scale": 4,
  "tags": ["photo"],
  "input": { "layout": "NCHW", "dtype": "float32", "range": "0-1", "channels": 3, "dynamic": false },
  "tiling": { "tileSize": 256, "overlap": 16, "align": 8 },
  "files": { "model": "realesrgan-x4plus.param", "weights": "realesrgan-x4plus.bin" },
  "models": [
    {
      "id": "x4",
      "name": "x4",
      "scale": 4,
      "files": { "model": "realesrgan-x4plus.param", "weights": "realesrgan-x4plus.bin" }
    }
  ],
  "author": { "name": "author", "github": "author" },
  "repository": "https://github.com/author/repo",
  "license": "BSD-3-Clause"
}
```

主要字段：

| 字段 | 说明 |
| --- | --- |
| `engine` | `onnx`（ONNX Runtime）或 `ncnn` |
| `task` | `upscale`（超分）或 `matting`（抠图） |
| `scale` | 默认放大倍数；可被变体覆盖 |
| `input` | 输入布局 / 数据类型 / 数值范围 / 通道数 / 是否动态尺寸 |
| `tiling` | 切块大小、重叠、对齐 |
| `files` | 模型文件；ncnn 需要额外提供 `weights`（`.bin`） |
| `models` | 变体列表；为空时按 `files` 生成单个变体 |
| `matting` | 抠图专用：输入尺寸、归一化均值/标准差、输出通道、是否反转 |
| `params` | 模型自定义参数（浮点），会在模型详情页以输入框呈现 |

## 目录结构

```
app/src/main/kotlin/westgerani/kestgmrany/sugarandsalt/
├── navigation/      路由与跨页转场
├── ui/
│   ├── component/   背景效果、模糊、玻璃相关组件
│   ├── home/        首页、图片库、图片详情、图片对比
│   ├── model/       模型管理、模型详情
│   └── settings/    设置、主题、NCNN / ONNX 参数、关于
├── upscale/         模型清单与存储、ONNX / ncnn 推理、预设
└── utils/           自适应组件、页面工具、顶层浮层
app/src/main/cpp/    ncnn JNI 桥接
app/src/main/jniLibs/arm64-v8a/libncnn.so
```

## 说明

- 本仓库不包含任何模型权重文件；模型需要自行准备并按上面的格式打包导入。
- 模型与推理均为本地执行，不上传图片；应用只在保存时写入系统相册。
- 界面文案目前为中文。
- `.miuix/`、`.model/`、`local.properties` 等只用于本地参考或本机配置，已在 `.gitignore` 中排除。

## 许可

本项目基于 [Apache License 2.0](LICENSE) 开源。
