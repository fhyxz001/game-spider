# Switch520 (game-spider)

原生 Android（Kotlin + Jetpack Compose）应用，专注于抓取与浏览 [Switch520 Switch游戏下载板块](https://www.gamer520.com/gameswitch)。

## 功能特性

- **Switch 专区列表**：瀑布流展示游戏封面、标签、标题与发布时间，支持下拉刷新与分页加载更多。
- **专区精准搜索**：仅在 Switch 板块（`cat=2`）内按关键词检索。
- **原站排序支持**：支持「发布日期」「修改时间」「评论数量」「随机」「热度」五种排序方式。
- **详情与黑金网盘下载区**：查看游戏简介与高清截图，支持点击复制解压密码 / 提取码 / 网盘链接，支持将网盘二维码一键保存到手机相册。
- **自动发布工作流**：每次推送提交都会通过 GitHub Actions 自动编译 APK 并发布到 GitHub Release。
