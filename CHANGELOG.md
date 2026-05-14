# PhotoPalette 更新日志

按提交日期汇总每天的主要更新。所有日期为 `git log --date=short` 中记录的作者日期。

---

## 2026-05-14

> 工作区改动（尚未单独成 commit，本日通过单次提交合入）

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
