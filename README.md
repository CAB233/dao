# 倒班表

离线运行的 Android 倒班排班应用，数据仅保存在本机。

## 功能

- 班次模板：自定义班次名称、时间段（支持跨零点夜班与休班）和颜色，所有方案共用
- 周期排班：设置 1–99 天周期与基准日期，自动推导每天班次，支持多班组对照与切换
- 月历视图：按班次着色显示排班，支持法定节假日、调休与农历，点选日期查看各班组安排
- 桌面小组件：提供周视图和月视图两种小组件，随尺寸自动调整显示范围，样式与应用同步
- 界面样式：支持 Miuix 和 COUI（Android 12 及以上），支持浅色、深色与跟随系统
- 分享与导入：支持通过二维码或文本导出、导入排班方案

## 下载

在 [Releases](https://github.com/CAB233/dao/releases/latest) 下载 `Dao-<版本>.apk` 安装。

## 构建

需要 JDK 21、Android SDK 37.1、Android NDK 30.0.16248370 与 CMake 3.22.1 及以上。

```bash
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease
./gradlew ktfmtCheck
./gradlew ktfmtFormat
```

## 开源依赖

- [miuix](https://github.com/compose-miuix-ui/miuix)
- [COUI-Kit](https://github.com/ItosEO/COUI-Kit)
- [ZXing-C++](https://github.com/zxing-cpp/zxing-cpp)
- [QR Code generator](https://github.com/nayuki/QR-Code-generator)
- [Tyme](https://github.com/6tail/tyme4kt)
- [AboutLibraries](https://github.com/mikepenz/AboutLibraries)

## 许可

[AGPL-3.0](LICENSE)
