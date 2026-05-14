# PhotoPalette 更新日志

按提交日期汇总每天的主要更新。所有日期为 `git log --date=short` 中记录的作者日期。

---

## 2026-05-14

> 工作区改动（尚未单独成 commit，本日通过单次提交合入）

- 架构解耦：将底部 Tab 切换从 `MainActivity` 拆分为 `HomeFragment`、`EditorFragment`、`ProfileFragment`，并新增 `BottomNavController`、`ImageSelectionController`、`ThemedScreen` 等原子化控制器，降低 Activity 逻辑负担。
- 布局拆分：新增 `fragment_home.xml`、`fragment_editor.xml`、`fragment_profile.xml`，`activity_main.xml` 改为 Fragment 容器 + 底部导航承载层。
- 首页与编辑页 UI 调整：引入 ConstraintLayout 依赖，修复首页无法向下滑动的问题，压缩底部 navigation bar 占比，重做底部图标、中心新增按钮、编辑页顶部空间和状态栏衔接。
- 日夜模式修复：统一系统栏、底部导航、最近作品卡片、选项 Chip、个人页控件的日夜主题颜色，补充 `bg_nav_item_selected_day.xml`、`bg_recent_card_day.xml` 等浅色态资源。
- 手势返回修复：编辑页或个人页触发返回时先回到首页，只有在首页返回才退出 App。
- 模板趋势调研：新增 `docs/product/photo-template-trend-research-2026.md` 与 `docs/product/template-research/` 图片示例，沉淀抖音、小红书流行照片边框和海报模板的设计分析。
- 三套模板升级：`PaletteCardView` 中 Minimal 升级为高级展览边框，Magazine 升级为色彩杂志海报，City 升级为旅行手账拼贴；优化文字间距、图文层级、色票轨道、标签、胶带和元数据排版。
- 复用能力补充：新增 `.agents/skills/refactor-decoupling/SKILL.md`，用于后续重构、模块化和解耦类任务。
- 卡片预览支持点击色票一键复制 HEX：在 `PaletteCardView` 加入触摸命中识别，并在主页面通过 `ClipboardManager` 写入剪贴板，附带触觉反馈和 Toast 提示。
- 信息标签长按一键重置 EXIF：避免新增按钮，改在 `metadataView` 上长按重新读取原图 EXIF 并刷新元数据 UI。
- 导出按钮加入加载态与触觉反馈：导出过程中按钮文案切换为"导出中..."并禁用，导出成功后触发 `HapticFeedbackConstants.CONFIRM`，避免重复点击。
- 真实"最近作品"历史：新增 `RecentWorksManager`，将最近 6 条作品（原图 URI + 中心方形缩略图 + 标题 + 时间戳）持久化到 `SharedPreferences` 和内部存储；导出成功后自动收藏。
- 首页最近作品占位/真实状态切换：`activity_main.xml` 三张卡改为可点击；`MainActivity.refreshRecentWorks` 在进入首页时刷新，空态显示低透明度引导文案，点击空卡跳转选图器，点击已有作品直接恢复编辑。
- 相对时间显示工具：`刚刚 / N 分钟前 / N 小时前 / N 天前 / 更早`。

## 2026-05-12

- **Refresh editor UI and app architecture** (`e063792`)：大规模重写编辑器界面与整体架构（60 files, +1369 / -567）。
- **Implement minimal palette card MVP** (`1074a3b`)：完成最小可用的色票卡 MVP 渲染流程（5 files, +277 / -15）。
- **Save existing editor updates** (`584fa89`)：保存编辑器累计的草稿改动（20 files, +831 / -48）。

## 2026-05-11

- **Refactor Android app to Kotlin XML views** (`e530078`)：将 Android 应用全面切换到 Kotlin + XML View 体系（22 files, +1365 / -1434）。
- **Refine poster templates and editor UI** (`1d5b281`)：打磨海报模板与编辑器 UI 细节（3 files, +173 / -55）。
- **Expand Android MVP templates and export options** (`a9cecae`)：扩充 MVP 模板种类与导出选项（6 files, +542 / -86）。
- **Document personal GitHub sync setup** (`a8a6c81`)：补充个人 GitHub 同步说明文档（1 file, +13 / -7）。
- **Preserve photo ratio and read EXIF metadata** (`eefcbbb`)：保留照片宽高比并读取 EXIF 元数据（7 files, +240 / -63）。
- **Add GitHub sync instructions** (`83d99ce`)：新增 GitHub 同步使用说明（1 file, +43）。
- **Initial Android v0.1 prototype** (`7550026`)：Android v0.1 原型首次提交，奠定基础工程结构（18 files, +3148）。

---

> 数据来源：`git log --pretty=format:"%h %ad %s" --date=short --shortstat`
