# 默认配置（应用预置，托管于本仓库）

- `default.json`：应用首次启动自动加载的默认点播配置（32 个站点、2 个解析接口）。
  内容以 Summer TV 的内置配置为蓝本整理，剥离了其服务端管理字段；爬虫 jar 为
  TVBox 生态通用的 dr_py 公开 jar（jsdelivr 托管，地址与 md5 在 `spider` 字段内）。
- `live.m3u`：默认直播列表（45 个经上游逐条测试的频道），源自 Summer TV 作者的
  iptv-api 仓库公开输出；EPG 与台标分别来自 Guovin/iptv-api 与 fanmingming 的公开服务。

这些文件由项目维护者自行维护，与任何第三方服务无关；使用者可在应用设置中
随时更换为自己的配置地址，本默认配置即不再生效。
