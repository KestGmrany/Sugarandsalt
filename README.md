<p align="center"><img src="images/icon/App.webp" width="88" height="88" alt="砂糖と塩"></p>

<h1 align="center">砂糖と塩</h1>

<p align="center">同时支持 ONNX Runtime 与 NCNN 的 Android 图像处理工具，砂糖と塩 会是你的选择之一。</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-13%2B-3DDC84?logo=android&logoColor=white" alt="Android">
  <img src="https://img.shields.io/badge/ncnn-1.0.20261020-1E88E5" alt="ncnn">
  <img src="https://img.shields.io/badge/ONNX%20Runtime-1.31.1-005CED?logo=onnx&logoColor=white" alt="ONNX Runtime">
</p>

| | |
| :---: | :---: |
| <img src="images/screenshot/ApplicationHomepage.png" width="260" alt="砂糖と塩"> | <img src="images/screenshot/ApplicationHomepage.png" width="260" alt="砂糖と塩"> |
| <img src="images/screenshot/ApplicationHomepage.png" width="260" alt="砂糖と塩"> | <img src="images/screenshot/ApplicationHomepage.png" width="260" alt="砂糖と塩"> |

## 砂糖

- [x] **双引擎超分**：ONNX Runtime（`.onnx` / `.ort`）与 NCNN（`.param` + `.bin`），同一套流程自由切换
- [x] **抠图**：`task = "matting"` 的模型输出带 alpha 通道的前景图
- [x] **模型管理**：zip 模型包导入，一个包可含多个变体（x2 / x3 / x4），模型详情展示输入规格、切块参数、来源与许可，支持删除
- [x] **模型切换**：首页模型菜单，多版本展开二级菜单选择，选择结果会持久化，重启后自动恢复
- [x] **输出控制**：PNG / JPEG / WebP（有损），质量 90 / 95 / 100，可选「跟随原格式」；选中抠图模型时强制 PNG 并锁定质量选项，避免丢失 alpha
- [x] **图片流程**：相册选图、处理前后对比、分屏对比、图片详情、保存到相册 `Pictures/Sugarandsalt`、删除、一键撤销回源图
- [x] **作品集**：已处理图片的列表浏览
- [x] **NCNN 参数**：线程数、Vulkan 与 GPU 设备、fp16 / bf16 / int8 的存储与计算、Winograd 卷积、切块大小与重叠等
- [x] **ONNX Runtime 参数**：XNNPACK / NNAPI / CPU 后端、图优化级别、执行模式、内存策略、日志级别、切块
- [x] **外观**：玻璃（Glass）风格、浅色 / 深色 / 跟随系统、模糊效果、处理动画的粒子数量、页面转场样式
- [x] **关于页**：应用图标、版本信息与源码入口

## 塩

- [x]
