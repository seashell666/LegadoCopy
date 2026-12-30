# 抄书证道

> 给 Legado Vox 阅读器加一种「慢慢抄书」的读法。

![抄书证道 · 五色色彩系统：余烬·深赤 / 荔枝雾粉 / 葡萄紫 / 中国红 / 松烟·墨](assets/palette-card-v2.jpg)

**抄书证道** 是一个挂在 Legado Vox 上的抄写模块：不改阅读器本身。在阅读页按一次「电源键 + 音量减」，原文下方就会出现输入行，你可以照着书一字一字抄下去。抄对、抄错、下一个该抄哪个字，用五种颜色安静地提示，不用来回对答案。

当前版本 **v0.10.1**（[下载 APK](https://github.com/seashell666/LegadoCopy/releases/tag/v0.10.1) · [更新日志](CHANGELOG.md)），已在小米 11（MIUI 14）+ Legado Vox 1.4.0 上验证。

## 五色一眼看懂

| 颜色 | 用在哪里 | 给人的感觉 |
|---|---|---|
| **余烬·深赤** `#B3342A` | 抄对的字、还没抄的原文 | 炉火余温，暖而不刺眼；比刺眼的正红更适合久看 |
| **荔枝雾粉** `#F8E3E6` | 抄写时的整张纸面 | 荔枝壳内侧的雾粉，轻、软、不抢字 |
| **葡萄紫** `#6F2DA8` | 下一个要抄的原文单字（一次只亮一个） | 熟葡萄的甜润与韵味，像个安静的提示 |
| **中国红** `#E60012` | 光标：字行里一根会呼吸的细线，约 2 秒一次 | 只有一点点红，提神但不喧宾夺主 |
| **松烟·墨** `#4B4545` | 抄错的字，以及它正上方对应的那个原文 | 旧书原墨，安静接住写错的字，不责备 |

## 怎么开始

1. **准备**：一台已 Root、装好 Vector 框架和 Legado Vox（目前验证到 1.4.0）的小米手机。
2. **安装并启用**：安装「抄书证道」，在 Vector 里启用它，作用域选「使用模块建议的范围」（包含阅读器和系统侧，组合键与状态栏才能生效）。应用后按提示软重启或重启一次，让模块生效。
3. **进入抄书**：打开 Legado Vox 里的任意一本书，在阅读页同时按「电源键 + 音量减」。原文下方出现输入位就是进入了抄书；再按一次同一组合键退出。其他页面按这个组合键仍然是系统截屏。
4. **开始抄**：在输入行里照着原文打字。按键盘上的「继续」或回车可以手动进入下一行；字打满一行也会自动换行。

## 抄写的时候，你会看到什么

- **抄对的字**会变成余烬·深赤；这一格抄对后，它上面的原文会收起来，把注意力留给还没抄的部分。
- **下一个要抄的原文单字**会亮成葡萄紫。每打完一个字，它跟着光标往前挪一格。
- **抄错的时候**，抄错的字会变回旧书原墨色，它正上方对应的原文也一起回墨，提醒你这里还没对上；把错字改对后，抄对的字会回到余烬·深赤，上面的原文也会收起。
- **光标**是一根中国红细线，约 2 秒呼吸一次。点输入行里的任意位置，可以把光标放到想要补字、改字的那一格。
- 段落开头的缩进会自动跳过；字与字之间的空格需要自己打；行尾多打的空白可以忽略。
- 键盘弹起时，页面会自动按剩下的可见空间分页；收起键盘就能看到整页。

## 你可能还想知道

- **右上角的【清空】是什么？** 它很淡，进入抄书后显示 7.7 秒，再用 0.3 秒淡掉。想清空时在这段时间点它并确认；重新进入抄书它会再出现一次。
- **顶部状态栏怎么不见了？** 进入抄书时，左边的时间和右边的图标都会清空，退出就恢复；不抄书的时候，21:00–次日 05:00 只隐藏左边时钟，右边图标照常显示，其余时间正常显示。
- **退出会丢进度吗？** 不会。抄写进度按书保存在本机，不修改原书文件，也不上传云端；下次进入会回到上次的位置。
- **熄屏或切到别的 App 会退出吗？** 不会。熄屏、弹窗、切应用都不影响抄书，只有再按一次「电源键 + 音量减」才退出，并回到原来的阅读位置。
- **按返回键会退出抄书吗？** 不会，返回键只收起键盘。
- **我的手机能用吗？** 目前只在小米 11（MIUI 14）+ Legado Vox 1.4.0 上完整验证；其他机型或 ROM 可能还需要适配。

## 想看更细的技术记录？

下面保留了从第一轮到第十九轮的完整交接档案：需求口径、构建与安装命令、Hook 映射、真机验证、每次改动的来龙去脉。上面的内容只是把结论翻译成了日常话，技术细节没有删，都在后半部分。

---

# 抄书证道（原 Legado 抄书）· 项目交接说明

最后更新：2026-12-31 05:50（第十九轮：五色色彩系统定稿 + 原文同槽回墨修复，v0.10.1）
当前状态：**v0.10.1 已真机验证（Legado Vox 1.4.0）**：五色定稿为余烬·深赤 `#B3342A`（原文/抄对）、荔枝雾粉 `#F8E3E6`（底纸）、葡萄紫 `#6F2DA8`（下一个待抄原文单字）、中国红 `#E60012`（呼吸光标，仅一根细线）、松烟·墨 `#4B4545`（抄错字及阅读器原墨）；抄错时抄错字与同槽原文一起回到阅读器原墨，下一个待抄字仍葡萄紫；README 顶部加入 2560×1600 五色色卡 `assets\palette-card-v2.jpg`。详见第 31 节与 `docs\验证报告-第十九轮-20261231.md`（证据 238–246）。
前一版：v0.9.1（2026-12-31）【清空】右上角小胶囊、初始 alpha 0.5、保持 7.7 秒后 0.3 秒快淡，见第 29 节；v0.10.0（2026-12-31）四款火焰红四选一定稿余烬·深赤并删预览切换，见第 30 节。
历史状态：v0.1.1（2026-12-22）Vector 推荐作用域 / 背景 `#FFC3C2` / 对齐 / 组合态退格等修复，v0.1.2 修复输入超格丢字、暂停不再退出、退出/再进入回到上次抄写位置；对应记录见第 12–14 节与前三轮报告（均针对 Legado Vox 1.2.0 / 10023）。

---

## 0. 一句话概括

为小米 11 上的 Legado Vox 做的一个**独立 Vector/Xposed 模块**（不改 Legado 本体）：
在阅读页按「电源键 + 音量减」把截屏手势替换为「抄书模式」，逐行对照原文手写输入：抄对的字与未抄原文用余烬·深赤 `#B3342A`，下一个待抄的原文单字亮为葡萄紫 `#6F2DA8`，抄错字与同槽原文一起回到阅读器原墨；底纸荔枝雾粉 `#F8E3E6`，光标是一根 2 秒呼吸的中国红 `#E60012` 细线；自动/手动换行、点击任意字位定位光标、键盘可见分页，抄写内容本地长期保存；再按一次组合键退出并回到原阅读位置。

---

## 1. 需求口径（不可动摇的约束，改之前先确认）

1. **形态**：必须是外挂模块（Vector/Xposed），**不得**修改、重打包、替换 Legado APK。
2. **保留 Root + Vector**：原作者会持续更新 Legado，抄书功能不一定被上游采纳；每有新版本靠模块适配层跟进，所以框架形态必须保留。
3. **开源源码的作用有限**：`https://github.com/Autsunset/legado-vox` 只作为阅读器行为蓝图（页面发布、排版、菜单、翻页、章节流转）参考，**不能**用来编译"改版 Legado"，也不能直接按源码类名 Hook（真机 APK 被 R8 混淆）。
4. **触发键**：仅「电源键 + 音量减」。只在书籍阅读页接管；其他页面保持系统截屏原行为。
5. **进入抄书后**：点中央**不能**弹出上下菜单栏；只能再用同一组合键退出。返回键只收键盘，不退出抄书。
6. **排版规则**：原文每行下面插入一行空白输入行 → 页数变多可以接受（翻倍也行）；退出抄书后回到原阅读位置。
7. **原文视觉**（v0.10.1 起）：未抄原文为余烬·深赤 `#B3342A`；活动行下一个待抄原文单字为葡萄紫 `#6F2DA8`；抄错槽位的原文单字回到阅读器原墨（与抄错字同色）；抄对后原文消失。
8. **校验与颜色**（v0.10.1 现行）：只有「普通文字 / 数字 / 中文逗号句号 / 英文逗号句号」严格校验；其他标点（感叹号、引号、省略号等）输错不算错。**抄写正确的字 = 余烬·深赤 `#B3342A`；抄错的字 = 阅读器原墨色（实测主色 `#4B4545`）**；抄错时同槽原文也回原墨；光标为中国红 `#E60012`；抄书底纸为荔枝雾粉 `#F8E3E6`。历史配色见第 16–30 节。
9. **换行**：新行填满即自动前进（即使有错）；未填满可手动回车；回退旧行修改时**禁止**因满格立刻跳走，改对后才自动前进，手动回车始终可用。
10. **段首缩进自动跳过**；字与字之间的空格必须自己打；行尾空白可忽略。
11. **存储**：抄写内容长期保存在本机，按书籍隔离；不改原书文件、不做云同步。
12. **不考虑夜间模式**（用户明确说不用）。

---

## 2. 资产清单

根目录：`C:\Users\Administrator\Doubao\chats\2026-12-22\new-chat-1\`

| 资产 | 路径 | 说明 |
|---|---|---|
| 交接目录 | `copy-mode\handoff\` | 本次整理，含本文件、映射表、源码副本、证据截图 |
| 模块源码（工作版） | `copy-mode\module\` | Gradle 工程，可直接构建 |
| **release APK** | `copy-mode\module\app\build\outputs\apk\release\app-release.apk` | 干净版，调试入口已移除，手机上装的就是它 |
| 真机 APK | `copy-mode\probe\legadovox.apk` | 手机实际安装的 Legado Vox 1.2.0 |
| 完整反编译 | `copy-mode\probe\actual-full` | 含反编译器自动字段别名，**不能**直接用于运行时 |
| **原始名反编译** | `copy-mode\probe\actual-raw` | 运行时字段名唯一可信来源 |
| 系统类反编译 | `copy-mode\probe\KeyCombinationManager.java`、`PhoneWindowManager.java` | 组合键与截屏链路 |
| 系统服务 jar | `copy-mode\probe\services.jar` | 抽自手机 |
| Legado 源码 | `legado-vox\repo`（分支 `copy-mode-source`，基于 tag `1.2.0`） | 只读参考，未改主分支 |
| WebDAV 备份 | `legado-vox\webdav_backup\backup2026-*.zip` | 三份配置备份（已交付过） |
| 手机配置备份 | `legado-vox\phone_backup\` | settings.preferences_pb、readConfig.json 等 |
| 真机截图 | `copy-mode\*.png`（约 100 张） | 原始过程截图；关键 27 张已归档到 `handoff\evidence\` |

---

## 3. 运行时架构（三层）

```
系统进程 (android / system_server)
  └─ SystemScreenshotHook：拦截 power+vol-down 组合 → 消费按键、掐掉截屏
        │ 广播 TOGGLE
        ▼
Legado 进程 (io.github.autsunset.legadovox)
  ├─ ReaderHook：阅读器 attach/dispose、页面窗口发布、菜单屏蔽、按键转发
  │     │
  │     ▼
  └─ CopyOverlay：全屏覆盖层，重绘原文 + 插入输入行 + 校验 + 分页 + 存储
        │
        ▼
     CopyStore：/data/data/<pkg>/files/legado_copy/<sha256(bookUrl)>.json
```

反向状态回传：ReaderHook 每 5 秒（及 attach/detach/resume/pause 时）发 `READER_STATE` 广播，系统侧据此判断"当前是否在阅读页"，从而决定接管还是放行截屏。超过 15 秒没收到状态即视为失效，避免 App 崩溃后快捷键永久被劫持。

### 代码文件

| 文件 | 职责 |
|---|---|
| `CopyModule.java` | Xposed 入口，按包名分发：`android` → 系统 Hook，目标包 → 阅读 Hook |
| `SystemScreenshotHook.java` | 组合键状态机、截屏取消、前台校验、状态接收 |
| `ReaderHook.java` | 混淆版阅读器 Hook、覆盖层挂载、菜单屏蔽、按键拦截 |
| `CopyOverlay.java` | 覆盖层本体：分行、分页、绘制、输入连接、校验、回退状态（最大文件，约 38KB） |
| `CopyStore.java` | 按书隔离的 JSON 持久化 |

---

## 4. 关键运行事实

### 4.1 混淆映射
见 `MAPPING.md`（同目录）。**改 Hook 前必读**，尤其别用反编译器的 `f9171i` 之类别名。

### 4.2 分行算法
不按字形顶端分行，而是按 `baselinePx` 聚组，行距取相邻基线差。早期按顶端分会把同一视觉行的中文/数字/标点拆开叠字——这个坑已经踩过。

### 4.3 分页
- 覆盖层用**不透明底色**重绘正文区域（半透明会让底层 Compose 阅读页透上来造成局部叠字），但保留原章节标题栏。
- 键盘高度纳入分页高度：实测豆包输入法 `984px`，同一内容产生 4–5 个键盘可见子页。
- 抄书分页独立于原书分页；最后一页再前进才触发原阅读器翻页（`bx.sb.h`）。

### 4.4 输入法事实（豆包输入法 `com.bytedance.android.doubaoime/.ImeService`）
- 中文候选上屏 = `commitText`，不会误触发自动换行。
- 「继续」键 = `IME_ACTION_NEXT`，可作手动下一行。
- 删除键 = `KEYCODE_DEL`，行首删除回退上一行。
- 拼音组合状态下点「确定」会上屏**原始拼音文本**（如 `q`）——这是输入法自身行为，不是模块 bug；该文本会按错字标红。
- **ADB `input text` 注入中文不可靠**，会绕过输入法组合过程。中文验证必须点屏幕键盘。

### 4.5 存储格式
```json
{"version":1,"lastLineKey":"6:1098:34d5fc5b",
 "entries":[{"key":"6:140:f90fbf6","text":"降，地里还吭哧吭"}]}
```
`key = chapterIndex:chapterPosition:hex(source.hashCode())`，所以同一行在不同分页下仍能对上；`lastLineKey` 用于重进时恢复活动行。

---

## 5. 构建

```powershell
$env:JAVA_HOME='C:\windows软件编译\jdk17'
$env:ANDROID_HOME='C:\windows软件编译\android-sdk'
$env:ANDROID_SDK_ROOT='C:\windows软件编译\android-sdk'
& 'C:\Users\Administrator\.gradle\wrapper\dists\gradle-8.7-bin\bhs2wmbdwecv87pi65oeuq5iu\gradle-8.7\bin\gradle.bat' `
  -p 'C:\Users\Administrator\Doubao\chats\2026-12-22\new-chat-1\copy-mode\module' clean assembleRelease
```

- AGP 8.1.4 / Gradle 8.7 / compileSdk 34 / minSdk 26 / 纯 Java、无 AndroidX 运行依赖。
- 官方 Xposed API 下载 404，项目内自带 compileOnly 桩 `app\libs\xposed-api-stub.jar`（不进运行时）。
- 构建日志里 `android.jar` 路径乱码告警是 GBK 控制台显示问题，不影响产物。

---

## 6. 安装 / 生效 / 验证

### 6.1 安装（MIUI 上普通 `adb install` 会被取消，必须走 Root）
```powershell
$adb='F:\D\10-工具\platform-tools\adb.exe'
# Legado抄书 v0.1.2（0.1.0/0.1.1 为旧版；0.1.2 修复输入溢出丢字、暂停误退出、退出/再进入不回上次位置）
$apk='C:\Users\Administrator\Doubao\chats\2026-12-22\new-chat-1\copy-mode\handoff\LegadoCopy-0.1.2-release.apk'
# release sha256 = 8edc39278f11dff739e9c1bbb0246f568211617c7935b496f67e6758d1bdc95f（35387 字节，versionName 0.1.2 / versionCode 3）
# 旧 0.1.1 sha256 = cb2a9c9195e9958510ff8ae44065cab27ae4a93ab5893564571d38e13d717321
# 旧 0.1.0 sha256 = e7d736bab777dbba2c44950dde855917506b3bde0f99521aedaf8c617dc74f2b（勿再安装）
# Git Bash 下 push 远程路径要防路径转换：MSYS_NO_PATHCONV=1
MSYS_NO_PATHCONV=1 & $adb -s 32ae2fcf push $apk /data/local/tmp/legado-copy.apk
& $adb -s 32ae2fcf shell su 0 -c "sha256sum /data/local/tmp/legado-copy.apk; pm install -r /data/local/tmp/legado-copy.apk"
& $adb -s 32ae2fcf shell su 0 -c "sha256sum `$(pm path com.seashell.legadocopy | sed s/package://)"
```
注意：`su -c "..."` 在本机 ADB 上会**卡住超时**，统一用 `su 0 -c "..."`。
⚠️ `/data/local/tmp/legado-copy.apk` 里曾遗留旧的不同 APK（`eae166f8…`）：直接 `pm install -r` 会装错包。**每次 push 后先 `sha256sum` 核对 `e7d736ba…`**，安装后再核对设备上的 `base.apk`。
⚠️ 全新安装后，模块在 Vector 里是 **disabled**，且作用域为空；需要按 6.2 手动启用并选作用域。

### 6.2 Vector 作用域（关键：只勾目标包**实测无效**）

Vector v2.2 (JingMatrix)，CLI：`/data/adb/modules/zygisk_vector/cli`（子命令以 `cli --help` 为准，本版本是 `modules ls` / `scope ls <模块包名>`，旧文档的 `scope list` 已不可用）。

必须同时勾选**三项**（实测只勾「阅读 Vox」重启后组合键仍是 MIUI 系统截屏，见证据 39/46）：
- `io.github.autsunset.legadovox` / `0` —— 阅读器覆盖层
- `android` / `0` —— 系统进程，负责组合键接管
- `system` / `0` —— System Framework（`system_server`，description 显示“所有用户共用的同一个进程”）；只配 `android/0` 时系统 Hook 不加载，补上 `system/0` 才成功

**管理器 UI 实际操作（新机/换机照这个做）：**
1. 模块列表 → 搜 `Legado` → 点「Legado抄书」→ 右上角**开关打开**（全新安装默认是 disabled）。
2. 进入作用域页 → 点搜索框输入 `legado` → 勾选「阅读 Vox」。
3. 点顶部**筛选**图标（漏斗）→ 点亮「系统应用」筛选项（**默认是关的，不开看不到系统条目，搜索也不出现**）。
4. 关闭筛选面板/收起键盘（**键盘会盖住底部「应用」栏，必须先按返回收起键盘**）：
   - 搜索 `android` 勾选「Android 系统」；搜索 `system` 或清空搜索在列表里勾选「System Framework」。
   - 勾选后条目会置顶，便于核对三项都在。
5. 底部待应用栏显示“将新增 N 项…”→ 点**应用** → toast“作用域已应用。”。
6. 涉及 `android`/`system` 时 Vector 会弹窗“系统框架尚未应用此更改”，选**软重启**（或手动重启手机）。只改阅读 APP 作用域不需要重启，force-stop 目标 APP 后重开即可。

CLI 核对/等效操作：
```powershell
su 0 -c "/data/adb/modules/zygisk_vector/cli modules ls"                     # 看 STATUS 是否 enabled
su 0 -c "/data/adb/modules/zygisk_vector/cli scope --json ls com.seashell.legadocopy"   # 应返回 3 项
```
改完系统侧作用域后必须软重启/重启手机（system_server 只在启动时加载一次模块）。

### 6.2.1 模块在 Vector 里是否可见（自检口径）

模块是标准 Xposed 模块，元数据齐全，Vector 管理器会把它列进模块列表，作用域页也能按应用名搜到 Legado：

- `AndroidManifest.xml` 里 `<meta-data android:name="xposedmodule" android:value="true"/>` + `xposeddescription` + `xposedminversion=82`
- `assets/xposed_init` 内容为 `com.seashell.legadocopy.CopyModule`
- 应用名「Legado抄书」，包名 `com.seashell.legadocopy`
- 实测（证据 28–34）：模块列表可见；全新安装后显示为停用（“1 个模块中有 0 个已启用”），打开详情页右上角开关后 `cli modules ls` 变 `enabled`；搜索 `legado` 在作用域页可找到「阅读 Vox」。
- ⚠️ 装好模块后**先开模块开关**，再去作用域勾选；只开模块不选作用域不会生效。

判断"是否真的被 Vector 识别并生效"，不要看管理器里的开关颜色，看日志：
```powershell
& $adb -s 32ae2fcf logcat -d -s LegadoCopy:I
```
出现 `reader hooks installed for obfuscated 1.2.0` 就说明模块已被注入 Legado 进程；出现 `reader attached, pageWindow=true` 说明阅读页 Hook 挂上了。若一条都没有，就是模块没被加载（作用域没勾、没重启、或 Zygisk 未启用），与代码无关。

### 6.3 验证命令
```powershell
# 模拟组合键（原生，非 sendevent，可靠）
& $adb -s 32ae2fcf shell input keycombination -t 100 26 25

# 看日志
& $adb -s 32ae2fcf logcat -d -s LegadoCopy:I

# 确认没产生系统截图
& $adb -s 32ae2fcf shell "ls -lt /sdcard/DCIM/Screenshots | head -4"
```
正常日志序列：`reader attached, pageWindow=true` → `system reader active=true` → `copy combination detected` → `copy mode entered` → `keyboard height=984, subPages=N`；退出时 `copy mode exited`。

---

## 7. 已验证（有真机截图证据，见 `evidence\`）

| # | 能力 | 证据 |
|---|---|---|
| 1 | 重启手机后模块自动加载（系统 Hook + 阅读 Hook 均生效） | 01/02/03 |
| 2 | 组合键进入抄书，且截图目录无新增、无截屏预览 | 03/20 |
| 3 | release 版错误字符中国红 | 04、13 |
| 4 | 组合键退出，恢复普通阅读页 | 05 |
| 5 | 退出后点中央可正常唤出上下菜单 | 06 |
| 6 | 抄书模式中央点击不弹菜单 | 21 |
| 7 | 进出抄书前后阅读位置一致 | 09/10 |
| 8 | 跨章：第 7 章自动进入第 8 章，覆盖层继续工作 | 11 |
| 9 | 抄书子页末再前进触发原阅读器翻页 | 12 |
| 10 | 整行正确自动下一行 | 14 |
| 11 | 未填满可手动回车下一行 | 15、22 |
| 12 | 回退旧行进入 review 状态不跳走，改对后自动前进 | 16/17 |
| 13 | 满格但有错仍自动前进 | 19 |
| 14 | 其他标点（感叹号/引号）容错不标红 | 18 |
| 15 | 行首删除回退上一行 | 23 |
| 16 | 中文候选上屏并逐字格标红 | 24 |
| 17 | 不透明底色消除叠字 | 25 |
| 18 | 强制停止后重进，已抄内容复现 | 26 |
| 19 | 段首缩进自动跳过 | 27 |
| 20 | 两本书各自独立 JSON，互不污染 | 08 |
| 21 | release 版调试广播已失效（`am broadcast ... QA_INPUT` 无写入） | 07 |
| 22 | 阅读页外组合键仍正常截屏（桌面实测生成截图） | 已实测，未单独归档 |
| 23 | Vector 模块列表可见「Legado抄书 0.1.0」 | 28 |
| 24 | 作用域页搜索 `legado` 可找到「阅读 Vox」，勾选+应用后 CLI 立即生效 | 30/31/35 |
| 25 | 全新安装后模块默认停用、作用域为空；手动开开关后启用 | 32/33/34 |
| 26 | **只勾阅读 APP：重启后组合键仍是 MIUI 系统截屏（无效）** | 39/46 |
| 27 | 作用域页「系统应用」筛选默认关；开启后可见并勾选 Android 系统 / System Framework | 36/37/43/44 |
| 28 | 三作用域应用后弹出“系统框架尚未应用此更改→软重启”提示 | 38 |
| 29 | 三作用域+重启后：重启后首次进入阅读页即可组合键进抄书、不产生系统截图 | 40/45/48 |
| 30 | 卸载→重装 release→启用→选作用域→应用→重启 全流程可复现，抄写进度保留 | 45/47 |
| 31 | 抄书模式返回键只收键盘，点输入行键盘展开并恢复分页 | 41/42 |
| 32 | 4 本书各自独立 JSON；连续 56 次翻页无崩溃 | 48 + 本轮日志 |

---

## 8. 未完成 / 待验证（下一轮重点）

1. **章节加载失败、网络错误**：接管轮开启飞行模式并关闭 Wi-Fi/数据（`Active default network: none`）后，跳第 1669/1670 章仍能加载（该书章节已本地缓存），**未能构造失败场景**。代码走查：空页不会生成抄写行，但不透明覆盖层会盖住底层错误页（显示空白），未实机验证。
2. **输入法切换（双拼↔26 键）**中途重排未测；键盘收起/展开本轮已实测通过（证据 41/42）。
3. **跨章边界**只验证了 7→8；本轮验证连续 56 次翻页不崩，但未再次到章末（第 8 章较长），“章末不足一页的短章”仍未测。
4. **新手机 / 新 ROM**：本轮只在同一台 MIUI M2011K2C 上模拟了“卸载→重装→选作用域→重启”（通过），**未在第二台真机 / 非 MIUI ROM 上实测**；系统侧依赖 `PhoneWindowManager#interceptScreenshotChord`、`KeyCombinationManager#interceptKey/isKeyConsumed/isPowerKeyIntercepted/getKeyInterceptTimeout`，换 ROM 需重核。
5. **Legado 升级**：任何新 versionCode 都必须重新对 `actual-raw` 核对混淆映射，模块不会自动兼容。
6. **多书隔离**：已扩到设备上全部 4 本（4 个 hash JSON），未做 5 本以上。
7. 无设置界面：透明度、错误色、存储位置都是代码常量。

---

## 9. 已知坑（省时间用）

1. **别用反编译器的自动字段别名**（`f9171i` 等），运行时一定 `ClassNotFoundException`/`NoSuchField`。以 `actual-raw` 为准。
2. **GitHub 源码类名与真机 APK 不一致**（源码 `ReadBookController` 等在 release 里不存在）。按源码类名写 Hook 必失败。
3. **MIUI 普通 `adb install` 会被静默取消**，看到 "取消" 不是构建失败，换 Root `pm install`。
4. **`su -c` 会卡住 ADB 超时**，用 `su 0 -c`。
5. **手机自动息屏会打断长测试**：ExtremePowerSaver 里"7 分 27 秒无触屏自动息屏"曾导致连续回车测试中断、误判为崩溃。测长链路前先设常亮或临时关掉。
6. **`uiautomator dump` 的 bounds 与视觉位置可能不符**（书架书本节点坐标曾误导点击），以截图为准，必要时按 `content-desc` 定位。
7. **半透明覆盖层会透出底层 Compose 文字**造成"叠字"，必须不透明重绘正文。
8. **ADB 注入中文不可靠**，别用它证明中文功能。
9. `GET /sdcard` 用 `su 0 -c "cat ..."` 读应用私有目录时，部分文件受 SELinux 限制会 `Permission denied`，先 `cp` 到 `/sdcard` 再拉。
10. 调试期曾用 `BuildConfig.DEBUG` 门控的 `QA_INPUT` 广播驱动测试输入；**release 已彻底移除**，不要为了"方便测试"再加回——加回就等于开了外部写入后门。
11. `/data/local/tmp/legado-copy.apk` 可能留有旧包（接管轮发现 `eae166f8…`）：push 后必须 `sha256sum` 必须是 `e7d736ba…` 再装；Git Bash 下 `adb push` 远程路径要用 `MSYS_NO_PATHCONV=1`，否则路径会被转成 Windows 路径导致上传失败。
12. 全新安装的模块在 Vector 里默认 **disabled**；且作用域页的**系统应用筛选默认关闭**，不开就找不到 Android 系统 / System Framework。一页流程：开模块开关 → 筛选开“系统应用” → 搜 legado/android/system 勾三项 → 收键盘 → 点“应用” → 软重启。
13. 作用域页的「应用」按钮在软键盘弹出时会被盖住（`uiautomator dump` 仍能 dump 到节点但点在键盘上无效）；先 `keyevent 4` 收键盘再点，点击坐标用 dump 的 bounds（真机 1080×2400）。
14. 修改 `android` / `system` 作用域后管理器会弹“系统框架尚未应用此更改”，必须点“软重启”或手动重启；只改阅读 APP 作用域时 force-stop 目标 APP 重开即可生效。
15. 手机 logcat 环形缓冲很小，`LegadoCopy` 长测试日志几分钟就被冲掉；每步验证后立刻 `logcat -d -s LegadoCopy:I` 落盘。`uiautomator dump` 的 bounds 是唯一可靠点击坐标，截图会被缩放，目测坐标会点偏。

---

## 10. 换新手机 / 新版本 Legado 的迁移清单

1. 新机装 Magisk + Vector（v2.2 或更新），确认 Zygisk 开启。
2. 核对并安装本模块 release APK：`sha256` 必须为 `e7d736ba…`（见 6.1），用 Root `pm install -r`（MIUI 普通 `adb install` 会被取消）。
3. 打开 Vector 管理器 → 模块 → 搜 `Legado` → 点「Legado抄书」→ **打开右上角开关**（全新安装默认停用）。
4. 同页作用域：搜 `legado` 勾「阅读 Vox」；点顶部**筛选**打开「系统应用」；再搜 `android` 勾「Android 系统」、搜 `system`（或列表里）勾「System Framework」；收键盘 → 点底部「应用」→ 出现软重启提示时点**软重启**（或手动重启手机）。三项缺一不可——实测只勾阅读 Vox 会变回系统截屏（证据 39/46）。
5. 拉新机上的 Legado APK → 重新反编译（原始名）→ 与 `MAPPING.md` 逐项核对；类名/字段/方法签名任一变化都要更新 `ReaderHook` 常量与 `CopyOverlay` 字段读取。
6. 系统侧：确认 `PhoneWindowManager` 与 `KeyCombinationManager` 上述方法仍存在；不存在则按新 ROM 的截屏链路另找 Hook 点（先 `logcat -s LegadoCopy` 看 `screenshot chord type=..., source=...` 是否被调用）。
7. 重启后跑第 6.3 节验证序列（应看到 `reader hooks installed` → `reader attached` → `system reader active=true` → `copy combination detected` → `copy mode entered`，且截屏目录无新增），再按第 7 节清单回归。
8. 抄写数据不随模块迁移：需要保留就把旧机 `/data/data/io.github.autsunset.legadovox/files/legado_copy/*.json` 拷到新机同路径（属主 `u0_aXXX` 要改成新机的 uid）。

---

## 11. 下一轮建议（按性价比排序）

1. 补异常场景：章节加载失败页、断网、键盘收起再展开 —— 这三项最容易造成"抄到假内容"或"界面卡住"。
2. 加一个极简设置入口（长按标题栏或模块内 Activity），把透明度、错误色、字号暴露出来，不用每次改代码重编。
3. 抄写内容导出（导出成 txt 分享），当前只能 root 拷 JSON。
4. 多书批量审计脚本，顺带做成"抄写进度统计"。
5. 上游跟进：等 Legado 出新版时按第 10 节流程做一次适配，把映射表版本化（`MAPPING-1.2.0.md`）。

---

## 12. 接管轮补测摘要（2026-12-22 19:08–19:35）

详细过程、日志与结论见同目录 **`验证报告-接管轮-20261222.md`**，截图/文本证据为 `evidence\28`–`48`。

一句话：**Vector 能看到模块（新装默认停用，需开开关）；作用域页能搜到并勾选「阅读 Vox」；只选阅读 APP 应用后无效（仍是系统截屏）；正确做法是「阅读 Vox + Android 系统 + System Framework」三项 → 应用 → 软重启/重启；这样在重启后实测有效期，且卸载重装模拟新机流程同样成立。**

仍未实测：另一台新手机 / 非 MIUI ROM、新版本 Legado、断网/章节加载失败页（书籍全缓存造不出失败）、5 本以上多书。

---

## 13. 第二轮修复与复测摘要（2026-12-22 20:00–20:30，v0.1.1）

完整记录见同目录 **`验证报告-第二轮-20261222.md`**，证据 `evidence\49`–`66`。

### 13.1 修了什么
1. **Vector 推荐作用域**：`AndroidManifest.xml` 增 `xposedscope` 元数据，新增 `res/values/arrays.xml`（`io.github.autsunset.legadovox`、`android`、`system`）。全新安装后在模块详情页搜索栏右侧「选择」菜单出现 **「使用模块建议的范围」**，点一下自动勾选三项（带「此模块请求的应用」标记）→ 应用 → 软重启即可，不用再手动开「系统应用」筛选逐个找。实测 `scope --json ls` 得三项（证据 49–53）。
2. **抄书背景变深**：旧代码把 `0x27FF8888` 的 alpha 丢掉、直接画 `#FF8888`；改为 `PixelCopy` 采真实窗口像素（失败回退 `compositeOverBase(base)`），实测背景 `#FFC3C2` 与正常阅读一致（证据 54/55）。
3. **输入字对齐**：输入字改用原文同一原点 `glyph.left + glyph.glyphOffsetX`，不再按墨迹宽度居中；像素列实测与原文字列对齐（证据 63）。
4. **拼音组合态退格 bug**：旧逻辑 `selectionStart==0` 就 `previousLine()`，导致拼音输入中按退格跳行/翻页；现跟踪 `setComposingText/Region/finishComposingText/commitText`，组合态退格只删拼音，文本为空且非组合态才回退上一行（证据 56/57）。
5. **首页第一行退格误翻原书页 bug**：首页第一行空行退格现只记日志 `already at first copy line`，不再 `turnOriginal(false)` 翻回原书上一页；翻页仍走音量键/滑动（证据 58）。
6. **版本**：`versionName 0.1.1` / `versionCode 2`，APK 33563 字节，sha256 `cb2a9c91…`。

### 13.2 透明度 / 输入行为复测结论
- **原文透明度 80% 生效**：正常阅读原文 `#4D3B3B` → 抄书模式原文 `#715656`（=0.8×原文 + 0.2×背景 `#FFC3C2`）。
- **新输入字**：非错字（正确/容错标点）像素 `#4D3B3B`，保持原阅读器颜色与不透明度；错字 `#E60012` 中国红。
- **输入后行为**：满格（含错）自动前进 ✓；未满格「继续」手动换行 ✓；回退旧行满格有错不跳走 ✓；回退旧行改对后自动前进 ✓；拼音候选上屏（说/话）✓；错字红/容错标点不红 ✓；退出组合键恢复阅读页且无新增截图 ✓（证据 59–65）。

### 13.3 新装到可用的最短路径（v0.1.1）
1. Root 安装 `LegadoCopy-0.1.1-release.apk`（核对 sha256 `cb2a9c91…`）。
2. Vector 管理器 → 模块页（「未运行」分组）→ 点「Legado抄书 0.1.1」→ 右上角开关打开。
3. 模块详情页 → 搜索栏右侧「选择」（多选带勾图标）→ 点 **「使用模块建议的范围」** → 三项自动勾选 → 点底部「应用」→ 弹窗点「软重启」/等重启。
4. 开机后打开 Legado 阅读页 → 电源键+音量减进入抄书；再按退出。
5. 排障：`cli modules ls | grep legado` 应为 enabled；`cli scope --json ls com.seashell.legadocopy` 应含 android / io.github.autsunset.legadovox / system 三项；`logcat -d | grep LegadoCopy` 应见 `copy mode entered`、`sampled reader background=0xffffc3c2`。

---

## 14. 第三轮修复与复测摘要（2026-12-22 21:30–21:46，v0.1.2）

完整记录见同目录 **`验证报告-第三轮-20261222.md`**，证据 `evidence\67`–`75`。

### 14.1 修了什么
1. **输入超格丢字（Bug A）**：旧 `onEditorTextChanged` 在非组合态超格时 `truncateGraphemes` 截断后直接丢弃多余字符；豆包把“候选+标点”一次 `commitText`，超格部分就没了。现截到 `requiredCount()` 后把剩余部分存入 `pendingOverflow`，随自动前进 `advanceLine(carry)` 带到下一行，由 `applyCarry` 追加到新行 EditText 并重新校验/保存；手动换行/翻页/点选行先 `cancelPendingAdvance()` 清空，避免串行。实测 `commitText length=12` → `line overflow: kept=7, carry=5` → 下一行 `carry 5 chars to next line`（证据 70）；豆包 2 字行一次提交 4 字 → `kept=2, carry=2`（证据 67/68）。
2. **抄书模式易被退出（Bug B1）**：旧 `Activity.onPause` 直接 `closeOverlay()`，熄屏/系统弹窗/切应用/插电 UI 都会退出。现 `onPause` 只记 `foreground=false` + `overlay.onHostPause()` 存盘，不再关闭 overlay；`onResume` 调 `onHostResume()` 恢复键盘与重绘；只有电源+音量减组合键（或 Activity `onDestroy` → `detach` 兜底）才退出。实测熄屏再亮屏、切系统设置再返回、ADB/豆包输入法切换、`dumpsys battery set ac/usb` 插电模拟、Back 键后仍保持抄书模式（证据 69/74/75）。
3. **退出/再进入不是上次抄写位置（Bug B2）**：
   - active line 变化即更新并保存 `store.lastLineKey`；
   - 进入抄书时若当前页不含 `lastLineKey`，`ReaderHook.toggleCopyMode` 用 `jumpToPosition(chapter,pos)` 发 `bx.yx.L(bx.qj(chapter,pos,false))`（复用 Legado 自身 `tv.v1.V` 重建页面），等 `sb.h0` 发布含该行的新页再 `enterOverlay`，2 秒超时兜底；
   - 退出前 `closeOverlay` 调 `ensureReaderPage()`，阅读器不在 active line 所在页时同样跳回；
   - `onExternalWindow` 过滤不含 active line 的外部页，避免内部状态被带跑。
   实测退出后阅读器停在含当前抄写行的原书页（证据 71）；手动翻走两页（证据 72）后再按组合键：日志 `jumping reader to last position 7:1605` → `requested reader jump chapter=7, pos=1605` → `reader reached last copy page` → `copy mode entered`，直接回到上次抄写页且输入行/光标在位（证据 73）。
4. **版本**：`versionName 0.1.2` / `versionCode 3`，APK 35387 字节，sha256 `8edc3927…`。

### 14.2 证据索引（67–75）
- 67：豆包组合态候选“我们一起”待提交；68：提交后“我们”留本行、“一起”带到下一行输入行；69：豆包输入法下熄屏再亮屏仍保持；70：新 APK 一次提交 12 字符 → 本行 7 字 + 下一行 5 字带光标；71：退出后阅读器停在当前抄写行页；72：退出后翻到别的页；73：再次进入跳回上次抄写页；74：最新 APK 熄屏再亮屏仍保持；75：第三轮完整日志与清理说明。

### 14.3 本轮改动文件
- `CopyOverlay.java`（1225 行）：`pendingOverflow`、`advanceLine(String)`、`applyCarry`、`cancelPendingAdvance`、`setPageWindow(..., preferredKey)`、`onExternalWindow` 过滤、`onHostPause/onHostResume`、`ensureReaderPage`、静态 `pageHasLineKey/parseLineKey`。
- `ReaderHook.java`（359 行）：`onPause` 不再退出、`onResume/onDestroy`、`pendingEnterKey` 门控 `sb.h0`、`toggleCopyMode` 跳回上次位置、`enterOverlay`、`jumpToPosition`、`closeOverlay` 先 `ensureReaderPage`。
- `app/build.gradle`：versionCode 3 / versionName 0.1.2。
- 同步：`handoff/module-src/`、`handoff/LegadoCopy-0.1.2-release.apk`。

### 14.4 测试数据清理
- 测完已把设备 store 还原为 680 字节、11 条原有记录、`lastLineKey=7:1595:8dc7a684`（属主 `u0_a337`）；默认输入法还原豆包；`svc power stayon false`。


---

## 15. 第四轮：Legado Vox 1.4.0 适配 + 改名「抄书证道」+ 清空抄书记录（2026-12-30，v0.2.0）

完整记录见同目录 **`docs\验证报告-第四轮-20261230.md`**，证据 `evidence\76`–`96`（截图 76–95，日志 96）。

### 15.1 背景
Legado Vox 于 2026-12-27 自动升级到 **1.4.0 / versionCode 10028**，R8 重新混淆后 0.1.2 的 Hook 全部失效（会话类、UI 状态类、背景类、页面发布方法名都变了）。贝壳要求：模块应用名改「抄书证道」；修好 1.4.0 失效；在保持精简 UI 的前提下加「清空抄书记录」按钮，清空当前书并从这本书最前头重新开始抄。

### 15.2 1.4.0 Hook 改动（`ReaderHook.java` 整文件重写）
| 用途 | 0.1.2（1.2.0） | 0.2.0（1.4.0） |
|---|---|---|
| 阅读会话 / UI 状态 / 背景 | `bx.u00` / `bx.o00` / `bx.i00` | **`bx.a10`** / **`bx.v00`** / **`bx.p00`** |
| 页面发布 | `bx.sb.h0(mt.t)` | **`bx.sb.i0(mt.t)`**（先试 i0 再回退 h0） |
| 跳章节 | `bx.yx.L(bx.qj)` | **`bx.ay.L(bx.qj(chapterIndex, chapterPos, false))`** |
| 菜单屏蔽 | `bx.sb.a0()` | **`bx.ay.L(bx.gq)` 里吞 `bx.yp`（ToggleMenu）** |
| 整路由 dispose | `vy.x2.a` | **已删除**（1.4.0 该 lambda 是 MainActivity 无关逻辑） |
| attach / dispose / 翻页 / 书籍 | `bx.sa.invoke(i==2)` / `a2.u0.a(a==7)` / `bx.sb.h(cx.a, mt.r)` / `tv.v1.Y` | 相同，未变 |

- **占位页**：1.4.0 开书时会先发布 `mt.p.s == true` 的「加载数据中…」页。`isPlaceholderWindow()` 读 `win.b.s`（回退文案判定），发布 hook 与 attach 都不把占位页当正文。
- **进入状态机**：`pendingEnterAny`（还没有真实页就按组合键 → 等第一个真实页再进入，3 秒超时）、`pendingEnterKey`（当前页不含 `lastLineKey` → 跳章节等含该行的页，3.5 秒超时兜底）、`pendingEnterFirst`（清空后等书首页 `chapterIndex==0 && pageIndex==0` 的页）。

### 15.3 「清空抄书记录」按钮
- 抄书覆盖层右上角（状态栏下方，`TOP|END`）一个小胶囊按钮「清空抄书记录」，11sp、白底半透明圆角 + 细描边；`focusable=false` 不抢焦点不打断键盘；`onInterceptTouchEvent` 对它放行点击，其他区域照旧拦截。
- 点击弹 `AlertDialog`：标题「清空抄书记录」，正文「清空后，这本书将从第一页第一行重新开始抄。」，按钮「取消」/「清空并从头开始」。取消或返回：关闭弹窗、重拉键盘、无任何改动。
- 确认：`store.clear()`（清空 entries + lastLineKey）→ `store.saveNow()` → `ReaderHook.restartFromBookStart()`：`jumpToPosition(0, 0)`，等书首页真实页发布后重新 `enterOverlay`（500ms 快速路径 + 3 秒超时兜底）。
- `CopyStore.closed` 等原有逻辑不动，其他书互不影响。

### 15.4 改名与版本
- 应用名：`AndroidManifest.xml` `android:label` 与 `res/values/strings.xml` `app_name` → 「**抄书证道**」；包名 `com.seashell.legadocopy`、入口类 `CopyModule`、日志 TAG `LegadoCopy`、store 路径全部不变（Vector 作用域、已有抄写记录直接沿用）。
- `app/build.gradle`：`versionCode 4` / `versionName 0.2.0`。release APK 38651 字节，sha256 `de4a75cd37ad41638b3bf2589f07d84f4c84f52a1aa609d8898f3bb883bf9b55`（与手机 `base.apk` 哈希核对一致）；`aapt2 dump badging`：`versionCode='4' versionName='0.2.0' application-label:'抄书证道'`。
- 安装：仍然 `su 0 -c "pm install -r /data/local/tmp/x.apk"`（覆盖安装保留数据）；作用域不变（`io.github.autsunset.legadovox` + `android` + `system`），无需重新勾选。

### 15.5 真机验证（2026-12-30 15:01–15:18，全部在装好的 0.2.0 上）
1. 注入成功：`page window hook installed on bx.sb.i0`、`reader hooks installed for obfuscated 1.4.0`；书架/阅读页（第 8 章 接引法 0.4%）正常 —— 76/77。
2. 组合键进入抄书：覆盖层正常、无叠字、右上角出现清空按钮（证据 78）。
3. 输入 `ab` 错误字中国红（79）；填满 7 字自动下一行（80）；回车手动下一行；左滑抄书子页并在末页触发 `bx.sb.h` 原书翻页（84）。
4. 退出（85）→ 重启重进落回上次行（81）→ 退出后翻页再按组合键自动跳回（86，`reached last copy page`）。
5. 清空：点按钮 → 确认框（82）→ 取消无副作用（87）→ 确认 → `copy record cleared` → `jump chapter=0, pos=0` → `reached book start page` → 第 1 章首行重新抄（83）；store 变为 `0:0:69c1f42d` 空记录。
6. 新书《校园风流霸王》（无 store）加载中 0.35 秒按组合键：`waiting for real reader page` → 两次 `ignored placeholder reader page` → `reader page ready` → 进入抄书（91/92）；清空 → 到书首「封面」页（93/94/95）。
7. 《富爸爸穷爸爸》1.4.0 页面正常（88）；旧记录 `6:0:14081674`（1.2.0 时代 hash）与 1.4.0 排版 hash `d45c9f57` 不同：确认跳到了第 6 章章首（书内「第3章 第二课 为什么要教授财务知识」），3.5 秒超时后在当前页进入并自动把 `lastLineKey` 更新为新 hash（89）。属于跨版本旧记录 hash 失配，行为合理（落在正确章节，不需用户处理）。
8. 《玄鉴仙族》重新打开再按组合键直接进入，活动行「起，陆江仙隐隐约」（90）。

### 15.6 测试数据影响（如实记录）
- 清空测试把《玄鉴仙族》原有记录清空：原 `lastLineKey=7:1595:8dc7a684`、约 11 条 entries（都是 12 月 22 日测试键入的短串），**已不可恢复**；现从第 1 章重新开始（本轮后为 `0:96:aad8423b`）。
- 《富爸爸穷爸爸》`lastLineKey` 由旧 hash 更新为 `6:0:d45c9f57`（entries 仍为空）。
- 新增《校园风流霸王》store（清空后停在书首页「封面」，entries 为空）。其他 store 文件未动。

### 15.7 本轮改动文件与未验证项
- 改动：`ReaderHook.java`（重写，1.4.0）、`CopyOverlay.java`（清空按钮/确认框/触控放行）、`CopyStore.java`（`clear()`）、`AndroidManifest.xml`、`strings.xml`、`app/build.gradle`；已同步到 `repo\module\`。
- 未验证：点输入行选行（`selectInputAt`，旧功能未改动）；`bx.ay.L` 菜单屏蔽（hook 已装，未构造出触发场景）；`restartFromBookStart` 的 500ms「已在书首」快速分支（两次清空都走了 i0 发布路径，效果一致）；15:09 一次「书架点开书后 0.8 秒按组合键落回桌面」的未解释现象（进程存活、无 crash、`wm_pause_activity userLeaving=true`），本轮 3 次重测未复现，未改代码。
- 新增坑：1.4.0 开书先发占位页，必须判 `mt.p.s`；页面发布是 `bx.sb.i0` 不是 `h0`；`vy.x2` 不再是路由 dispose；`su 0 -c` 里嵌 `for` 循环引号在 PowerShell→adb 容易被吞，逐条命令读取更稳。

---

## 16. 第五轮：配色反转 + 点击定位 / 呼吸光标 + 行中补字修复 + 新图标（2026-12-30，v0.3.0）

完整记录见 **`docs\验证报告-第五轮-20261230.md`**，证据 `evidence\97`–`109`。

### 16.1 背景（贝壳三条反馈 + 图标敲定）
1. **颜色反了**：原以为是「写错变红」，实际进入抄写模式后**被抄的原文和写错的字都是红的**。贝壳要的口径正好相反：原文与抄对的都是中国红，抄错的变回黑色。
2. **少打一字就卡住**：漏打一个字后，后面的字即便打对也还是红色，非得把后面全删了才补得进去。要求能**在任意位置点一下就把光标放过去**随意增删；光标垂直中心要跟字行水平中心对齐（原来偏下）、要有一点厚度、要慢慢「呼吸心跳」般时隐时现（不尖锐不突兀、可爱），颜色改成中国红。
3. **卡死 bug + 系统异常**：输入到某处后退出软件做了别的事再回来，卡在该位置 —— 能删不能增、按空格无效，强关重进依旧；重启手机后模块直接无效只能截屏，且多数其他模块被自动关闭、Vector 两次重启才进得去，第三次软重启进去抄书证道仍不工作。
4. 图标经多轮候选后敲定「抄书证道图标楠木树脂1」（红金丝楠木底板 + 树脂封边 + 凤凰浮雕）。

### 16.2 配色反转（`CopyOverlay.java`）
| 元素 | 第四轮及以前 | v0.3.0 |
|---|---|---|
| 被抄原文行 | 阅读器墨色 × 80% | **中国红 `#E60012` × 80%**（`paintOriginal`） |
| 抄对的字 | 阅读器墨色 × 100% | **中国红 `#E60012` × 100%**（`paintTyped(wrong=false)`） |
| 抄错的字 | 中国红 | **阅读器墨色 × 80%**（`paintTyped(wrong=true)`，`basePaint(style)` 仍取 style 原色） |

删除旧的 `paintFor`；校验规则（`isWrong`）没动，只换颜色。真机像素（`evidence\109`）：原文主色 `(235,41,55)`＝红×0.8 叠粉底，抄对主色 `(230,0,18)`，错位字整段 `(113,91,90)`。

### 16.3 光标：点击定位 + 垂直居中 + 厚度 + 呼吸动画
- **点击定位**：`onTouchEvent` 的 ACTION_UP（非左右滑翻页时）→ `selectInputAt(x, y)`：屏幕坐标按 `originalPage.d/e` 换算回页面坐标；只认当前页的**输入行带**（`placed.inputTop..inputBottom`，即原文下方那一行）；命中后 `cancelPendingAdvance()`，若该行不是活动行先 `setActiveLine(line, isFull(line))`，`showKeyboard()`，`cursorIndexForX`（落点在字格左半 → 格前，右半 → 格后），`moveCursorToGrapheme`（码点索引 → UTF-16 偏移 `editor.setSelection`）。日志 `caret placed at i/N (tap x=…)`。
- **形状/居中**：竖线 x 画在 slots 边界；上下端 = 该行所有 glyph 的 `top−baseline`、`bottom−baseline` 均值 + `inputBaseline`，光标与字行共用同一垂直中心。实测（`evidence\109`，s13 帧）：光标 y=1233..1452 中心 1342.5；字行墨迹中心 1340.5（红）/1341（黑），偏差 1.5–2 px（字号 56sp ≈150px）。
- **厚度/颜色**：`Paint.Style.STROKE` + `Paint.Cap.ROUND`，宽 = `textSize × 0.10 × (0.86 + 0.14×breath)` ≈ 14–16 px，颜色 `CHINA_RED`。
- **呼吸**：`CURSOR_BREATH_MS = 2300`；`breath = 0.5 − 0.5·cos(2π·phase)`；`alpha = 0.22 + 0.78·breath`；宽度同步微胀缩。12 帧实测 alpha 0.22↔1.00 平滑起落（帧表见 109，采样帧 103/104）。
- **踩坑（第一版呼吸不动）**：`postInvalidateOnAnimation()` 一开始调在 CopyOverlay（FrameLayout）自己身上，绘制字与光标的子 View `CopyCanvas` 不会被重绘 → 真机 12 帧 alpha 恒 0.37、`dumpsys gfxinfo` 帧数不动（164→165）。改为 `canvasView.postInvalidateOnAnimation()` 后 alpha 0.22→1.00、宽度 14↔16px、帧数 164→1667。

### 16.4 「少打一字后续全红」与行中插入修复
- **旧逻辑**：超格只在「追加在行尾」时把余字 carry 到下一行；从行中间补字时多余尾字被吞掉/或整行错位，`isAllCorrect` 恒 false → 满行不自动前进 → 只能把后面删光重打。
- **现在**：`TextWatcher.onTextChanged` 记 `lastEditStart / lastEditBefore / lastEditCount`；`onEditorTextChanged` 非组合态超格时：
  - `overflowAtTail = lastEditStart + lastEditCount >= keepEnd` → 追加在行尾：仍按旧规则把余字 carry 到下一行（输入法整句上屏）；
  - 否则 = 行中补字：丢弃被顶出的尾字（日志 `mid-line insert dropped displaced tail N char(s)`），行被补满，若 `reviewMode && isAllCorrect` 自动 `advanceLine` 过到下一行。
- 配套：`onHostResume` 清 `imeComposing`（切出再切回后残留的组合态标志会吞掉后续输入处理）；`HiddenEditText.onSelectionChanged → canvasView.invalidate()` 让光标随选区即时重绘；点击/手动回车走 `cancelPendingAdvance()`。

### 16.5 「能删不能增 / 空格无效」卡死 bug 的定位与结论（如实）
- **现场**：第 1 章第 4 行「一凉，陷入一种似」`required=8, review=true`，store 里存的是 8 格已满但第 3 格是空格的错位状态（少了一个「，」）。
- **根因**：行**已满 8/8 且错位**，旧版没有点击定位光标，新字只能从尾部追加 → 立刻超格被截回 8 格 → 看起来「加了没反应、空格也没用」；能删（删末尾变 7 格）但再打又回原样。退出重进还原同一行，故现象持续。**不是输入通道坏了**。
- **v0.3.0 表现**：点第 3 格 → `caret placed at 3/8`（evidence 99）→ 删掉空格（100）→ 行中补「，」→ 整行正确自动过到下一行「睡非睡的冥想之」（101，日志 `active line required=7, review=false`）。
- **仍存在的边界**：满行且有错时不会自动前进，需先点错处改对（与第 1 节第 9 条口径一致）。
- **系统级现象未归因**：重启手机后模块失效、其他模块被自动禁用、Vector 需两三次软重启 —— 属系统层（Xposed/Vector）现象，本轮没有重启手机复现，日志无证据指向本模块；本轮唯一异常是 22:46:54 设备被外部注入 HOME×2 + SLEEP 睡屏一次（非本轮指令，来源未查明），未造成数据或状态损坏。

### 16.6 图标
- 敲定「抄书证道图标楠木树脂1」（1536×1536，红金丝楠木底板 + 树脂封边 + 凤凰浮雕），存 `v021\icon-final.png`，证据 97；此前的平涂/树脂/丝绸/布纹/楠木/矿石宝石等候选全部作废。
- 生成 `res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher.png`（48/72/96/144/192 px）；`AndroidManifest.xml` `<application>` 增 `android:icon="@mipmap/ic_launcher"`。

### 16.7 版本、构建与安装
- `app/build.gradle`：`versionCode 5` / `versionName "0.3.0"`。
- release APK **208071 字节**，sha256 `49e43a8542f2cb717ba077df3b3532654409ea4fcb01c7c92c33b6e7daa170f4`（与手机 `base.apk` 核对一致）。
- 安装：`su 0 -c 'pm install -r /data/local/tmp/x.apk'`（覆盖安装，store 保留）。
- 坑：覆盖安装后旧进程（0.2.0 时代启动的 29499）仍握着旧 dex，划卡/清最近任务都杀不掉；要在 设置→应用信息→结束运行 后再启动，新进程才加载 0.3.0（日志 `reader hooks installed for obfuscated 1.4.0`）。

### 16.8 真机验证（2026-12-30 22:37–22:55，小米 11 / f2cf833f）
| # | 验证项 | 结果 | 证据 |
|---|---|---|---|
| 1 | 进入抄书：原文=80% 红，已抄对=全色红，无墨色错位字 | 通过（主色 235,41,55 / 230,0,18） | 98、109 |
| 2 | 点行中空位：光标移到第 3 格（原空格处） | 通过（`caret placed at 3/8 (tap x=520)`） | 99、108 |
| 3 | DEL 删空格：正确字保持红，后续错位字整段变黑 | 通过（错位段主色 113,91,90） | 100、109 |
| 4 | 行中补「，」：整行补满且全对 → 自动过到下一行 | 通过（`IME IC commitText length=1` → `active line required=7`） | 101、108 |
| 5 | 新行输入 `a`（错字）显示黑色，回退删除正常 | 通过 | 102 |
| 6 | 光标垂直中心与字行中心对齐、宽 16px、圆头、中国红 | 通过（偏差 1.5–2 px） | 109 |
| 7 | 呼吸动画：alpha 0.22↔1.00、宽 14↔16px 平滑变化，帧流 164→1667 | 通过 | 103、104、109 |
| 8 | 点另一行输入带切换活动行、再点回原行 | 通过（`0/2 中。` → `0/7 睡非睡的冥想之`） | 105、106、107 |

### 16.9 未验证 / 已知限制
- **中文整句输入未回归**：豆包输入法当前是双拼样态（s h u i → sh'ui 候选非「睡」），本轮输入验证只用了「，」与 ASCII `a`；整句 carry 逻辑沿用旧版未改动。
- 点**原文行**本身不切换活动行，要点该行下方的**输入行带**。
- 满行且有错时不自动前进（需先点错处改对）。
- 重启手机后模块无效 / 其他模块被禁 / Vector 多次软重启：系统层现象，本轮未复现、未归因。
- 环境：22:46 异常睡屏后曾把 `stay_on_while_plugged_in` 临时置 7，结束前已恢复 0。

### 16.10 改动文件与测试数据影响
- 改动：`CopyOverlay.java`（配色/光标/点击定位/行中插入/onHostResume/onSelectionChanged）、`AndroidManifest.xml`（icon）、`app/build.gradle`（版本）、新增 `res/mipmap-*` 5 档；已同步到 `repo\module\`。
- 测试数据：《玄鉴仙族》store 的 `0:1370:a3f6e9fe` 由卡死态（第 3 格为空格）改对为「一凉，陷入一种似」；活动行 `0:1378:26572ffd`（睡非睡的冥想之）为空（测试字母 `a` 已删）；`lastLineKey=0:1378:26572ffd`，entries 共 187 条。其他书 store 未动。

---

## 17. 第六轮：配色回退 + 短光标 / 1.2s 呼吸 + 行距 1:1.5 + 后台诊断守护（2026-12-30，v0.4.0）

完整记录见 **`docs\验证报告-第六轮-20261230.md`**，证据 `evidence\110`–`119`。

### 17.1 背景（贝壳确认）
1. 颜色改回上一轮以前：原文墨色×80%、抄对=原来的黑（墨色×100%）、抄错=中国红；**光标保持中国红**。
2. 光标变短：上下只比每行字墨迹多一点点。
3. 呼吸：**1.2 秒周期 + 最低 0.4 透明度**（讨论后确认；2.3s+0.22 会在低谷“找不到光标”，反而增加识别成本）。
4. 行距：原文→其抄写行保持现有距离；抄写行→下一原文 = **1.5×该行行距**（段首大行距同比）；每屏仍两对。
5. 后台诊断守护脚本：再遇「重启后模块失效 / 其它模块被自动关闭 / Vector 多次软重启」时能拿出证据；低功耗、可一键停、**7 天自动过期不再运行**（文件保留）。

### 17.2 改动（`CopyOverlay.java` / `app/build.gradle`）
| 项 | v0.3.0 | **v0.4.0** |
|---|---|---|
| 原文 / 抄对 / 抄错 | 红80% / 红100% / 墨80% | **墨80% / 墨100% / 中国红#E60012** |
| 光标高 | 220px（按字 bounds 均值） | **≈160px=1.0×textSize；按整行字包络并集居中**（实测高 169，墨迹 142，上+12/下+15，中心差 1.5px） |
| 呼吸 | 2300ms，α 0.22–1.00 | **1200ms，α 0.40–1.00**（实测拟合 T=1.200s，α 0.400↔1.000；宽 14–17px） |
| 行距 | pairHeight=2×advance | **2.5×advance**：intra=1a，gap=1.5a；`maxPair=contentHeight/2−0.5`，超过（段首 a=444.25）等比缩 k（intra 328 / gap 492，仍 1:1.5）→ pages=2,2,2,2 仍两对/页 |
- 真机实测：原 366→抄写 668（302=1×301.31）；668→下一原文 1118（450，1.5×=452，比值 1.49）。日志新增 `copy paginate: top=…, bottom=…, height=…, pages=…`。
- 版本 `versionCode 6` / `0.4.0`；APK **208187 字节** sha256 `decda1fe2df78c09ab69dbb1b695df6396377f0079b0186970600033ea767397`。
- 注意点：段首大行距行对（a=444.25）的 intra 不是 444 而是等比缩到 328（否则两对放不进半屏 819.8）；普通行严格保持原距。

### 17.3 后台诊断守护 `legadocopy_watch`（新增，repo `watch/`）
- 真机：`/data/adb/legadocopy_watch/watch.sh` + `/data/adb/service.d/legadocopy_watch_boot.sh`；独立于 Xposed/Vector。
- 低功耗：每 120s 一次 tick（只读小文件 + logcat crash 行数；不持 wakelock）；实测 388–403ms/次，占空比≈0.3%，CPU TIME 0。
- 异常 → `incidents/<时间>-<类型>/` 快照（summary 含 bootreason/boot_id/电池/进程；modules disable 标记含 mtime；ps；logcat crash；dmesg 尾；Vector 日志清单 + crash 尾 40KB + verbose 尾 12KB + 自动初步判读）：`boot`（重启）、`modflag`（模块被加 disable/remove）、`vector-down`（连续 2 次看不到 vectord/lspd）、`vectorlog`（日志目录新文件/轮转）、`crashbuf`（含关键字的 crash）。
- 命令：`sh /data/adb/legadocopy_watch/watch.sh status|report|stop|start|renew`；`stop` 写 stopped 标记（重启不自启，先清 sleep 子进程再 kill -9）；7 天到期写 `expired` 后退出、boot 不启动，文件仍在；`renew` 重置。
- 真机当前：`started_at 2026-12-30 23:40:41` → 到期 **2027-01-06 23:40:41**；运行中（pid 29003），心跳每 120s 一行，incidents 0。
- 测试：隔离目录跑通 modflag / boot / vector-down / 过期拒绝 / 运行时到期退出 / 快照内容；真实目录跑通 start/stop（无残留）/停用后 boot 不启动/start 恢复。

### 17.4 未验证 / 已知限制
- 未重启手机验证 service.d 开机入口（逻辑同现有脚本，boot 分支已在隔离目录验证）。
- 中文整句输入、IME 组合态未回归（本轮只测 z/DEL/点选/翻页/重进）。
- 段首大行距行对 intra 444→328 为“两对同屏”的取舍（见 17.2）。

---

## 18. 第七轮：自查「还有哪里没做好」并修能修的（2026-12-31，v0.4.1）

完整记录见 **`docs\验证报告-第七轮-20261231.md`**，证据 `evidence\120`–`129`。

### 18.1 自查发现与处置
| # | 发现 | 处置 |
|---|---|---|
| 1 | `relayoutForKeyboard()` 里 `setEditorText` 会把光标重置到行尾：键盘显隐/切换输入法重排后，**行中点选的光标被弹回行尾**（破坏“任意位置增删”） | **已修**：重排前 `caretGraphemeIndex()`，`setPageWindow` 后 `moveCursorToGrapheme()`；真机验证 120–123 |
| 2 | `CopyStore.saveNow()` 直写文件、绕过单线程 IO 队列，可能被更早的 `saveAsync()` 旧快照覆盖 | **已修**：`saveNow` 改 `IO.submit(() -> write(snapshot())).get()`（代码级修复，未在真机单独复现该竞态） |
| 3 | 抄书静止（仅光标呼吸）时 Legado 进程 CPU 28–44%、60fps 出帧（退出抄书即 0%） | **查出并缓解**：呼吸改 ~20fps 步进（每 50ms 改 alpha/scaleX，1.2s 正弦不变），CPU → **11–15%**（约 -55–60%），未归零 |
| 4 | 第 49 行注释仍是 v0.3.0 配色文案 | 已改 |

### 18.2 呼吸光标定稿实现（`CaretView`）
- v0.4.0：`CopyCanvas.onDraw` 画光标 + `postInvalidateOnAnimation()` 逐帧整屏重绘 → 30%+。
- 试过 CaretView 逐帧 invalidate（28–32%）、ObjectAnimator(alpha, scaleX)（21–36%）、CopyCanvas 硬件层（28.5–31%）均无实质改善：**只要该窗口每帧出帧，每帧约 0.5–0.7% CPU**（期间 MIUI `FPS-BOOST` 每帧一条 logcat）。
- 定稿：主线程 `Handler` 每 **50ms**（`CURSOR_FRAME_MS`）按 `uptimeMillis % 1200` 相位设 `alpha=0.40+0.60·breath`、`scaleX=0.86+0.14·breath`（≈20fps，24 步/周期）；`CaretView.onDraw` 只画静态圆头竖线；`stop()/onDetachedFromWindow()` 移除回调。

### 18.3 版本与实测
- `versionCode 7` / `0.4.1`；APK **209915 字节**，sha256 `f89af3a56215cbaeeb6ee9a9db6008adfba6aa09beb6a8609c760c97f5fb4abf`。
- 真机（小米 11 / f2cf833f，1440×3200）：点抄写行第 3 格 → `caret placed at 3/8`；隐藏键盘重排 3 对/页、弹回键盘重排 2 对/页、切换输入法重排 3 对/页，**光标均停在第 3 格**（120–123）；行中 `commitText("x")` 使该行 8/8 满格后按既有规则自动前进到下一行（124）；测试后 store 已还原为「空中退去 太阳」、`lastLineKey=0:1419:640c0a12`、193 条（125、128）。
- 用户本人 00:11 用豆包输入法手打的「空中退去 太阳」（退红、太阳黑）顺带验证了中文输入着色路径。

### 18.4 未解决 / 留待后续（原因）
- 真机重启自启（service.d）未验证：不主动重启用户手机；待用户方便或守护下次开机抓。
- 重启后模块失效 / 其它模块被禁 / Vector 多次软重启：**根因仍未知**，本轮无重启复现、无日志证据；守护只记录快照，不自动修复。
- 抄书静止 CPU 未归零（20fps 约 11–15%）：再降帧会出现呼吸台阶；SurfaceView 等方案复杂、有 z 序风险，不做。
- 段首大行距行对 intra 等比缩（沿用 v0.4.0）；中文整句 carry 未做结构化回归（本轮靠用户真实输入间接覆盖）。

---

## 19. 第八轮：原文满红 + 行距 2 倍（等比缩仍 2 对/页）+ 抄对的原文消失（2026-12-31，v0.5.0）

完整记录见 **`docs\验证报告-第八轮-20261231.md`**，证据 `evidence\130`–`138`。

### 19.1 贝壳的三条要求与落地
| # | 要求 | 落地 |
|---|---|---|
| 1 | 被抄写的原文 → 满红中国红；抄写的字维持现状 | `paintOriginal` 删 `FADED_ALPHA`（0.8 是 v0.4.0「原文墨色×80% 淡化」沿用下来的设计，不是贝壳的要求），改 `setColor(CHINA_RED)` + `setAlpha(255)` → 实测主色 `0xE60012` |
| 2 | 行距 1.5 倍仍窄，试 **2 倍** | `paginate`：`pairHeight = intra * 3.0f`（原文→抄写 1×advance，抄写→下一原文 2×advance）；超出 `maxPair` 时等比缩（贝壳选「等比缩，仍 2 对同屏」）→ 有键盘 intra 273.3 / gap 546.5（实测 273 / 545，比 1.996），2 对/页 |
| 3 | 已经抄对的字，上方对应原文消失 | `drawLinePair`：按 `gi - requiredStart` 对齐输入槽，`slot < input.size() && !isWrong(原文, 输入)` 就 `continue` 不画；抄错/漏抄/未抄的原文照常满红显示（贝壳选「抄对才消失」） |

### 19.2 行为细节
- 「消失」与「着色」同一套对错规则（`isWrong`：逗号/句号等严格，其它标点宽松）。
- 只隐藏属于需抄范围的字形；段首缩进、超出需抄范围的余字不隐藏。
- 无键盘时：不缩（intra 301.31 / gap 602.63），一对 903.93，3 对放不下 → 2 对/页（v0.4.1 无键盘曾是 3 对/页）。
- 抄写行着色、呼吸光标（1.2s、0.40↔1.00、20fps 步进、中国红）、点击定位、重排保留光标均未改。

### 19.3 版本与实测
- `versionCode 8` / `0.5.0`；APK **209935 字节**，sha256 `038835a22104ef47d6e7601cffdba2f8873dc8d4b5456e489d899286ad55a1bf`。
- 真机（小米 11 / f2cf833f，1440×3200）只读用户进度验证：原文两行主色 `0xE60012`（无墨色）；抄写行「退」红 + 「空中去太阳」墨黑 `0x4D3E3E`；原文行1 只剩「褪」「，」「跃」（空中去太阳 已隐藏），行2 整行满红；行距 367→640→1185（273 / 545）；键盘 `pages=2,2,2,2`；无键盘 `pages=2,2,2,2`；点抄写行 `caret placed at 3/8`；CPU 15–16%；store md5 前后一致。

### 19.4 未做 / 留待后续
- 「抄错→删字→原文重新出现」与「两对全抄完原文全消失」未在真机单独复现（只读用户 store，不派发删除/补字），由同一条逐字判断推得。
- 标点宽松规则在「消失」上的体感（抄别的标点也可能把逗号判对并隐藏）→ 若贝壳要「完全一样才消失」，下一轮单独改消失判断，着色口径不动。
- 上一轮遗留未变：重启自启未验证；重启后模块失效/其它模块被禁/Vector 多次软重启根因未知（守护只记录）；抄书静止 CPU 未归零（20fps 约 11–16%）；中文整句脚本回归未做。

---

## 20. 补丁 v0.5.1：原文试色 #EF21A7（2026-12-31，v0.5.1）

完整记录并入 **`docs\验证报告-第八轮-20261231.md` §7**，证据 `evidence\139`–`141`。

- 贝壳：「#ef21a7 要被抄写的原文的红色，帮我改成这个颜色试试。之前没做好的工作，你继续做。」
- 改动：`CopyOverlay` 新增 `SOURCE_PINK = 0xFFEF21A7` 只用于 `paintOriginal()`；`CHINA_RED (0xFFE60012)` 仍用于抄错字与光标；其余（行距 1:2、抄对隐藏、呼吸光标、点击定位）未动。
- 版本：`versionCode 9` / `0.5.1`；APK 209931 字节，sha256 `182a19b0…`。
- 真机实测：原文两行主色 `0xEF21A7`；错字「退」仍 `0xE60012`；光标仍红（`0xEC3643` 呼吸中相位）；隐藏与行距同 v0.5.0；store md5 前后一致。

---

## 21. 第九轮：四个「韵味紫」候选 + 呼吸改 30 次/分（2.0 秒）+ 行距 2 倍算法（2026-12-31，v0.6.0）

完整记录见 **`docs\验证报告-第九轮-20261231.md`**，证据 `evidence\142`–`148`。

### 21.1 呼吸节奏（先答数）
- 旧：`CURSOR_BREATH_MS = 1200L` → 1.2 秒一个完整呼吸 = **50 次/分钟**（比 60 少，不是多；按 60 次改 1.0 秒反而快 20%）。
- 贝壳在交互确认里选 **30 次/分钟（2.0 秒一次）** → `CURSOR_BREATH_MS = 2000L`；`CURSOR_FRAME_MS = 50L` 不变（20fps，40 步/周期，原 24 步）；alpha 0.40↔1.00、scaleX 0.86↔1.00 形状不变。

### 21.2 四个「韵味紫」候选（同机同页实拍；只改 `SOURCE_PURPLE` 一个常量）
| # | 名字 | 色号 | 理由 | 实测 |
|---|---|---|---|---|
| 1 | 紫罗兰（**当前装机默认**） | `#7B2CBF` | 饱和紫罗兰偏蓝调，最接近「韵味紫」第一印象，粉底上轮廓最清晰（首选） | `0x7B2CBF` |
| 2 | 皇家紫 | `#6A0DAD` | 更深更稳，王冠/皇家绒布，庄重雍容 | `0x6A0DAD` |
| 3 | 葡萄紫 | `#6F2DA8` | 偏暖偏深，像葡萄/歌词「紫色的围巾」，秋冬温润 | `0x6F2DA8` |
| 4 | 紫藤 | `#9B59B6` | 柔和淡雅，最轻盈不压眼 | `0x9B59B6` |

四张图里错字「退」均 `0xE60012` 中国红（6773px），抄对字墨黑、光标中国红均未变。等贝壳选；选定后只改 `SOURCE_PURPLE` 一行 → v0.6.1。

### 21.3 行距 2 倍算法（`CopyOverlay.paginate()`）
- 一对 = 原文 + 抄写：原文→抄写 = 1×intra；抄写→下一原文 = 2×intra；一对 = `intra × 3.0`（1.5 倍时代是 2.5）。
- 每页 2 对：`maxPair = 可用高度/2`。有键盘 1640.63 → 819.8px；`3×301.31=903.93>819.8` → `k=0.90694` → intra 273.3 / gap 546.5（实测 273/545，比值 1.996）。
- 无键盘 2599.26 → maxPair 1299.2，不缩：301.31 / 602.63，仍 2 对/页（3 对 2711 > 2599）。
- 对比 v0.4.1（1.5×）：不缩，intra 301.31 / gap 452.0 → 2× 后 intra −29px、gap +95px。

### 21.4 版本/收尾
- `versionCode 10` / `0.6.0`；APK 209931 字节，sha256 `072bd9ed…`；真机 lastUpdateTime 02:04:29。
- 贝壳 01:57 亲手抄写使 store 变为 `59587d9e…`（第1行满、第2行「出树梢 暖暖的晨」满，lastLineKey 0:1427:832ae0e5）；本轮全程只读未改。
- 遗留未变：删字恢复原文/整页原文全消失待真机单独验证；重启自启、重启后模块失效根因未解；标点宽松规则；中文整句脚本回归未做。

## 22. 第十轮：修「满行带错字的行被退格回到后再输入不前进」+ 四候选并列对比图（2026-12-31，v0.7.0）

完整记录见 **`docs\验证报告-第十轮-20261231.md`**，证据 `evidence\149`–`156`。

### 22.1 现象与日志
- 贝壳：打完「暖暖的晨」后按空格/回车/其他符号都进不了下一行，只有键盘「继续」可以；退格或输其他符号也不进。
- 日志（证据 152 前半段）：`performEditorAction=5`（继续）→ `manual next line` → 行3「曦撒在河面上。」；空行3 按退格 → 回到行2 `required=8, review=true, text=出树梢，暖暖的晨`；之后 `commitText length=1/2` 只有 `line overflow: kept=8, carry=1/2`，无 active line 变化 → 卡住。

### 22.2 根因
`onEditorTextChanged` 末尾：`isFull && !reviewMode || isAllCorrect` 才 `advanceLine`，否则 `pendingOverflow=""` 吞掉。退格回上一行（`previousLine` → `setActiveLine(prev,true)`）、自动前进落到满行（`advanceLine` → `isFull(next)`）、重启恢复（`setPageWindow` 第439行 → `isFull(target)`）都会 `review=true`；第2行满 8 格但空格≠逗号 → `review=true` 且 `isAllCorrect=false` → 输入全被吞，只剩 `manualNextLine`（「继续」/回车）能进。

### 22.3 修复（`CopyOverlay.onEditorTextChanged`，只改判据）
- 溢出删除前先记 `lengthBefore = editable.length() - lastEditCount + lastEditBefore`、`wasFullBefore = lengthBefore >= required`。
- 溢出在行尾且 `wasFullBefore` → `advanceByExtra = true`、`pendingOverflow=""`、日志 `full line extra input -> advance, dropped N char(s)`；多余 1 字丢弃，不 carry 到下一行。
- 自动前进条件扩为 `(!reviewMode || isAllCorrect(activeLine) || advanceByExtra)` → `advanceLine("")`。
- 非满行整句溢出 carry、行中插字丢尾、`manualNextLine` 路径不变。

### 22.4 真机验证（02:15–02:17）
- 夹具还原 01:57 进度：进抄书 `active line required=8, review=true, text=出树梢，暖暖的晨`（证据 150）。
- 按空格 → `full line extra input -> advance, dropped 1 char(s)` → `active line required=7, review=false, text=曦撒在河面上。`（证据 151 截图已到下一行）；store 行2 未多出空格，`lastLineKey` 变 `0:1435:e012a8c3`。
- 退格回行2 → `review=true` → 输符号 `x` → 同样 `full line extra input -> advance, dropped 1 char(s)` → 行3。
- 回车 `keyevent 66` → `manual next line` → `active line required=5, review=false, text=　　“好快。”`。
- 还原贝壳 store（md5 `8bd4859d…`），重启进抄书 md5 不变，截图 155 与她的进度一致。

### 22.5 四候选并列对比图（证据 149）
`v070\compare-purple-4.png`（2338×1308）：横排 4 栏，每栏色块+候选号+名字+色号+（候选1）「我的首选」+同页裁切+理由；底部四块纯色平铺。四候选：紫罗兰 `#7B2CBF`（当前装机/我的首选）、皇家紫 `#6A0DAD`、葡萄紫 `#6F2DA8`、紫藤 `#9B59B6`。等贝壳 4 选 1。

### 22.6 版本/收尾
- `versionCode 11` / `0.7.0`；APK 210035 字节，sha256 `ad97ef46…`；真机 lastUpdateTime 02:15:44。
- 贝壳 02:12:05 自己删改后 store `8bd4859d…`（第1行「空中退去」4字、第2行空、lastLineKey 0:1419:640c0a12）；测试用夹具来自 01:57 状态，测完原样还原并核对 md5。
- 遗留未变：删字恢复原文/整页原文全消失待真机单独验证；重启自启、重启后模块失效根因未解；标点宽松规则；中文整句脚本回归未做。
## 23. 第十一轮：四款抄书纸底色候选 + 按 Vox 源码统一整屏底色 + 修「暖暖的晨曦」卡行/吃字（2026-12-31，v0.8.1）

完整记录见 **`docs\验证报告-第十一轮-20261231.md`**，证据 `evidence\157`–`171`。

### 23.1 Vox 1.4.0 底色分配（查源码，不再试错）
- 源码仓库 `https://github.com/Autsunset/legado-vox` tag `1.4.0`（`2fd9ffbe`，工作树 `vox-140\`）。
- 链路：`ReadBookConfig.durConfig.bgType/bgStr` → `ReadBookViewModel.buildStyleConfig()`（L1940）→ `rebuildReadConfigSnapshots()`（L699）写 `uiState.styleConfig` → `ReadBookRouteScreen.kt` L609-632（bgType!=0 为图片底，纯色时 `readerPlaceholderColor=Color(parseColor(bgStr))`）→ `ReaderCanvasSurface.kt` L1045 整屏 `.background(backgroundColor)`（标题栏/正文/底部同一块，快照 key 含 backgroundColor，改色即重绘）。
- 1.4.0 混淆映射：`bx.yw`=ReadBookStyleConfig（`d`=bgType，`f9793e`=bgStr）；`bx.zw.M0`=styleConfig；`bx.ay.j()`=buildStyleConfig；`bx.ay.R()`=rebuildReadConfigSnapshots（更新 `L0` StateFlow）。
- 贝壳原 `bgStr=#27ff8888`（alpha 0x27）、`bgType=0` → 画面旧 `#FFCDCC`。旧 overlay 只盖正文（clipTop 以下），标题栏那条露出 Vox 用旧 bgStr 画的底 → 接缝；v0.8.0 的 160px 渐变只是遮缝补丁。
- **v0.8.1 正解**：进抄书在内存把 `durConfig.bgStr` 改成候选粉、`bgType=0`，调 `bx.ay.R()` → Vox 自己整屏换成新粉色；退出写回 `#27ff8888` 再调一次 `R()`。不写盘；失败才回退 v0.8.0 渐变兜底。真机日志与取色见 evidence 162/163。

### 23.2 四款「青春粉」候选（整屏同色，配葡萄紫 `#6F2DA8`）
| # | 名字 | 色号 | 紫/墨/红对比度 | 理由 |
|---|---|---|---|---|
| 1 | 樱花牛奶（**默认，我的首选**） | `#FFE2EA` | 6.62 / 8.35 / 3.96 | 偏冷樱粉奶白，同属红紫家族衬得紫更透亮、有少女感；比旧底浅一档、饱和度降近一半，久看不累 |
| 2 | 白桃汽水 | `#FFE5D6` | 6.66 / 8.40 / 3.99 | 暖调白桃粉，白桃+葡萄像果味汽水，元气清爽、最有校园青春感 |
| 3 | 荔枝雾粉 | `#F8E3E6` | 6.54 / 8.25 / 3.91 | 最淡最雾、饱和度最低，像剥壳荔枝半透白粉，最安静省眼，但淡雅多于甜美 |
| 4 | 莓果奶霜 | `#FFD6E1` | 6.10 / 7.69 / 3.65 | 四款里最粉最甜，往玫瑰莓果推，甜妹感最强、最接近旧底浓度 |
- 旧底 `#FFCDCC`：紫 5.68/墨 7.16/红 3.40、亮度 .693。四款实拍取色 header(720,150)=body(720,900)=bottom(720,1900)=目标色（evidence 162）。并列对比图 evidence 157，单张 158–161。等贝壳 4 选 1。

### 23.3 「暖暖的晨曦」卡行 / 曦被吃（v0.8.0 修复，0.8.1 同包验证）
- 根因：`reviewMode` 只在 `setActiveLine` 赋值（满行落点/退格回上一行/重启恢复），用户删字到不满格后**从不清除**；满行带错时 `review=true` 且 `isAllCorrect=false` → 不 advance 并清空 `pendingOverflow`，溢出的「曦」被丢。另 v0.7.0 `lengthBefore` 被 composing 文本污染。
- 修复：新增 `committedLength`（非 composing 提交长度），`wasFullBefore = committedLength >= required`；`composing` 返回后若 `reviewMode && !isFull(activeLine)` → `reviewMode=false`；溢出 carry 与满行额外输入逻辑不变。
- 真机（夹具 `59587d9e…`）：进入 `review=true` → DEL 1 次日志 `review cleared: line no longer full` → 删到 4 字「出树梢」剩余原文补回 → `input text abcde` 第 4 键补满自动进「曦撒在河面上。」（`required=7, review=false`）、第 5 键落到下一行（evidence 164–168）。
- 未完成：单次中文整句 commitText（5 字）的 carry 未能在真机复现（ADB 只逐键、非 ASCII `input text` 报 NPE），待贝壳真实输入法打一句确认「曦」进下一行。

### 23.4 版本/收尾
- `versionCode 13` / `0.8.1`；APK 211279 字节，sha256 `acd978f3…`；真机 lastUpdateTime 02:58:41。
- 贝壳 store 已还原 `58b32626…`（= v080\store-user-now.json，她 02:31 进度，未变）；本轮临时文件已清理。
- 遗留未变：重启自启/重启后模块失效根因未解（守护只记录）、删字恢复原文/整页原文全消失未单独回归、静止 CPU 20fps≈11–16% 未归零、标点宽松、中文整句脚本回归未做；新增单次中文整句 commit 待真机确认、夜间/EInk 底色未改。

## 24. 第十二轮：【清空抄书记录】按钮进入抄书 3 秒内渐隐（2026-12-31，v0.8.2）

完整记录见 **`docs\验证报告-第十二轮-20261231.md`**，证据 `evidence\172`–`181`。

- 需求：进入抄书状态后，右上角【清空抄书记录】按钮在 3 秒内逐渐淡化消失（只改这一处）。
- 实现（`CopyOverlay.java`）：`CLEAR_BUTTON_FADE_MS = 3000L`；`onAttachedToWindow()` 调 `startClearButtonFade()`：取消旧动画 → 设为 `VISIBLE`、`alpha=1` → `animate().alpha(0f).setDuration(3000ms).setInterpolator(LinearInterpolator)` → 结束 `setVisibility(GONE)`；开始/结束写日志。`close()` 取消动画。
- 真机（0.8.2 / versionCode 14；APK 211751B，sha256 `f0ba0653…`；lastUpdateTime 03:14:11）：
  - 日志 `03:17:14.548 clear button fade start` → `03:17:17.547 clear button faded out and hidden`，实测 2999ms。
  - 5 帧截图按钮区域色差归一 `1.000 / 0.725 / 0.451 / 0.169 / 0.000`（约 0.2 / 1.0 / 1.8 / 2.5 / 3.3s），第 5 帧按钮完全消失只剩粉底（evidence 172–177）。
  - 淡出后点原按钮位置不拦截、不弹清空弹窗；退出再进重新显示并重新计 3 秒（evidence 179）。
  - 测后退出抄书、paper tint 恢复；贝壳真实进度 store md5 仍为 `58b32626…`，未改动。
- 四款「青春粉」并列对比图 `v081\compare-bg-4-v081.png` 用上传地址重新交付（上一轮卡片未展示）；候选仍等贝壳 4 选 1。

## 25. 第十三轮：清空按钮改为「保持 2.7 秒 → 0.3 秒快速淡出」（2026-12-31，v0.8.3）

完整记录见 **`docs\验证报告-第十三轮-20261231.md`**，证据 `evidence\182`–`190`。

- 需求：3 秒线性淡化太明显；改为进入抄书后完整保持 2.7 秒，再在 0.3 秒内迅速淡出消失。
- 实现（`CopyOverlay.java`）：`CLEAR_BUTTON_HOLD_MS=2700L`、`CLEAR_BUTTON_FADE_MS=300L`；`startClearButtonFade()` 用 `MAIN.postDelayed(clearButtonFadeOut, 2700L)` 等 2.7 秒，`runClearButtonFadeOut()` 用 300ms `LinearInterpolator` 动画淡到 alpha 0 后置 `GONE`；`close()` 移除延迟回调并取消动画。
- 真机（0.8.3 / versionCode 15；APK 211983B，sha256 `eb3e290d…`；lastUpdateTime 03:26:58）：
  - 日志 `03:27:41.051 clear button fade scheduled: hold=2700ms, fade=300ms` → `03:27:43.762 clear button quick fade start, duration=300ms`（+2711ms）→ `03:27:44.093 clear button faded out and hidden`（快淡段 331ms，含末帧回调）。
  - 7 帧 raw 截图按钮区色差归一 `1.000 / 1.000 / 1.000 / 1.000 / 0.718 / 0.168 / 0.000`：保持期完全不变，只在 300ms 过渡两帧后消失（evidence 182–187）。
  - 淡出后点原位置不拦截不弹窗；退出抄书 paper tint 恢复。
  - 本轮测试用贝壳当前进度 store md5 `102fc1ee…`（10558B，测前备份 `v083\store-before.json`），测后 md5 一致未改动。
- 附带设计结论（待贝壳定候选）：久看不累选候选三 荔枝雾粉 `#F8E3E6`（彩度比候选一低 31%、更中性少蓝调；亮度/对比差异很小）。

## 26. 第十四轮：底色荔枝雾粉 + 清空按钮 7.7s→0.3s 底部居中 3 倍 + MIUI 状态栏夜间时钟/抄书右侧全空（2026-12-31，v0.8.4）

完整记录见 **`docs\验证报告-第十四轮-20261231.md`**，证据 `evidence\191`–`198`。

- 需求：① 抄书纸底色最终选候选三「荔枝雾粉」`#F8E3E6`；②【清空抄书记录】进入抄书后保持 7.7 秒，再用 0.3 秒迅速淡出，位置靠屏幕下边居中（键盘弹出时贴键盘上方可见区底部），整体放大 3 倍；③ hook MIUI 状态栏：21:00–次日 04:00 隐藏左侧时钟，进入抄写模式时右侧信息全部空白，Vector 给模块勾选 `com.android.systemui`；④ 完成后沟通候选一/三久看不累的设计对比。
- 实现（`CopyOverlay.java`）：`COPY_BG_PINK=0xFFF8E3E6`；`CLEAR_BUTTON_HOLD_MS=7700L`、`CLEAR_BUTTON_FADE_MS=300L`、`CLEAR_BUTTON_SCALE=3f`、`CLEAR_BUTTON_BOTTOM_GAP_DP=10`；按钮 33sp（11sp×3）、`Gravity.BOTTOM|CENTER_HORIZONTAL`、`bottomMargin=keyboardBottom+dp(10)`。**修复本轮 bug**：insets 回调原先先算按钮位置再赋值 `keyboardBottom`，导致按钮按 margin=0 藏到键盘下；改为先赋值再更新位置。
- 新增 `MiuiStatusBarHook.java`（SystemUI 进程）：`MiuiClock.onDraw` 在祖先为 `MiuiPhoneStatusBarView` 且 21:00–04:00 时跳过绘制；`MiuiPhoneStatusBarView.onFinishInflate` 取 `mSystemIconArea`（右侧 `system_icon_area`），注册 `com.seashell.legadocopy.COPY_MODE_STATE` 广播接收；`active=true` 存原 visibility 设 INVISIBLE，`false` 恢复；15s 无心跳看门狗自动恢复。`ReaderHook` 负责进入/退出/前后台/5s 心跳广播；`arrays.xml`、Vector DB 均已加 `com.android.systemui`。
- 真机（0.8.4 / versionCode 16；APK 214415B，md5 `CFEFFCD6…`，sha256 `BB325D42…`；lastUpdateTime 03:59:54）：
  - 日志 04:00:16.558 进入（`hold=7700ms, fade=300ms`）→ 04:00:24.259 `quick fade start`（+7.701s）→ 04:00:24.587 `faded out and hidden`（回调 328ms，含末帧）；5 帧拼条 button alpha `1.00 / 1.00 / 0.68 / 0.23 / 0.00`（evidence 191–193）。
  - 04:00 后进入抄书截图：左上时钟 `4:00` 可见（已出 21–04 窗自动恢复），右上全部空白；退出 04:01 右上 5.6K/s/月亮/闹钟/静音/WiFi/电量恢复；按 Home 恢复、回 Vox 再空、强杀 Vox 15s 看门狗恢复（evidence 194–196）。
  - Vector 作用域 4 项：android / com.android.systemui / io.github.autsunset.legadovox / system（evidence 195）。贝壳 store md5 `8aa414fb…` 测前测后未变（evidence 197）。
- 设计结论（沟通）：久看不累选候选三 `#F8E3E6`：亮度只差 0.4 L*，对紫/红对比几乎相同；关键是彩度 7.7 vs 11.2（候选一高 45%/候选三低 31%），且候选三 B≈G 更中性略暖、少蓝紫冷调，色适应/残像负担更小，紫字更稳、不腻。候选一 樱花牛奶 `#FFE2EA` 更亮更甜、更提神，适合短时/白天鲜亮少女感。

## 27. 第十五轮：时钟隐藏窗改 21:00–05:00 + 抄书态两侧全空 + 清空按钮 2x 近乎满宽贴屏液态玻璃（2026-12-31，v0.8.5）

完整记录见 **`docs\验证报告-第十五轮-20261231.md`**，证据 `evidence\199`–`206`。

- 需求修正：① 时钟隐藏窗 04:00 → **05:00**（05:00–21:00 显示时钟；21:00–次日 05:00 只隐时钟、右侧照常）；② **抄书态无论几点，左侧时钟 + 右侧全部信息都空白**，退出抄书才恢复并按 05–21 规则显示时钟（纠正 v0.8.4 的误解）；③【清空抄书记录】3x → **2x**，左右各留 12dp 尽量长不铺满，始终贴屏幕底部 10dp（键盘弹起时被遮挡没关系）；④ 改为「液态玻璃」动效 UI。
- 实现（`CopyOverlay.java`）：`CLEAR_BUTTON_SCALE=2f`、`CLEAR_BUTTON_SIDE_GAP_DP=12`、`CLEAR_BUTTON_BOTTOM_GAP_DP=10`；按钮 `MATCH_PARENT` 宽 + 左右 12dp margin、底部固定 10dp，不再随 `keyboardBottom` 上移；字号 22sp、padding 20/8dp。
- 新增 `LiquidGlassButton.java`：继承 TextView 自绘奶白半透明玻璃体 + 两团游走高光/粉色折射光斑 + 摆动液面线 + 约 3.3s 斜向镜面扫光 + 渐变描边/内缘高光 + 5dp 投影 + 按压闪白；Shader/Matrix/Path 复用，30fps 仅在 VISIBLE 时运行，GONE 立即停；不做实时背景模糊（纯色底无收益、省 GPU）。
- `MiuiStatusBarHook.java`：`hide = copyModeActive || hour >= 21 || hour < 5`；保存 bar / clock 弱引用，copy mode 切换时立即 `invalidate()` 让时钟当场消失/出现；日志区分 `(copy mode)` / `(21:00-05:00 window)` / `shown`；右侧容器隐藏/恢复与 15s 心跳看门狗保持。
- 真机（0.8.5 / versionCode 17；APK 217647B，md5 `82B5BC2B…`，sha256 `6D911892…`；lastUpdateTime 04:12:52）：
  - 夜间 04:1x 正常态：左时钟空白、右图标显示；抄书态：顶部左右全空，g1/g2/g3 三帧液态玻璃按钮贴底、左右留 36px、高光流动；日志 7.699s 保持 → 321ms 快淡回调 → GONE（evidence 199–201、203）。
  - 临设 10:25（auto_time=0，测完 auto_time=1 已自动恢复 04:19:59）：正常态左 `10:25` + 右图标；抄书态两侧全空（日志 `clock hidden (copy mode)`）；退出后左 `10:25` + 右图标全恢复（evidence 202、204）。
  - 键盘弹起时按钮位于键盘下方被遮住（按贝壳要求可接受）；按返回隐藏键盘后可见可点。贝壳 store md5 `8aa414fb…` 测前测后未变（evidence 205）。

## 28. 第十六轮：抄书配色反转 + 四套水滴流动液态玻璃候选（2026-12-31，v0.9.0-cand）

完整记录见 **`docs\验证报告-第十六轮-20261231.md`**，证据 `evidence\207`–`222`。

- 需求：① 原文改回原「抄错时的红色」`#E60012`；抄对的字也 `#E60012`；抄错字改葡萄紫 `#6F2DA8`；光标仍中国红；②【清空抄书记录】按 4 个开源仓库做 4 套液态玻璃候选给贝壳选：`WhiteMoon319/Yinli`（音璃）、`sjtt2/HeyBox-LiquidGlass`（黑盒）、`liuran001/WeChat-LiquidGlass`（微信 KernelSU）、`Xposed-Modules-Repo/io.github.jhihhe.doula`（liquidtab）；③ 中途补充：**要水滴流动态水玻璃，静止不要底下花色模糊变化，只在动的时候出现水花 / 水液体流动**。
- 配色（`CopyOverlay.java`）：`CHINA_RED=0xFFE60012` 用于 `paintOriginal()` 与抄对 `paintTyped(...,false)`；`SOURCE_PURPLE=0xFF6F2DA8` 现在只用于抄错 `paintTyped(...,true)`；`CaretView` 仍 `CHINA_RED`；清空按钮文字色未动。真机输入错字 `a` 验证：原文/抄对「灰青色」/光标均 `(230,0,18)`，错字 `a` 为 `(111,45,168)`，近黑像素 0（evidence 217–218、220）。
- `LiquidGlassButton.java` 重写（纯 Canvas 2D，删掉过程稿的彩色环境色场/RuntimeShader/常驻流动光斑）：
  - 静止 = 干净半透明水玻璃：仅同色系轻光感 + 风格化高光/描边，无多色底、无动画、零重绘（tick 只在进入动画、手指按住、松手衰减、impact 620ms 内运行，GONE/detach 即停）。
  - 动才有水花：进入 0.85s 水珠落定 + 两圈水波；按下玻璃鼓起 + 阻尼挤压回弹、指尖处 3 圈错相水波（白亮水脊 + 暗玫瑰折射槽）、水珠鼓起高光与顶缘亮唇；按住拖动时 `followX` 平滑追指尖，水波/高光跟手指走；松手约 0.2–0.3s 收掉。`setElevation(0)` 去掉灰黑系统投影边，改自有高光+内缘塑形。
  - 4 风格（`filesDir/legado_copy/glass_style` 1..4 切换，缺省 1）：1 音璃・奶雾水膜（奶白膜+双峰 Bloom）；2 黑盒・水珠（最清透+左肩静态水珠高光+折光厚边/内缘暗槽）；3 微信・清晶（冷粉白 40% 洗色+细锐白 Bloom 边）；4 Doula・暖珀（暖奶油+左上柔光/右下暖金双光源 Bloom，未复制 GPL 代码仅用设计思想独立实现）。
- 版本：`versionCode 18` / `versionName 0.9.0-cand`；最终 APK 220955B，md5 `2AF00D82…`，sha256 `D5D00217…`，lastUpdateTime 2026-12-31 04:44:08。
- 真机验证（小米11 1440×3200）：四套均截「静止 / 按下 0.3s / 拖到右侧 / 松手 0.8s」，水波按下出现、拖动跟手、松手消退（evidence 207–216）；真实 `input swipe` 点清空按钮仍走通「overlay touch → clear button clicked → 确认对话框」（BACK 取消未清空，evidence 219）；7.7s 保持 + 0.3s 快淡未改。
- 数据收尾：测前备份 `v090\store-before\` 已还原并逐项 md5 校验一致（`9c394db1… / 61a6299b… / 1e0c139e… / 6976ac3d…`）；临时 `glass_style` 文件删除；设备回阅读页非抄书态（evidence 220–221）。
- 待定：**等贝壳从 4 套里选 1 套**再固化正式默认并出正式版 APK；水波连续动效目前为两帧真机静态验证，必要时可补录 2–3s 屏幕视频。历史遗留不变（重启自启根因、删字恢复回归、静止 CPU、中文整句 commit、夜间/EInk 底色）。

## 29. 第十七轮：清空按钮回到 v0.2.0 原始小胶囊 + 文案【清空】+ 初始透明度减半 + 7.7s/0.3s（2026-12-31，v0.9.1）

完整记录见 **`docs\验证报告-第十七轮-20261231.md`**，证据 `evidence\223`–`228`。

- 需求（贝壳最新）：废弃第十六轮四套液态玻璃候选方案；【清空抄书记录】按钮回到最初始（v0.2.0）的大小和位置（右上角 11sp 小胶囊），文案改为【清空】，整体初始透明度减半（`alpha 0.5`，不留意时几乎察觉不到），进入抄书后保持 7.7 秒，再用 0.3 秒迅速淡化消失；抄书配色保持 v0.9.0 定稿（原文/抄对 `#E60012` 中国红、抄错 `#6F2DA8` 葡萄紫、光标中国红、底色 `#F8E3E6`）。
- 实现（`CopyOverlay.java`）：
  - 删掉 `LiquidGlassButton.java`（module 与 repo 均已删除，不再使用）；`addClearButton()` 改回 `TextView`：文案 `"清空"`、`11sp`、`0xE6222222`、padding 10dp/4dp、`GradientDrawable` 圆角 13dp/填充 `0x59FFFFFF`/描边 `max(1,dp(1)/2)` `0x4D222222`；`WRAP_CONTENT`、`Gravity.TOP|Gravity.END`、`topMargin=dp(34)`、`rightMargin=dp(8)`；`updateClearButtonPosition()` 只更新 `topMargin=max(statusBarTop,0)+dp(8)`。
  - 常量：`CLEAR_BUTTON_HOLD_MS=7700L`、`CLEAR_BUTTON_FADE_MS=300L`、`CLEAR_BUTTON_INITIAL_ALPHA=0.5f`；`startClearButtonFade()` 设 `VISIBLE` + `setAlpha(0.5f)` 并排期 7.7s，`runClearButtonFadeOut()` 300ms 线性淡到 0 后 `GONE`。
  - `versionCode 19` / `versionName "0.9.1"`；APK 214611B，md5 `E507038D…`，sha256 `E66BF470…`，lastUpdateTime 2026-12-31 04:54:21。
- 真机（小米11 1440×3200，Vox《玄鉴仙族》阅读页进抄书）：
  - 按钮在右上角章节标题同行右侧（约 x 1268–1412、y 165–239），小胶囊「清空」淡到几乎差点看不见；保持期文字最深 `(152,141,143)`、填充 `(249,232,234)`，与 View alpha 0.5 理论值完全一致（evidence 223、226）。
  - 日志 04:54:35.213 排期 → 04:54:42.912 快淡开始（+7.699s）→ 04:54:43.236 隐藏（+324ms）；第三次复核 7.700s / 323ms；第四次 7.701s / 328ms。快淡中帧文字 `(210,193,196)`、差异像素 1705（保持期 9646 的约 18%）；消失后整框=粉底 `(248,227,230)`，差异像素 0（evidence 224、226）。
  - 轻点按钮 `(1340,200)`：`overlay touch on clear button` → `clear button clicked` 弹出「清空抄书记录」确认框（标题/正文沿用旧文案，仅入口按钮文案改【清空】），按 BACK 取消；未确认清空（evidence 225、226）。
  - 测后 store 4 个 JSON md5 与 `v090\store-before\` 逐项一致；设备已退出抄书回到阅读页非抄书态（evidence 226–227）。
- Git：v0.9.0-cand 提交 `4932741` 与 v0.9.1 提交 `47fb2a5` 已推送到远程 `main`（`f65ae08..47fb2a5`）。
- 历史遗留未变：重启后模块失效/被自动关闭根因、删字恢复原文/整页原文消失回归、静止 CPU 约 11–16%、中文整句单次 commit 待真实输入法确认、夜间/EInk 底色。

## 30. 第十八轮：四款「火焰红」候选 + 抄错回原墨黑 + 下一个待抄原文葡萄紫（2026-12-31，v0.10.0-cand）

完整记录见 **`docs\验证报告-第十八轮-20261231.md`**，证据 `evidence\229`–`237`。

- 需求（贝壳）：现红 `#E60012` 在荔枝雾粉抄书环境看着疲劳；原文与抄对改用带火焰/热感/暖意的红色，先出四款候选真机图对比，要求视觉疲劳、精力与识别成本尽量低。另：抄错的字回到原来的墨色黑；每打完一个字，下一个待抄的原文单字立刻变葡萄紫 `#6F2DA8`（底色确认仍为荔枝雾粉 `#F8E3E6`）。
- 四款火红候选（均比现红 `#E60012` 更深或降彩度，对比与识别更好；逐款真机截图见 evidence 230–233，四连排 poster 见 229）：
  1. **焰舌·朱砂 `#CE3524`** — 最亮、最像火焰尖端；对比 4.12:1（现红 3.91），OKLCH 彩度 0.192（降 19%），HSV 色相 6.0°。火感最直接，亮/艳最高，久看疲劳略高。
  2. **炉心·焰橘 `#C23D1F`** — 最暖、炉火热能感最强；对比 4.30:1，彩度 0.175（降 27%），色相 11.0° 四款最偏橘。暖而醒目，但红里偏橘。
  3. **炬火·正红 `#C63226`** — 红调最正、火感与耐看最平衡；对比 4.41:1（比现红高 13%），彩度 0.187（降 21%），色相 4.5°。综合首选。
  4. **余烬·深赤 `#B3342A`** — 最深最沉稳；对比 4.98:1（比现红高 27%），彩度 0.165（降 31%），色相 4.4°。四款里最容易看清、久看不累；火感较内敛。
- 实现（`CopyOverlay.java`）：
  - 新增 `FIRE_RED_CANDIDATES` / `FIRE_RED_NAMES` 与预览切换 `loadFireRedPreview()`：读 `files/legado_copy/red_style`（1..4）选候选，缺省 1，日志 `copy fire red style=n/4 (名) color=#…`；测完已删设备端临时文件，**等贝壳选定后再固化为单一常量并移除预览切换**。
  - `drawLinePair()`：`nextSlot = placed.line == activeLine ? caretGraphemeIndex() : -1`；原文可见槽位（抄对仍消失；抄错/未抄保留）若 `slot == nextSlot` 用 `SOURCE_PURPLE #6F2DA8`，其余用候选火红 `fireRedColor`。
  - `paintOriginal(style, nextTarget)`：下一个待抄原文= `SOURCE_PURPLE`，其余原文= 候选火红。
  - `paintTyped(style, wrong)`：抄错 = `basePaint(style)` 原墨色（实测主色 (75,69,69)，即历史「原来的黑」）；抄对 = 候选火红。
  - 光标仍中国红 `#E60012`；底色仍 `#F8E3E6`；清空小胶囊（v0.9.1 规格）未动。
  - `versionCode 20` / `versionName "0.10.0-cand"`；APK 215219B，md5 `7E168660…`，sha256 `D119A42A…`，lastUpdateTime 05:06:40。
- 真机（小米11 1440×3200，同一页同一进度：原文「那只河蟹正在」所在行已抄「那只河蟹」4/6，光标在第 5 槽）：
  - 四张候选截图 `cand1..4.png`：布局逐像素一致（仅文字色不同）；候选色精确像素各 57176，葡萄紫像素各 5392；底部第 5 槽「正」为葡萄紫 `#6F2DA8`，其余原文/抄对为各候选红，旧中国红出现 0 次（evidence 229–233、235）。
  - 输入错字 `a` 实测：抄错 `a` 主墨色 (75,69,69)=5043px；原文「正在」中「正」保留候选红作参照、「在」变葡萄紫（下一个目标随光标从 4→5 推进）；候选红 #B3342A 56812px，葡萄紫 5653px，旧中国红 0（evidence 234–235）。
  - 测后备份/还原贝壳 05:00 最新 store（主 JSON 11468B，md5 `45bc16fd…`）：测后 4 个 JSON md5 与 `v010\store-before\` 逐项一致，删除 `red_style`，Vox 重启回阅读页非抄书态（evidence 235–236）。
- 文档/证据：README §30、`验证报告-第十八轮-20261231.md`、INDEX 顶部、evidence 229–237、module 同步 repo；提交并推送 GitHub `main`。
- 待定：**等贝壳从 4 款火红候选里选 1 款**，选定后写死常量、删预览切换文件逻辑、出正式版并重新装机验证；历史遗留未变（重启自启/模块失效根因、删字恢复原文回归、静止 CPU 11–16%、中文整句 commit、夜间/EInk 底色）。

## 31. 第十九轮：五色色彩系统定稿 + README 顶部色卡 + 原文同槽回墨（2026-12-31，v0.10.1）

完整记录见 **`docs\验证报告-第十九轮-20261231.md`**，证据 `evidence\238`–`246`。

- 需求（贝壳）：① 选定火焰红 **候选 4 余烬·深赤 `#B3342A`** 为正式色；② 修 v0.10.0 语义缺陷——抄错字时，抄错字已回原墨，但其对应槽位的原文单字仍是余烬红，必须一起回原墨；③ 旧版五色色卡被否（设计感差、配色不协调、近看无细节远看无平衡、把中国红误命名「朱砂·脉」且铺成大块失真），重新设计一张给 README 最顶部的五色色卡；④ 新色卡确认（「这次可以哦」）后连 v0.10.0 定稿与 v0.10.1 一起同步 repo、推 GitHub 并把色卡置顶 README。

- **v0.10.0 定稿（候选 4 写死）**：`CopyOverlay.java` 写死 `COPY_RED = 0xFFB3342A`；删除 `FIRE_RED_CANDIDATES` / `FIRE_RED_NAMES` / `loadFireRedPreview()` / `fireRedStyle` / `fireRedColor` 与 `files/legado_copy/red_style` 预览开关；`build.gradle` 定稿版为 `0.10.0` / versionCode 21。真机无错字态 `f3-clean.png`（evidence 238）：底纸粉 4,524,167px（98.17%）、余烬红 `#B3342A` 57,176px、葡萄紫 5,289px、原墨 2,464px；原文下一个待抄「正」葡萄紫，其余原文与抄对余烬红。输入错字 `a` 的 `f4-wrong-a.png`（evidence 239）暴露旧缺陷：`a` 已回原墨 5,043px，「正」仍是余烬红（该槽已抄错却未回墨），「在」紫 5,653px。

- **v0.10.1 修复（原文同槽回墨）**：
  - `CopyOverlay.drawLinePair()` 先算 `wrongSlot = slot >= 0 && slot < slots.size() && slot < input.size() && isWrong(glyph.value, input.get(slot))`；原文隐藏条件改为「该槽有输入且 `!wrongSlot`」；`paintOriginal(style, nextTarget, wrongSlot)` 优先级：`nextTarget` → 葡萄紫 `#6F2DA8` 且 alpha 255；`wrongSlot` → 直接返回 `basePaint(style)` 阅读器原墨（与抄错字同色）；其余 → 余烬·深赤 `#B3342A` 且 alpha 255。`paintTyped(style, wrong=true)` 仍返回 `basePaint(style)`。
  - 版本 `0.10.1` / versionCode 22；APK 214,747B，MD5 `2E15C7434B86253BD4F549F82A821F0A`，SHA256 `1E636365A82FF8CE97359E712AA8880EDACD0D60FDA40E46DC992ECB17900A6D`；装机 lastUpdateTime 2026-12-31 05:41:35（`dumpsys package` 核对 versionCode=22 / versionName=0.10.1）。
  - 真机复测（同页同进度，输入错字 `a`；evidence 241–242）：上排原文「正」= 原墨、「在」= 葡萄紫；下排「那只河蟹」= 余烬红、`a` = 原墨、光标 = 细线中国红。全图精确像素：粉 4,510,924px、余烬红 50,083px、葡萄紫 5,653px、原墨 `(75,69,69)` 11,772px（较 f4 的 5,043 增加约 6,729px = 「正」字形像素；原行局部原墨 bbox 5,289px）、`#E60012` 精确像素 0（细线 + 呼吸半透明/抗锯齿，不代表无光标）。再输入 `a` 行推进到下一行（evidence 243），退出回阅读页（evidence 244）。
  - store 数据安全：测后按 `v010final\store-before\store-before.tar` 真备份还原并逐项 md5 核对：4 个 JSON = `9c394d…`（55B）/ `45bc16fd…`（11468B，内容「那只河蟹」）/ `1e0c13…`（52B）/ `6976ac…`（55B），全部与真备份一致；Vox 进程不存在（force-stop），前台为 MIUI 桌面。

- **五色色彩系统定稿**（README 顶部 hero：`assets\palette-card-v2.jpg`，2560×1600，1,485,888B；evidence 240；生成脚本 `copy-mode\v010final\make_palette_v2.py`）：

  | 色名 | hex | 角色 | 对比度 / 说明 |
  |---|---|---|---|
  | 余烬·深赤 | `#B3342A` | 原文（未抄/非当前槽）与抄对 | vs 粉底 4.98:1；较旧红 `#E60012`（3.91:1）彩度 -31%，炉火余温、暖而不燥 |
  | 荔枝雾粉 | `#F8E3E6` | 抄写底纸，整屏铺底 | 真机实测约占屏幕 98.1%，轻软不抢字 |
  | 葡萄紫 | `#6F2DA8` | 下一个待抄原文单字（随光标只亮一个） | vs 粉底 6.54:1；熟葡萄甜润与韵味 |
  | 中国红 | `#E60012` | 呼吸光标，仅一根细线 | 2.0 秒一息，alpha 0.4–1.0；不再铺成大色块 |
  | 松烟·墨 | `#4B4545` | 抄错字 + 同槽原文（阅读器原墨实测主色） | vs 粉底 7.66:1；安静接住错字，不责备 |

  - 旧版被否原因：五色等面积大色块逼高饱和色互相打架（真实界面粉底 98% 而红/紫/墨只是小比例文字，中国红只是细线）；卡片套卡片、圆角块/胶囊标签堆满，远看无重心、近看无细节；且把光标红改名「朱砂·脉」。新版改为「书页样张」编辑设计：暖纸底 + 宋体大标题 + 一整张荔枝雾粉纸面示意「正在 / 那只河蟹 a |」按真实字位对齐（正=原墨在 `a` 正上方，在=葡萄紫在光标正上方），右侧五色索引只留 80px 小色块与细线，中国红仅以粉底一根细光标呈现；底部三列价值说明。
  - 新色卡经贝壳确认「这次可以哦」后放入 repo `assets/` 并置顶 README（H1 标题下第一屏可见）。

- **文档/证据**：README 顶部状态 + §0/§1 口径同步 + 新增本节；`docs\验证报告-第十九轮-20261231.md`；`docs\INDEX.md` 顶部；evidence 238–246；`module\` 同步（仅 `CopyOverlay.java` 与 `app\build.gradle` 有内容差异，其余为既有换行差未动）。提交并推送 GitHub `main`。

- **遗留未变**：重启后模块自启失效/其他模块被关根因、删字恢复原文/整页原文消失回归、静止 CPU 约 11–16%、中文整句单次 commit 待真实输入法确认、夜间/EInk 底色；v0.10.1 只针对「抄错槽原文回墨」做修复与真机验证，未改行距/呼吸/状态栏 hook/清空按钮/抄写推进逻辑。
