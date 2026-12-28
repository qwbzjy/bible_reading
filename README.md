# 每日读经（Bible Reading）

一款纯离线的 Android 读经应用：每天读一章，不设硬性配额；可手动标记「已读」，自动记录日期、连续天数与全书进度；经文为中英对照（和合本 CUV + KJV）；可对任意经文段落写感悟笔记。

## 功能

- **读经**（首页）
  - 逐章阅读，每日一章的节奏；顶部书名/章号可点开章节选择（66 卷 + 章节网格，已读章有标记）
  - 点选单节，再点另一节扩展为范围；底部操作条：复制 / 查看已写感悟 / 写感悟
  - **自由复制**：整章正文处于同一个系统文字选择容器中——长按任意文字选中一个词，
    拖动两个手柄可跨行、跨节连续扩选，用系统浮动菜单「复制 / 全选 / 分享」；
    节号不参与选择，复制结果不含数字
  - 顶部 ✎ 按钮可直接写「本章感悟」
  - 章末尾「我已读完，标记并继续」：记录已读时间，自动跳到下一章；已读后可取消标记
  - 上一章 / 下一章、全书进度百分比
- **中英对照**：和合本（简体神版）与 King James Version 按节号对齐；诗篇题注、雅歌〔新娘〕等标注保留
- **笔记**：按出处搜索、查看、编辑、删除；单条感悟或全部感悟可分享 / 导出
  - 分享弹层提供：复制文本、复制 Markdown、系统分享、保存为 .md 文件
  - 分享时始终把全文放进剪贴板兜底（很多手机应用不收 .md 文件，直接分享文件会收不到内容）
- **回顾**
  - 全书进度、连续读经天数、今日已读、近 7 天、感悟数量
  - 「读经日历」热力图（近 26 周，周一为一周起点），点任意日期查看当天读了哪些章
  - 旧约 / 新约各书卷进度条
- **设置**：每日提醒（开关 + 提醒时间，默认 08:00）、经文语言（中英对照 / 仅中文 / 仅英文）、经文字号（4 档）、主题（跟随系统 / 浅色 / 深色）、导出感悟
- **完全离线**：未声明 `INTERNET` 权限，经文内置于 APK，阅读记录与笔记保存在本机 Room 数据库，不联网、不上传

## 技术栈

Kotlin · Jetpack Compose（Material 3）· MVVM · Room · DataStore Preferences · kotlinx.serialization · AlarmManager

- `minSdk 26`、`targetSdk 36`、`compileSdk 37`（AGP 9.1.0，Gradle 9.3.1，JDK 17+）
- 单模块，手动依赖注入（`di/AppContainer.kt`），底部 4 个标签页

## 目录结构

```
app/src/main/java/com/wenbo/biblereading/
├── BibleApp.kt              # Application：初始化容器、首次导入经文、恢复提醒
├── MainActivity.kt          # 入口：加载页 / 错误页 / 4 个标签页
├── data/
│   ├── db/                  # Room 实体、DAO、数据库
│   ├── ReadingRepository.kt # 经文导入、阅读记录、笔记、设置
│   └── SettingsRepository.kt# DataStore 设置
├── domain/
│   ├── BibleCatalog.kt      # 66 卷书元数据、章节导航（生成文件）
│   ├── ProgressStats.kt     # 进度、连续天数、热力图计算（纯函数）
│   ├── NotesFormat.kt       # 引用格式、复制文本、Markdown 导出
│   └── Reference.kt
├── reminder/                # 每日提醒：调度、广播接收器、通知
└── ui/
    ├── theme/               # 暖纸色 + 松绿配色、衬线标题
    ├── components/          # 笔记编辑弹层、经文摘录
    └── feature/read|notes|review|settings
```

## 下载

GitHub Releases：<https://github.com/qwbzjy/bible_reading/releases>（`bible-reading-v1.0.0.apk`，Android 8.0+）

## 构建与安装

```bash
# 构建调试包（首次构建需联网下载依赖）
./gradlew :app:assembleDebug

# 安装到你连接的手机（开启 USB 调试）
adb install -r app/build/outputs/apk/debug/app-debug.apk
# 或：等待设备连接后自动安装并启动
./tools/install_on_device.sh

# 单元测试
./gradlew :app:testDebugUnitTest
```

首次打开时会花几秒把内置经文导入本地数据库（加载页显示「正在整理经文…」），之后启动即为瞬时。

> 构建环境提示：若 `JAVA_HOME` 指向 JDK 8 会失败，请使用 JDK 17 或更高版本，例如
> `JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home ./gradlew :app:assembleDebug`

## 圣经数据

- 经文数据位于 `app/src/main/assets/bible.json`（约 8 MB）：
  - 1189 章、31,033 个对齐后的经节组（和合本 31,021 组 / KJV 31,031 组）
  - 结构：`{"chapters":[{"intro":"…","groups":[{"a":起始节,"b":结束节,"zh":"中文","en":"英文"}]}]}`
- 来源：
  - 中文：和合本（简体神版），eBible.org `cmn-cu89s_usfm.zip`（公有领域）
  - 英文：King James Version，`thiagobodruk/bible` `en_kjv.json`（公有领域）
- 对齐说明：和合本合并节（如 `20-21`）与 KJV 独有节（马太 18:11、约翰 5:4 等 12 处）按节号合并成同一组，保证中英对照不错位
- 重新生成数据：`python3 tools/generate_bible_data.py --src <原始文件目录>`（会同时重新生成 `BibleCatalog.kt`）

## 真机调试小工具

- 立即触发一次与每日提醒相同的通知（验证通知样式/权限）：
  `adb shell am start -n com.wenbo.biblereading/.DebugActivity`
- 查看已排定的提醒：`adb shell dumpsys alarm | grep -A3 biblereading`

## 测试

`./gradlew :app:testDebugUnitTest` 覆盖：

- 统计计算：按日计数、连续天数（含今日未读、断层）、热力图网格/月份标签
- 章节导航：跨书卷的上一章/下一章、全局序号互转、正典总数 1189
- 引用与笔记：单节/多节/整章引用、复制文本按语言模式、Markdown 导出
- 提醒：下次触发时刻计算（当天已过点则顺延到明天）
- 分享文本：单节/多节/整章感悟的格式

共 27 个单元测试，`./gradlew :app:testDebugUnitTest` 全部通过。
