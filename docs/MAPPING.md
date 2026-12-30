# 真机混淆映射表（Legado Vox 1.4.0 / versionCode 10028，2026-12-30 更新）

> 依据：手机实际安装 APK。反编译器自动生成的字段别名（如 `f9171i`、`f36743b`）在运行时**无效**。
> 必须使用本表里的原始混淆名。1.4.0 反编译产物：`copy-mode\probe\actual-raw-140\sources`，单类带 bad-code：`copy-mode\probe\sb-only\sources\bx\sb.java`；源码对照：`legado-vox\repo-1.4.0`（tag 1.4.0）。
> 1.2.0 的映射见文末「历史映射」，仅在回装旧包时参考。

## 阅读器侧（进程：io.github.autsunset.legadovox）— 1.4.0

| 用途 | 混淆名 | 关键成员 |
|---|---|---|
| 阅读控制器 | `bx.sb` | 字段 `a` = Activity（`o.i`），`b` = `bx.ay`（ReadBookViewModel），`c` = `bx.a10`（ReaderSessionViewModel），`d` = routeBookUrl |
| 阅读会话 | `bx.a10` | 字段 `Z` = `bx.v00` UI 状态，`X` = 另一 StateFlow；`e(bx.p00)` 发布背景 |
| UI 状态 | `bx.v00` | 字段 `a` = 页面窗口 `mt.t`，`b` = paginationError，`c` = 背景 `bx.p00`，`d` = redrawRevision；位掩码 14 = pageWindow + redraw |
| 背景状态 | `bx.p00` | `a` Drawable，`b` meanColorArgb，`c` revision |
| 页面窗口 | `mt.t` | 字段 `a` prev、`b` current、`c` next、`d` nextPlus |
| 页面 | `mt.p` | `a` 页ID（`mt.r`）、`b` 章节标题、`c` 文本、`d` 宽、`e` 高、`f` 内容顶、`g` 内容底、`h` 文字元素列表、**`s` = isPlaceholder（1.4.0 新增「加载数据中…」占位页标记）** |
| 页 ID | `mt.r` | `a` 章节索引、`b` 页码 |
| 文字元素 | `mt.i` | `a` 边界、`b` 基线、`c` 文本、`d` 样式、`i` 章节内位置（chapterPosition）、`p` 字形横向偏移 |
| 文字边界 | `mt.u` | `a` 左、`b` 上、`c` 右、`d` 下 |
| 文字样式 | `mt.y` | `a` 颜色、`b` 字号、`c` 字体路径、`d` 字重、`e` 斜体、`m` 字体族、`v` 回退色 |
| 阅读 ViewModel | `bx.ay` | `L(bx.gq)` = onIntent：`instanceof bx.yp`（ToggleMenu）、`instanceof bx.qj`（OpenChapterResult） |
| OpenChapterResult | `bx.qj` | 构造 `(int index, int chapterPos, boolean fromInternalLink)`；字段 `f9033a`=index、`f9034b`=chapterPos、`f9035c`=fromInternalLink；处理 = `tv.v1.p0(index,pos)` + `tv.v1.V(...)` |
| 当前书籍 | `tv.v1` | 静态字段 `Y`（`getBookUrl()` / `getName()` 可用） |

### 方法 Hook 点（1.4.0）

| 行为 | 位置 | 说明 |
|---|---|---|
| 阅读器 attach | `bx.sa.invoke`，`i == 2` | `onComposeRendererAttached`，字段 `X` = 控制器；置 `tv.v1.f53583h0 = sb`（registerRender）、调 `sb.M()`/`sb.J(null,false)`，返回 `a2.u0(sb,7)` |
| 渲染器 dispose | `a2.u0.a`，`a == 7` | 对象字段 `b` == 控制器时 detach（`DisposableEffect onDispose`） |
| 页面发布 | `bx.sb.i0(mt.t)` | `updateReaderPageWindow`：读 `this.C`（StateFlow）并 `d2Var.r(null, tVar)`，同步更新 session `a10.Z`/`a10.X`；旧名 `h0` 已不存在（ReaderHook 先试 `i0` 再回退 `h0`） |
| 背景发布 | `bx.a10.e(bx.p00)` | 背景变化 |
| 跳章节 | `bx.ay.L(bx.qj)` | 构造 `bx.qj(chapterIndex, chapterPos, false)` 发给 `controller.b` 的 `L(bx.gq)` |
| 菜单切换 | `bx.ay.L(bx.gq)` 内 `bx.yp` | 覆盖层存在时 `setResult(null)` 吞掉 ToggleMenu（旧版 `bx.sb.a0()` 已无） |
| 原阅读器翻页 | `bx.sb.h(cx.a, mt.r)` | 方向类 `cx.a`：静态 `X`=PREV，`Y`=NEXT；返回值 `mt.t` |
| 整路由 dispose | ~~`vy.x2.a`~~ | 1.4.0 的 `vy.x2` 已是无关的 MainActivity 标志重置 lambda，**不要 hook** |

## 系统侧（进程：android / system_server）— 两版相同

| 用途 | 类 / 方法 | 说明 |
|---|---|---|
| 初始化取 Context | `com.android.server.policy.PhoneWindowManager#init` | 参数里的 Context 用于注册接收器、发广播 |
| 截屏和弦拦截 | `PhoneWindowManager#interceptScreenshotChord(int,int,long)` | `type==1 && source==1` 时取消待发截屏 |
| 组合键管理 | `com.android.server.policy.KeyCombinationManager#interceptKey(KeyEvent,boolean)` | 自行维护电源+音量下的组合状态 |
| 按键消费判定 | `KeyCombinationManager#isKeyConsumed(KeyEvent)` | 组合期间返回 true |
| 电源键拦截判定 | `KeyCombinationManager#isPowerKeyIntercepted()` | 组合期间返回 true，避免熄屏 |
| 拦截超时 | `KeyCombinationManager#getKeyInterceptTimeout(int)` | 读 `mDownTimes`（SparseLongArray），把超时压到 down+150ms |
| 取消待发截屏 | `PhoneWindowManager#cancelPendingScreenshotChordAction()` | 反射调用 |

## 与源码模型的对应关系（1.4.0）

| 源码（io.legado.app.feature.reader.core.model 等） | 真机混淆 |
|---|---|
| `ReadBookController`（ReadBookController.kt：603 onComposeRendererAttached、626 updateReaderPageWindow、864 publishReaderPageWindow、2889 toggleMenu、3020 completeComposePageTurn） | `bx.sb` |
| `ReaderPageId(chapterIndex, pageIndex)` | `mt.r` |
| `ReaderRect` | `mt.u` |
| `ReaderTextStyle` | `mt.y` |
| `ReaderElement.Text` | `mt.i` |
| `ReaderPage`（含 isPlaceholder） | `mt.p` |
| `ReaderPageWindow` | `mt.t` |
| `OpenChapterResult` | `bx.qj` |
| `ToggleMenu` | `bx.yp` |
| ReadBookRouteScreen.kt:263 `DisposableEffect(controller)` | `bx.sa`（attach）/ `a2.u0`（detach） |

源码仅用于理解语义（页面发布、排版、菜单、翻页、章节流转），**不要**按源码类名直接 Hook。

---

## 历史映射：Legado Vox 1.2.0 / versionCode 10023（v0.1.x 使用，1.4.0 已失效）

| 用途 | 1.2.0 混淆名 | 1.4.0 对应 |
|---|---|---|
| 阅读会话 | `bx.u00`（`Z` UI 状态，`e(bx.i00)` 背景） | `bx.a10`（`Z` = `bx.v00`，`e(bx.p00)`） |
| UI 状态 | `bx.o00` | `bx.v00` |
| 背景状态 | `bx.i00` | `bx.p00` |
| 页面发布 | `bx.sb.h0(mt.t)` | `bx.sb.i0(mt.t)` |
| 页面 | `mt.p`（无占位标记） | `mt.p` + `s` isPlaceholder |
| 跳章节 | `bx.yx.L(bx.qj)` → `tv.v1.p0` | `bx.ay.L(bx.qj)` |
| 菜单切换 | `bx.sb.a0()` | `bx.ay.L` 吞 `bx.yp` |
| 整路由 dispose | `vy.x2.a` | 不适用 |
| attach / dispose / 翻页 / 书籍 | `bx.sa.invoke(i==2)` / `a2.u0.a(a==7)` / `bx.sb.h(cx.a,mt.r)` / `tv.v1.Y` | 相同 |