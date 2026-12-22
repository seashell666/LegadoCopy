# 真机混淆映射表（Legado Vox 1.2.0 / versionCode 10023）

> 依据：手机实际安装 APK。反编译器自动生成的字段别名（如 `f9171i`、`f36743b`）在运行时**无效**。
> 必须使用本表里的原始混淆名。字段名以 `probe/actual-raw` 为准，`probe/actual-full` 只能辅助阅读。

## 阅读器侧（进程：io.github.autsunset.legadovox）

| 用途 | 混淆名 | 关键成员 |
|---|---|---|
| 阅读控制器 | `bx.sb` | 字段 `a` = Activity，`c` = 会话 |
| 阅读会话 | `bx.u00` | 字段 `Z` = UI 状态；`e(bx.i00)` 发布背景 |
| UI 状态 | `bx.o00` | 字段 `a` = 页面窗口，`c` = 背景 |
| 页面窗口 | `mt.t` | 字段 `b` = 当前页 |
| 页面 | `mt.p` | `a` 页ID、`d` 宽、`e` 高、`f` 内容顶、`g` 内容底、`h` 文字元素列表 |
| 页 ID | `mt.r` | `a` 章节索引、`b` 页码 |
| 文字元素 | `mt.i` | `a` 边界、`b` 基线、`c` 文本、`d` 样式、`i` 章节内位置、`p` 字形横向偏移 |
| 文字边界 | `mt.u` | `a` 左、`b` 上、`c` 右、`d` 下 |
| 文字样式 | `mt.y` | `a` 颜色、`b` 字号、`c` 字体路径、`d` 字重、`e` 斜体、`m` 字体族、`v` 回退色 |
| 背景状态 | `bx.i00` | `a` Drawable、`b` 平均色 |
| 当前书籍 | `tv.v1` | 静态字段 `Y`（`getBookUrl()` / `getName()` 可用） |

### 方法 Hook 点

| 行为 | 位置 | 说明 |
|---|---|---|
| 阅读器 attach | `bx.sa.invoke`，`i == 2` | `onComposeRendererAttached`，字段 `X` = 控制器 |
| 渲染器 dispose | `a2.u0.a`，`a == 7` | 对象字段 `b` == 控制器时 detach |
| 整路由 dispose | `vy.x2.a` | 字段 `e` == 控制器时 detach |
| 菜单切换 | `bx.sb.a0()` | 覆盖层存在时取消（抄书模式点中央不弹上下栏） |
| 页面发布 | `bx.sb.h0(mt.t)` | 新窗口发布 |
| 背景发布 | `bx.u00.e(bx.i00)` | 背景变化 |
| 原阅读器翻页 | `bx.sb.h(cx.a, mt.r)` | 方向类 `cx.a`：静态 `X`=PREV，`Y`=NEXT |

## 系统侧（进程：android / system_server）

| 用途 | 类 / 方法 | 说明 |
|---|---|---|
| 初始化取 Context | `com.android.server.policy.PhoneWindowManager#init` | 参数里的 Context 用于注册接收器、发广播 |
| 截屏和弦拦截 | `PhoneWindowManager#interceptScreenshotChord(int,int,long)` | `type==1 && source==1` 时取消待发截屏 |
| 组合键管理 | `com.android.server.policy.KeyCombinationManager#interceptKey(KeyEvent,boolean)` | 自行维护电源+音量下的组合状态 |
| 按键消费判定 | `KeyCombinationManager#isKeyConsumed(KeyEvent)` | 组合期间返回 true |
| 电源键拦截判定 | `KeyCombinationManager#isPowerKeyIntercepted()` | 组合期间返回 true，避免熄屏 |
| 拦截超时 | `KeyCombinationManager#getKeyInterceptTimeout(int)` | 读 `mDownTimes`（SparseLongArray），把超时压到 down+150ms |
| 取消待发截屏 | `PhoneWindowManager#cancelPendingScreenshotChordAction()` | 反射调用 |

## 与源码模型的对应关系

| 源码（io.legado.app.feature.reader.core.model） | 真机混淆 |
|---|---|
| `ReaderPageId(chapterIndex, pageIndex)` | `mt.r` |
| `ReaderRect` | `mt.u` |
| `ReaderTextStyle` | `mt.y` |
| `ReaderElement.Text` | `mt.i` |
| `ReaderPage` | `mt.p` |
| `ReaderPageWindow` | `mt.t` |

源码仅用于理解语义（页面发布、排版、菜单、翻页、章节流转），**不要**按源码类名直接 Hook。
