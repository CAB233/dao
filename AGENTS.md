# AGENTS.md

## 设计

### 核心概念（两层数据模型）
- **班次模板（"基本天"）**：名称 + 起止时间 + 颜色，只定义一次、全程复用。例：「早班 08:00–15:00」。结束时间早于开始 = 跨零点夜班（标注"次日"）。**不内置休息模板**；用户可自行建名为"休息"的班次。
- **倒班方案**：周期天数 N（用户文本输入 1–99，不提供预设）+ 周期第 1..N 天各挂哪个模板（点选复用）+ **锚点日期**（周期第 1 天对应真实日期）。任意日期班次 = `模板[(日期 − 锚点) mod N]`，纯本地推导。
- **换班覆盖**：个别日期手动指定班次、优先于周期推导——本期 UI 不做，数据模型预留（`overrides`）。

### 桌面小组件（`widget/`）
- 两种独立组件：**本周排班 4×1**、**排班月历 4×4**；使用当前启用方案的默认班组，周起始日、节假日/农历与明暗主题沿用应用设置。
- `PlanRepository.update` 保存后通知刷新；普通午夜闹钟、系统时间/时区广播和每 30 分钟桌面周期更新负责日期刷新。绘制在 `goAsync` 后台协程完成，单次更新位图总量约束为 2MB。

### Miuix 图标规范与特例
- 常规场景遵循 Miuix 图标规范：底部导航栏 / 侧边导航栏目标使用实心符号（`MiuixIcons.Symbol.*Fill`），顶栏、操作按钮、设置项与列表行使用线性符号（`MiuixIcons.Symbol.*`）。
- **特例**：Miuix 主页状态卡片（`HomeScreen.kt` 的 `RosterStatusCard`）背景大图标固定使用 Material 图标（`Icons.Rounded.CheckCircleOutline` / `Icons.Rounded.ErrorOutline`），不要替换为 Miuix Symbol 或 Lucide 图标。

## 构建与测试命令

Kotlin 源码和 Gradle Kotlin 脚本统一使用 ktfmt 的 KotlinLang 风格（4 空格缩进），版本由 `gradle/libs.versions.toml` 管理。

```bash
./gradlew ktfmtFormat  # 自动格式化
./gradlew ktfmtCheck   # 只检查格式，不修改文件

./gradlew :app:assembleDebug

# 发布（签名配置见下）
./gradlew :app:assembleRelease  # → app/build/outputs/apk/release/Dao-<版本>.apk

# PR 构建（独立包名，可与正式版同时安装）
./gradlew :app:assembleDebug :app:assembleRelease -PIS_PR_BUILD=true
```

- 只需要由人进行安装和测试。

## 工作规程（每次改动必须遵守）

1. 每次改动至少跑：`git diff --check`（空白错误）+ 与变更匹配的 Gradle 任务（改 UI/逻辑 → `:app:assembleDebug`；动了可测模块 → `:app:testDebugUnitTest`）。
2. **保留用户已有的未提交改动**；不使用 `git reset --hard` / `git checkout --` 等破坏性操作。
3. **不修改、不输出 `local.properties`**（含 sdk.dir 等内容）。
4. 完成后先报告：改了什么 + 验证结果（构建/测试输出），再谈后续。
