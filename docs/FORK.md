# Matchout 维护说明

## 上游同步

当前选择性适配 [v0.6.4](https://github.com/shiaho777/LogSleuth/releases/tag/v0.6.4)（`dc697c8f8d434e3214afe1f653dd04f318aa7aaf`），versionCode 22。已审查 v0.6.2 至 v0.6.4（含 v0.6.3）。同步三键导航栏在应用与系统深浅主题不一致及横屏时的对比度修复，保留 MCP 悬浮按钮的跳转与防重复导航。Termux 桥接仅更新版本号。

后续从 v0.6.4 比较新增改动。Mochi 渲染仍以 v0.6.2 为准，保留原有测量保护，暂缓 v0.6.3 的 Surface 重绑定和 v0.6.4 的模糊、液态指示器及阴影改写。若后续更新涉及这些路径或依赖上述补丁，须从 v0.6.2 复核累积差异并重新评估。验收时检查横竖屏、深浅主题交叉组合、手势与三键导航切换，以及从 MCP 悬浮按钮返回应用。

[升级前的 0.6.2 源码](https://github.com/Matchout/LogSleuth/tree/007b889a9ff8f25c2880fc745329cba3f92f7ebd) · [原签名构建](https://github.com/Matchout/LogSleuth/actions/runs/52182041031)。回退前请先导出重要会话。

上一适配版本 [v0.6.2](https://github.com/shiaho777/LogSleuth/releases/tag/v0.6.2)（`8695bd4b76f45d803808cfb606a06164bcbe8083`），versionCode 20。保留 P1、P4、按来源失效的规则缓存、转场暂停发布和高频批处理。暂停使用双端队列，重复暂停仅统计新一轮的匹配行。保存和清空按打开选择器时的范围执行。升级 Mochi 前须复核根构建脚本的测量保护及真机回弹测试。

[0.6.1 升级前源码](https://github.com/Matchout/LogSleuth/tree/rollback/2dc038b) · [原签名构建](https://github.com/Matchout/LogSleuth/actions/runs/51971650595)。旧版版本号较低，请在升级前导出重要会话。

上一同步版本 [v0.6.1](https://github.com/shiaho777/LogSleuth/releases/tag/v0.6.1)（`3c2e3e96b5d18d40de7aa8a4cf8134a159fa5733`），versionCode 19。默认采用青绿色。Android 12 及以上可在「设置 → 应用偏好 → 动态取色」恢复系统配色。录制和 MCP 悬浮窗都跟随主题。

[升级前源码](https://github.com/Matchout/LogSleuth/tree/rollback/8990e69) · [0.6.0 性能版原构建](https://github.com/Matchout/LogSleuth/actions/runs/51966722055)。升级后旧包版本号更低，普通覆盖安装可能会被拒绝，请先导出重要会话。

新正式版本从当前 main 新建独立分支，按上次适配的上游提交比较差异。保留定制与固定签名工作流，更新本节的上游版本及完整提交。每个版本只维护一个兼容 PR。定时任务按实际差异分级处理。

- 纯文档和截图更新直接跳过，不通知。
- 低风险配色、翻译、局部修复或保持行为的性能优化由任务审查。检查全部通过且提交未变时，自动合入已审查的 PR，验证 main 构建的签名并提供 GitHub 下载链接。
- 涉及权限、认证、协议、日志引擎重构、签名与工作流、破坏性迁移或重大交互变化时，先向用户说明影响并等待确认。混合风险、定制冲突或无法判断的变更同样处理。

定时更新不自动发布 Release。不要移动已发布的稳定标签。

## 0.6.4 性能优化

本轮保持 0.6.4（22）与固定签名。升级前为 [a3183ec](https://github.com/Matchout/LogSleuth/tree/rollback/a3183ec)，可下载[原签名产物](https://github.com/Matchout/LogSleuth/actions/runs/52994241374/artifacts/18341692399)。如需回退，先导出重要会话并停止录制和 MCP。

- P5、P6、P7 使用双端队列和增量补齐。切页期间只维护剩余条数，整批淘汰、换源、重筛或清空后可以完整替换。手动暂停独立于页面可见性。
- P9、P10 复用可启动应用集合和近期时间格式化结果。仅实时快捷筛选短时复用本地 UID，包变动、换源或返回页面会让缓存失效。
- P8、P11 实时搜索仅匹配新增行，替换列表或更改查询时重建。滚动条与计数在变化时刷新，保留原有节流间隔。
- P12 实时上下文按来源截取邻近行。无筛选第一页只取所需行和一条分页预读，游标及过滤查询保持完整快照。录制、崩溃和导出继续使用原有数据路径。

真机对照时使用相同的来源、日志流量和缓冲容量。检查满缓存反复切页、停留在旧行、暂停与恢复、大小写切换、筛选和选区，核对 MCP 分页、上下文及录制连续性。CI 无法证明设备帧耗时或耗电改善。

### 第三阶段（P13、P14）

回退点为 [59e1ea3](https://github.com/Matchout/LogSleuth/tree/rollback/59e1ea3)，可下载[原固定签名构建](https://github.com/Matchout/LogSleuth/actions/runs/52999308474/artifacts/18343842558)。两版均为 0.6.4（22），回退前先停止录制和 MCP，导出重要会话。

- P13 在原始字符串内匹配日志字段，直接读取常用数字。每个线程复用一个公历对象，逐条重新读取默认时区并按传入时间推断年份。保留原有跨年阈值和多行拼接规则。
- P14 计算 UTF-8 字节数时省去正常文本的临时字节数组。遇到未配对代理字符时仍使用平台编码器。文件格式、每 64 条刷盘、大小判断位置、缺口补记和写入异常处理保持原样。
- 回归测试对照旧解析器和实际 UTF-8 输出。真机验收时核对高流量录制、暂停恢复、中文和表情、多行堆栈、达到上限时的末条记录及重新打开的会话。第四阶段 Mochi 渲染改动继续暂缓。

## 版本和安装

| 用途 | 提交 | 产物 |
| --- | --- | --- |
| 稳定基线 | [e12e117](https://github.com/Matchout/LogSleuth/commit/e12e11715a7df47829608ac952c7df81fb99d03d) | [固定签名 APK](https://github.com/Matchout/LogSleuth/releases/download/stable-0.6.0-e12e117/LogSleuth-0.6.0-e12e117.apk) · [校验文件](https://github.com/Matchout/LogSleuth/releases/download/stable-0.6.0-e12e117/SHA256SUMS) |
| 上一版 | [rollback/99cca9d](https://github.com/Matchout/LogSleuth/tree/rollback/99cca9d) | [原构建](https://github.com/Matchout/LogSleuth/actions/runs/51942088256) |

两版均为 0.6.0（versionCode 18）。稳定版使用原始 [Actions 产物](https://github.com/Matchout/LogSleuth/actions/runs/51963017530)。APK SHA-256 为 `4793c8b3c53dfc88a7491aefe44195e5eda9d18d658989043034d5f3dbda8056`。

回退前先导出重要会话，关闭 MCP。旧版保留固定地址，缺少独立悬浮窗和转场优化。旧构建产物受 Actions 保留期限制。过期后可从回退分支恢复至维护分支，通过 PR 校验后在 main 用相同密钥构建。不要移动基线标签、重写回退分支或提交密钥。

## 验收边界

用户已确认固定地址与独立悬浮按钮可用。没有长时间息屏、后台存活率或帧耗时数据。测试时关闭录制悬浮控件以避免干扰，分别测试动态地址、固定地址、手动重置、悬浮权限拒绝及停止服务。检查高流量切页、手动暂停、搜索命中和正在录制的会话。测试日志中勿附完整 MCP 地址。

## 构建与发布

- 在本 Fork 发起 PR。CI 运行桥接测试、资源校验、单元测试、Lint 和调试构建，可手动重跑。功能分支不再重复跑 push CI。文档站在相关 PR 或手动触发时构建验证，不自动部署 Pages 或 Maven。
- 主分支代码变更触发 Signed LogSleuth。仅文档修改无需打包。手动构建请选择 main。唯一密钥为仓库 Secret `SIGNING_KEY`，请独立保存。证书 SHA-256 为 `cf25fde653b1f183bbb96eeed8896abfdfdb02157c586c3726a144ecbade1c20`。不一致时停止发布。
- 仅发布经过确认的构建。核对运行对应的完整提交、压缩包摘要和 apksigner verify --verbose --print-certs 输出。为该提交创建独立 stable 标签，附原始 APK 和 SHA256SUMS。下载复核后再更新基线。上游 v 标签发布任务在本 Fork 禁用。
- 同步上游时先在独立分支比较差异，逐项核对 MCP 地址、悬浮窗生命周期、列表同步与签名。保留上游署名与许可证。未经确认不向上游发布内容。
