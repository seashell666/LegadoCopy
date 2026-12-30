# 资产索引 · Legado 抄书模块（单一入口）

> **2026-12-31 05:50 更新（v0.10.1 / 抄书证道）**：① 火焰红四选一定稿 **候选4 余烬·深赤 `#B3342A`**，`CopyOverlay` 写死 `COPY_RED`、删除 `red_style` 预览切换（v0.10.0 / versionCode 21，真机无错字态 evidence 238）。② 修语义缺陷（v0.10.1 / versionCode 22）：抄错时**抄错字与同槽原文一起回阅读器原墨**；`drawLinePair()` 增 `wrongSlot`，`paintOriginal(style,nextTarget,wrongSlot)` 优先级 nextTarget→葡萄紫 `#6F2DA8` / wrongSlot→`basePaint` 原墨 / 其余→余烬深赤 `#B3342A`；真机错字 `a` 实测：「正」原墨 5,289px、「在」葡萄紫 5,653px、`a`+「正」原墨合计 11,772px、余烬红 50,083px；evidence 241–242。APK 214,747B，md5 `2E15C7434B86253BD4F549F82A821F0A`，sha256 `1E636365A82FF8CE97359E712AA8880EDACD0D60FDA40E46DC992ECB17900A6D`，装机 05:41:35；store 已按真备份还原，4 JSON md5 `9c394d…/45bc16fd…/1e0c13…/6976ac…` 逐项一致，Vox 停止、设备在桌面。③ 新五色色卡（旧版被否后重做）**`assets\palette-card-v2.jpg`** 已置顶 README 第一屏（2560×1600，1,485,888B；书页样张编辑设计；中国红恢复命名且只做粉底细光标；evidence 240）；贝壳已确认「这次可以哦」。五色定稿：余烬·深赤 `#B3342A` / 荔枝雾粉 `#F8E3E6` / 葡萄紫 `#6F2DA8` / 中国红 `#E60012`（细线光标）/ 松烟·墨 `#4B4545`（抄错字+同槽原文，实测原墨）。最新看：`README.md` 顶部与第 31 节、`验证报告-第十九轮-20261231.md`、evidence 238–246。④ 已按口令【通用commit&release】补齐 `CHANGELOG.md`、`RELEASE_NOTES-v0.10.1.md`，README 顶部增加 APK 下载入口，并发布 GitHub Release `v0.10.1`（`LegadoCopy-0.10.1-release.apk`，214,747B，MD5 `2E15C7434B86253BD4F549F82A821F0A`）；不同步 Linear。
>
> **2026-12-31 05:15 更新（v0.10.0-cand / 抄书证道）**：① 四款「火焰红」候选（原文与抄对同色，真机四连排 evidence 229–233）：候选1 焰舌·朱砂 `#CE3524`（最亮焰尖，对比 4.12:1、彩度 -19%）/ 候选2 炉心·焰橘 `#C23D1F`（最暖炉火，4.30:1、-27%）/ 候选3 炬火·正红 `#C63226`（最平衡正红，4.41:1、-21%，综合首选）/ 候选4 余烬·深赤 `#B3342A`（最深最低疲劳，4.98:1、-31%）；现红 `#E60012` 为 3.91:1、彩度 0.238。② 新规则：抄错字回原墨色黑 `basePaint(style)`（实测主色 75,69,69），每打完一字、下一个待抄原文单字自动变葡萄紫 `#6F2DA8`（随光标推进；抄对原文仍消失；evidence 234–235）。③ 底仍荔枝雾粉 `#F8E3E6`、光标仍中国红；预览期 `legado_copy/red_style` 1..4 切换，测完已删，缺省候选1，**等贝壳 4 选 1 后固化**。④ 版本 `0.10.0-cand` / versionCode 20，APK 215219B，md5 `7E168660…`，sha256 `D119A42A…`，lastUpdateTime 05:06:40；store 05:00 最新备份 `v010\store-before\` 测后逐项 md5 一致（主 JSON 11468B `45bc16fd…`），设备回阅读页非抄书态（evidence 236）。最新看：`README.md` 第 30 节、`验证报告-第十八轮-20261231.md`。
>
> **2026-12-31 05:00 更新（v0.9.1 / 抄书证道）**：按贝壳最新要求废弃四套液态玻璃候选，【清空抄书记录】按钮回到最初（v0.2.0）的**右上角 11sp 小胶囊**，文案改【清空】，整体初始透明度减半（`alpha 0.5`），进入抄书后保持 **7.7 秒**再用 **0.3 秒**迅速淡出并 GONE；已删除 `LiquidGlassButton.java`，还原 `TextView` 原 padding/圆角/描边/边距（topMargin=dp(34)+insets，rightMargin=dp(8)），`CLEAR_BUTTON_INITIAL_ALPHA=0.5f`、`HOLD=7700L`、`FADE=300L`。版本 `0.9.1` / versionCode 19，APK 214611B，md5 `E507038D…`，sha256 `E66BF470…`，lastUpdateTime 04:54:21。真机：保持期文字 `(152,141,143)` 与 alpha 0.5 理论一致；日志 3 次复核保持 7.699/7.700/7.701s、快淡 323–328ms；快淡中帧差异像素 1705（约保持期 18%），消失后差异 0；点 `(1340,200)` 仍弹「清空抄书记录」确认框，BACK 取消未清空；store 4 个 JSON md5 与测前备份一致，设备回阅读页非抄书态（evidence 223–228）。抄书配色保持原文/抄对 `#E60012`、抄错 `#6F2DA8`、光标 `#E60012`、底色 `#F8E3E6`。已提交 `47fb2a5` 并推送到远程 main（`f65ae08..47fb2a5`）。最新看：`README.md` 第 29 节、`验证报告-第十七轮-20261231.md`。
>
> **2026-12-31 04:52 更新（v0.9.0-cand / 抄书证道）**：① 抄书配色反转：原文与抄对的字都用原「抄错时的中国红」`#E60012`，抄错的字改葡萄紫 `#6F2DA8`，光标仍 `#E60012`（`CopyOverlay.paintOriginal/paintTyped`）；真机输入错字 a，像素核对 `(230,0,18)` 18072px / `(111,45,168)` 2627px / 近黑 0（evidence 217–218、220）。②【清空抄书记录】四套「水滴流动」液态玻璃候选（`LiquidGlassButton` 纯 Canvas 2D 重写，按贝壳补充口径）：静止=干净半透明水玻璃、无花色模糊底、无动画零重绘；动才有水花：进入 0.85s 水珠落定水波，按下玻璃鼓起+阻尼回弹+3 圈错相水波，拖动 `followX` 跟指尖走，松手 0.2–0.3s 收掉；4 风格=1 音璃奶雾水膜（WhiteMoon319/Yinli）/2 黑盒水珠（sjtt2/HeyBox-LiquidGlass）/3 微信清晶（liuran001/WeChat-LiquidGlass）/4 Doula 暖珀（io.github.jhihhe.doula liquidtab，GPL 未复制代码仅取双光源思想独立实现），由 `legado_copy/glass_style` 1..4 切换、缺省 1。③ 版本 `0.9.0-cand` / versionCode 18，APK 220955B，md5 `2AF00D82…`，sha256 `D5D00217…`，lastUpdateTime 04:44:08；真机 4 风格 × 静止/按下/拖动截图（evidence 207–216）；真实 swipe 点击确认框 + 7.7s/0.3s 回归通过（evidence 219）。④ store 已从测前备份还原并逐项 md5 一致，`glass_style` 临时文件删除，设备回阅读页非抄书态（evidence 220–221）。**待贝壳从 4 套里选 1 套**，选定后固化为正式默认并出正式版。最新看：`README.md` 第 28 节、`验证报告-第十六轮-20261231.md`、evidence 207–222。
>
> **2026-12-31 04:25 更新（v0.8.5 / 抄书证道）**：按贝壳修正口径：① 正常态时钟只在 **05:00–21:00** 显示，21:00–05:00 只隐时钟右侧照常；② **抄书态无论几点左右两侧全部空白**（`hide = copyModeActive || hour>=21 || hour<5`，切换时 `invalidate()` 立即生效），退出抄书恢复右侧并按时间规则显示时钟；③【清空抄书记录】3x→**2x**（22sp），左右各留 12dp 近乎满宽（1368px/1440px），固定贴屏幕底 10dp，键盘弹起时被遮挡（按贝壳要求）；④ 新增 `LiquidGlassButton` 液态玻璃动效（奶白玻璃体/流动高光与粉色折射光斑/摆动液面线/斜向扫光/渐变描边/轻投影/按压闪白，30fps 仅可见时运行，GONE 即停）。真机 0.8.5 / versionCode 17，APK 217647B，md5 `82B5BC2B…`，sha256 `6D911892…`；日志保持 7.699s、快淡 321ms；夜间 04:1x 与临设白天 10:25 四态截图验证（evidence 199–206）；`auto_time` 已还原 1、时间回 04:19:59；store md5 `8aa414fb…` 未变。最新看：`README.md` 第 27 节、`验证报告-第十五轮-20261231.md`。
>
> **2026-12-31 04:10 更新（v0.8.4 / 抄书证道）**：① 抄书纸底色锁定候选三「荔枝雾粉」`#F8E3E6`（整屏同色，退出还原）；②【清空抄书记录】进入抄书后保持 **7.7 秒**，再用 **0.3 秒**快淡并 GONE，位置改为**屏幕下边居中、键盘上方可见区底部**，整体**放大 3 倍**（33sp、3x padding/圆角/描边）；修了 insets 回调顺序导致的按钮藏键盘下 bug；③ 新增 `MiuiStatusBarHook`：21:00–04:00 隐藏左侧时钟，抄书模式右侧 `system_icon_area` 全空，退出/Home/强杀 15s 看门狗均恢复；Vector DB 已加 `com.android.systemui`（4 项）；④ 真机 0.8.4 / versionCode 16，APK 214415B，md5 `CFEFFCD6…`，sha256 `BB325D42…`；日志保持 7701ms、快淡回调 328ms，5 帧 alpha `1.00/1.00/0.68/0.23/0.00`；04:00 后进入抄书截图左上 `4:00` 可见、右上全空，退出 04:01 右上图标全恢复；store md5 `8aa414fb…` 未变。设计结论：久看不累选候选三（彩度 7.7 vs 11.2，低 31%，更中性略暖少蓝调；亮度/对比几乎相同）。最新看：`README.md` 第 26 节、`验证报告-第十四轮-20261231.md`、evidence 191–198。
>
> **2026-12-31 03:32 更新（v0.8.3 / 抄书证道）**：【清空抄书记录】改为进入抄书后完整保持 2.7 秒，再用 0.3 秒快速淡出并 GONE（`CLEAR_BUTTON_HOLD_MS=2700L` + `CLEAR_BUTTON_FADE_MS=300L`，`MAIN.postDelayed → runClearButtonFadeOut()`）。真机 0.8.3 / versionCode 15，APK 211983 字节 sha256 `eb3e290d…`；日志保持 2711ms、快淡 331ms（含末帧回调），7 帧色差 1.00×4→0.718→0.168→0（evidence 182–190）。测试用贝壳当前进度 store `102fc1ee…` 未改动（备份 `v083\store-before.json`）。设计结论：久看不累选候选三 荔枝雾粉 `#F8E3E6`。最新看：`README.md` 第 25 节、`验证报告-第十三轮-20261231.md`。
>
> **2026-12-31 03:22 更新（v0.8.2 / 抄书证道）**：【清空抄书记录】按钮在进入抄书状态后 3 秒内线性渐隐（`CLEAR_BUTTON_FADE_MS=3000L`，`onAttachedToWindow → startClearButtonFade()`，结束 `GONE` 且不再拦截触摸；退出再进重新计时）。真机 0.8.2 / versionCode 14，APK 211751 字节 sha256 `f0ba0653…`，日志实测 2999ms，5 帧色差 1.00→0.73→0.45→0.17→0（evidence 172–181）；贝壳真实 store `58b32626…` 未动。四款「青春粉」并列对比图 `v081\compare-bg-4-v081.png` 已用上传地址重新交付（等贝壳 4 选 1）。最新看：`README.md` 第 24 节、`验证报告-第十二轮-20261231.md`。
>
> **2026-12-31 03:15 更新（v0.8.1 / 抄书证道）**：① 按 Vox 1.4.0 源码（tag 1.4.0）查清底色链：`durConfig.bgStr/bgType → ReadBookViewModel.buildStyleConfig() → uiState.styleConfig → ReadBookRouteScreen L609-632 → ReaderCanvasSurface L1045 整屏 .background(backgroundColor)`；v0.8.1 抄书时在内存临时改 `durConfig.bgStr/bgType` 并调 `bx.ay.R()`，退出还原，四候选真机图整屏同色（header=body=bottom），旧 160px 渐变只作兜底（evidence 162/163/171）。② 四款抄书底色候选并列图 `v081\compare-bg-4-v081.png`（evidence 157，等贝壳 4 选 1）：樱花牛奶 `#FFE2EA`（默认/我的首选）、白桃汽水 `#FFE5D6`、荔枝雾粉 `#F8E3E6`、莓果奶霜 `#FFD6E1`。③ 修「暖暖的晨曦」满行带错删字后 review 不复位 → 补满自动进下一行、单次整句溢出 carry（evidence 164–168，中文整句单次 commit 仍待真实输入法确认）。最新看：`README.md` 第 23 节、`验证报告-第十一轮-20261231.md`、evidence 157–171。APK：211279 字节，sha256 `acd978f3…`（0.8.1 / versionCode 13）。
>
> **2026-12-31 02:20 更新（v0.7.0 / 抄书证道）**：修「满行带错字（review=true）被退格回到后再按空格/回车/符号都不前进、只有『继续』能进」——行尾多输任意字符即自动进下一行、多余 1 字丢弃不 carry（`CopyOverlay.onEditorTextChanged`，证据 149–156）；四候选「韵味紫」并列对比图 `v070\compare-purple-4.png`（evidence 149，等贝壳 4 选 1）。原文 #7B2CBF（候选1，当前装机）、呼吸 2.0s、行距 2 倍、抄对隐藏原文均未改。最新内容看：`README.md` 第 22 节、`验证报告-第十轮-20261231.md`、evidence 149–156。APK：210035 字节，sha256 `ad97ef46…`（0.7.0 / versionCode 11）。
>
> **2026-12-31 02:06 更新（v0.6.0 / 抄书证道）**：本索引正文是 2026-12-22 v0.1.2 交接时的快照。之后模块应用名改为「抄书证道」（包名 `com.seashell.legadocopy` 不变），已适配 Legado Vox **1.4.0 / 10028**，新增「清空抄书记录」按钮（v0.2.0，见 `README.md` 第 15 节、`验证报告-第四轮-20261230.md`）；v0.3.0 做了配色反转 + 点击定位/呼吸光标 + 行中补字修复 + 楠木树脂凤凰图标（第 16 节、`验证报告-第五轮-20261230.md`、evidence 97–109）；v0.4.0 把配色改回（原文墨色×80%、抄对墨黑、抄错=中国红、光标保持中国红）、光标变短并按整行包络居中、呼吸加快到 1.2s / 最低 0.4、行距改为本对 1×advance + 对间 1.5×advance（段首大行距对等比缩、仍 2 对/页），并新增 root 后台诊断守护 `legadocopy_watch`（120s 心跳、异常快照、可 stop、7 天自动过期）；v0.4.1（自查轮）修了键盘显隐/切换输入法重排后光标被弹回行尾、CopyStore.saveNow 写序竞态，把光标呼吸改为 ~20fps 步进（抄书静止 CPU 从 28–44% 降到 11–15%，未归零）；v0.5.0 原文改满红（实测 `0xE60012`）、行距 1:2 等比缩仍 2 对/页、抄对的字上方对应原文消失；v0.5.1 原文试色 `#EF21A7`；**v0.6.0（最新）** 原文改「韵味紫」四个候选（紫罗兰 `#7B2CBF`（当前装机默认）/皇家紫 `#6A0DAD`/葡萄紫 `#6F2DA8`/紫藤 `#9B59B6`，等贝壳选），光标呼吸 1.2s(50次/分) → **2.0s（30 次/分）**，错字与光标仍中国红。最新内容看：`README.md` 第 19–21 节、`验证报告-第八轮-20261231.md`、`验证报告-第九轮-20261231.md`、`../evidence/130`–`148`、`../watch/`。APK：209931 字节，sha256 `072bd9ed…`（0.6.0 / versionCode 10）。

**交接根目录（唯一入口）**
```
C:\Users\Administrator\Doubao\chats\2026-12-22\new-chat-1\copy-mode\handoff
```
`file:///C:/Users/Administrator/Doubao/chats/2026-12-22/new-chat-1/copy-mode/handoff/`

接手的 AI 请按此顺序读：`INDEX.md`（本文件）→ `README-交接.md` → `MAPPING.md` → 需要细节时再进 `module-src\` 和 `evidence\`。

---

## 一、根目录内文件（全部为实体文件，可直接打开）

| 资产 | 类型 | 说明 |
|---|---|---|
| `README-交接.md` | 文档 | **主文档**。需求口径 12 条、三层架构、构建命令、安装与 Vector 作用域、32 项已验证清单、未完成项、15 条踩坑、新机迁移流程、下一轮建议 |
| `验证报告-接管轮-20261222.md` | 文档 | **2026-12-22 晚接管轮验证报告**：Vector 可见性、作用域 UI、仅选阅读 APP 失效、三作用域+重启成功、新机全新安装模拟、未完成项 |
| `MAPPING.md` | 文档 | **真机 1.2.0 混淆映射表**。类/字段/方法 Hook 点 + 与源码模型的对应关系。改 Hook 前必读 |
| `Legado抄书-0.1.0-release.apk` | 产物 | 旧版（有背景变深/对齐/退格 bug，勿再安装）（30795 字节，sha256 `e7d736ba…`） |
| `LegadoCopy-0.1.2-release.apk` | 产物 | **当前版**（35387 字节，sha256 `8edc3927…`），在 0.1.1 基础上修复：输入超格余字带到下一行、暂停不再退出抄书、退出/再进入回到上次抄写位置与所在页 |
| `LegadoCopy-0.1.1-release.apk` | 产物 | 上一版（33563 字节，sha256 `cb2a9c91…`），含推荐作用域、背景/对齐/退格修复 |
| `验证报告-第二轮-20261222.md` | 文档 | **第二轮修复与真机复测**：推荐作用域、背景色、对齐、透明度、输入后退格/自动前进/回退修改，证据 49–66 |
| `验证报告-第三轮-20261222.md` | 文档 | **第三轮修复与真机复测（v0.1.2）**：输入超格携带、抄书模式防误退（熄屏/切应用/弹窗/电源）、退出落在抄写页、再进入跳回 `lastLineKey` 所在页，证据 67–75 |
| `ref-KeyCombinationManager.java` | 参考源码 | 手机 `services.jar` 里的系统组合键管理器反编译，系统侧 Hook 依据 |
| `module-src\` | 源码 | 模块完整工程副本（`src\`、`app-build.gradle`、`root-build.gradle`、`settings.gradle`、`gradle.properties`、`libs\xposed-api-stub.jar`、`xposed-stub-src\`） |
| `evidence\` | 截图 | 01–27：上一轮关键证据；28–48：接管轮新增（Vector UI 流程、场景 A/B、日志与清单）；49–66：第二轮（推荐作用域、背景 `#FFC3C2`、透明度/对齐像素测量、退格修复、输入行为）；67–75：第三轮（豆包候选/逗号提交不丢字、超格余字带下一行、熄屏保持、退出落在抄写页、再进入跳回上次位置） |
| `raw-screenshots\` | 截图 | 110 个原始素材（png/xml/json），开发全过程未筛选，找细节证据用这里 |
| `assets\` | 目录联接 | 指向项目其他真实目录（见下表），不占额外空间，路径可直接使用 |

## 二、`assets\` 下的目录联接（指向真实资产）

| 联接名 | 实际路径 | 内容 |
|---|---|---|
| `probe-反编译与真机APK` | `...\copy-mode\probe` | `legadovox.apk`（真机 1.2.0）、`services.jar`、`actual-raw\`（**运行时字段名唯一依据**）、`actual-full\`（含自动别名，仅阅读）、`KeyCombinationManager.java`、`PhoneWindowManager.java` |
| `legado源码` | `...\legado-vox\repo` | 上游源码克隆，分支 `copy-mode-source`，基于 tag `1.2.0`；仅作行为蓝图，未改主分支 |
| `webdav备份` | `...\legado-vox\webdav_backup` | `backup2026-09-05 / 11-30 / 12-18.zip` 及各自解包目录 |
| `手机配置备份` | `...\legado-vox\phone_backup` | `settings.preferences_pb`、`readConfig.json`、`themeConfig.json`、`shareReadConfig.json` |
| `模块源码工程` | `...\copy-mode\module` | **可构建的工作版工程**（含 `app\build\outputs\apk\release\`）；与 `module-src\` 内容一致，前者是副本、后者是原工程 |

## 三、不在交接目录内但必须知道的绝对路径

| 用途 | 绝对路径 |
|---|---|
| ADB 可执行文件 | `F:\D\10-工具\platform-tools\adb.exe`（真机序列号 `32ae2fcf`） |
| JDK 17 | `C:\windows软件编译\jdk17` |
| Android SDK | `C:\windows软件编译\android-sdk` |
| Gradle 8.7 | `C:\Users\Administrator\.gradle\wrapper\dists\gradle-8.7-bin\bhs2wmbdwecv87pi65oeuq5iu\gradle-8.7\bin\gradle.bat` |
| 真机抄写数据 | `/data/data/io.github.autsunset.legadovox/files/legado_copy/*.json`（需 Root 读取） |
| 手机端模块目录 | `/data/adb/modules/` / Vector CLI：`/data/adb/modules/zygisk_vector/cli` |
| 打包好的压缩包（发给外部） | `...\copy-mode\Legado抄书-交接包-20261222.zip` |

## 四、一分钟上下文（不读长篇也能开工）

- 目标：`io.github.autsunset.legadovox`，真机版本 1.2.0 / versionCode `10023`。
- 本模块：`com.seashell.legadocopy`「Legado抄书」，Xposed 入口 `CopyModule`，当前 versionName 0.1.2 / versionCode 3（sha256 `8edc3927…`）。
- 形态：**独立 Xposed 模块**，不改 Legado 本体，Root + Vector v2.2 保留。
- 触发：阅读页「电源键+音量减」进入/退出抄书；其他页面照常截屏。
- 核心难点：真机 APK 被 R8 混淆，**必须**用 `probe\actual-raw` 的原始混淆名，反编译器自动别名运行时无效。
- 已生效状态：手机上当前版本可用，原有 22 项 + 接管轮新验证（证据 28–48）。
- **作用域结论（实测）**：只勾「阅读 Vox」无效（组合键仍是 MIUI 截屏）；必须同时勾 `io.github.autsunset.legadovox` + `android`（Android 系统）+ `system`（System Framework）→ 应用 → 软重启/重启。管理器作用域页需先在“筛选”里打开「系统应用」才看得到后两项；全新安装模块默认停用，要先开模块开关。
- **v0.1.1 推荐作用域（实测）**：模块已声明 `xposedscope`（arrays.xml 三项）；全新安装 → 开模块开关 → 点搜索栏右侧「选择」→ 「使用模块建议的范围」→ 自动勾选三项带“此模块请求的应用”→ 应用 → 软重启，即可用（证据 49–53）。
- **v0.1.2 行为修复（实测）**：输入法整句提交超格时多余字符不再丢，带到下一行（`line overflow: kept=7, carry=5`）；`onPause`（熄屏/弹窗/切应用/插电）不再退出抄书，只认电源+音量减；退出时阅读器落在当前抄写行所在页；退出后翻走或重启再进入，按 `lastLineKey` 跳回上次抄写页（证据 67–75）。
- 最大风险点：混淆映射强绑定 1.2.0(10023)；系统侧依赖 MIUI 的 `PhoneWindowManager`/`KeyCombinationManager` 方法，换 ROM/新机需重核（同机全新安装模拟已通过）。

## 五、给接手方的硬约束（别违背）

1. 不准改/重打包 Legado APK，只能外挂模块。
2. 不准把调试用的外部输入广播（原 `QA_INPUT`）加回来。
3. 中文功能验证不能用 `adb shell input text`，必须点屏幕键盘。
4. MIUI 安装模块用 `su 0 -c "pm install -r ..."`，普通 `adb install` 会被取消。
5. 抄写数据不得写进原书文件，不得做云同步。
