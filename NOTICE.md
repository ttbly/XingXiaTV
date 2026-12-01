# NOTICE

本项目是以下开源项目的衍生作品，各组件的版权归其原作者所有，原文许可证随附于仓库。

## 主要上游

- **FongMi/TV** — https://github.com/FongMi/TV
  Copyright (c) FongMi and contributors. License: GNU General Public License v3.0
  （全文见 `LICENSE-GPL-3.0.md`）。本项目的底座：应用框架、双端界面（leanback/mobile）、
  播放器、直播、弹幕、DLNA、记录同步、爬虫加载器（catvod / chaquo / quickjs / nodejs / thunder）等。

- **Summer TV** — https://github.com/10000ge10000/Summer-Tv
  Copyright (c) 10000ge10000 and contributors. License: GNU Affero General Public License v3.0
  （全文见 `LICENSE`）。本项目移植其以下技术实现（保留原文件版权头）：
  - `util/hls/PlaylistFilter`、`util/hls/HlsAdRules`（HLS 强证据去插播广告）及其单元测试
  - `util/SiteQualityStore`、`util/WorkExclusionStore`、`util/EpisodeMatcher`（本机质量统计与错配排除）
  - `util/SourceRanker`、`util/EpisodeMatcher`、`util/media/VideoQuality`（质量排序基础，已移植）
  - `util/StreamProbe` 等探源优选相关实现（第二期引入，以源码文件头为准）

- **CatVodTVOfficial/TVBoxOSC** — https://github.com/CatVodTVOfficial/TVBoxOSC
  与 **takagen99/Box** — https://github.com/takagen99/Box
  上述两个底座共同的源头项目，AGPL-3.0。部分代码经 FongMi/TV 与 Summer TV 两条线分别演进后进入本项目。

## 合并许可说明

GPL-3.0 第 13 条允许与 AGPL-3.0 作品合并；合并后的整体以 AGPL-3.0 发布（见 `LICENSE`）。
各源文件内的原版权与许可声明均予保留，如与本文件表述有出入，以源文件头为准。

## 第三方组件

随底座引入的第三方库（Media3/ExoPlayer、OkHttp、Gson、Glide、NanoHTTPD、QuickJS、
Chaquopy、mpv 等）各自遵循其原始许可证，清单以各库的官方发布为准。

其中 app/libs 下的 lib-*.aar 为 FongMi 定制版 Media3（含 mpvplayer、ffmpeg 解码器等）
的预编译产物：FongMi/TV 上游仓库以 .gitignore 排除了这些文件，其公开重建仓库
kukuqi666/TVboxOSC 将其完整收录，本项目自该仓库取回同一批文件以保证可复现构建。
Media3 本体遵循 Apache-2.0，FongMi 的定制部分随本项目遵循 AGPL-3.0。
