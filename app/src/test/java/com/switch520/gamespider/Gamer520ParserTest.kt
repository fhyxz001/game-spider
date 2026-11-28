package com.switch520.gamespider

import com.switch520.gamespider.data.Gamer520Parser
import com.switch520.gamespider.data.Gamer520Repository
import com.switch520.gamespider.model.DownloadKind
import com.switch520.gamespider.model.SortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Gamer520ParserTest {

    @Test
    fun buildListUrl_scopesStrictlyToGameswitchAndCat2() {
        assertEquals(
            "https://www.gamer520.com/gameswitch?order=date",
            Gamer520Repository.buildListUrl(page = 1, order = SortOrder.DATE, query = "")
        )
        assertEquals(
            "https://www.gamer520.com/gameswitch/page/3?order=hot",
            Gamer520Repository.buildListUrl(page = 3, order = SortOrder.HOT, query = "")
        )
        assertEquals(
            "https://www.gamer520.com/?s=Zelda&cat=2&order=modified",
            Gamer520Repository.buildListUrl(page = 1, order = SortOrder.MODIFIED, query = " Zelda ")
        )
        assertEquals(
            "https://www.gamer520.com/page/2?s=Zelda&cat=2&order=comment_count",
            Gamer520Repository.buildListUrl(page = 2, order = SortOrder.COMMENT_COUNT, query = "Zelda")
        )
    }

    @Test
    fun parseListPage_extractsCardsCategoriesAndPagination() {
        val sampleHtml = """
            <html><body>
            <div class="row posts-wrapper">
              <article id="post-6990" class="post post-grid">
                <div class="entry-media">
                  <a href="https://www.gamer520.com/6990.html">
                    <img class="lazyload" data-src="https://cdn.example.com/muse.jpg" src="data:image/gif;base64,R0lGODlhAQAB" alt="Muse">
                  </a>
                </div>
                <div class="entry-wrapper">
                  <header class="entry-header">
                    <div class="entry-meta">
                      <span class="meta-category">
                        <a href="https://www.gamer520.com/gameswitch" rel="category"><i class="dot"></i>Switch游戏下载</a>
                        <a href="https://www.gamer520.com/zhongwen" rel="category"><i class="dot"></i>中文</a>
                      </span>
                    </div>
                    <h2 class="entry-title"><a href="https://www.gamer520.com/6990.html">喵斯快跑|官方中文|NSZ|</a></h2>
                  </header>
                  <div class="entry-footer">
                    <ul class="post-meta-box">
                      <li class="meta-date"><time datetime="2026-11-28T06:00:42+08:00">5 小时前</time></li>
                    </ul>
                  </div>
                </div>
              </article>
            </div>
            <div class="numeric-pagination">
              <ul class="page-numbers">
                <li><span aria-current="page" class="page-numbers current">1</span></li>
                <li><a class="page-numbers" href="https://www.gamer520.com/gameswitch/page/2">2</a></li>
                <li><a class="page-numbers" href="https://www.gamer520.com/gameswitch/page/415">415</a></li>
                <li><a class="next page-numbers" href="https://www.gamer520.com/gameswitch/page/2">Next</a></li>
              </ul>
            </div>
            </body></html>
        """.trimIndent()

        val page = Gamer520Parser.parseListPage(sampleHtml, requestedPage = 1)
        assertEquals(1, page.items.size)
        val item = page.items.first()
        assertEquals("6990", item.id)
        assertEquals("喵斯快跑|官方中文|NSZ|", item.title)
        assertEquals("https://www.gamer520.com/6990.html", item.url)
        assertEquals("https://cdn.example.com/muse.jpg", item.coverUrl)
        assertEquals(listOf("中文"), item.categories)
        assertEquals("5 小时前", item.timeText)
        assertEquals(1, page.currentPage)
        assertEquals(415, page.totalPages)
        assertTrue(page.hasNextPage)
    }

    @Test
    fun parseDetailPage_extractsBdpDownloadsQrAndExcludesQrFromScreenshots() {
        val sampleHtml = """
            <html><body>
            <article>
              <header class="entry-header">
                <h1 class="entry-title">喵斯快跑|官方中文|</h1>
                <time datetime="2026-11-28">2026-11-28</time>
              </header>
              <div class="entry-content">
                <p><img src="https://cdn.example.com/shot1.jpg" /><br />
                <img src="https://cdn.example.com/shot2.jpg" /></p>
                <p><strong>下载在底部</strong></p>
                <p>节奏跑酷游戏推荐。</p>
                <div class="bdp-container">
                  <div class="bdp-header"><h3>| GAMER520 | 解压密码:laoquzhang.com |</h3></div>
                  <div class="bdp-grid">
                    <div class="bdp-card bdp-baidu">
                      <div class="bdp-card-title">百度网盘扫码</div>
                      <div class="bdp-qrcode-box">
                        <img src="https://api.qrserver.com/v1/create-qr-code/?size=150x150&#038;data=https%3A%2F%2Fpan.baidu.com%2Fs%2F1TEST%3Fpwd%3Dw5ng" />
                      </div>
                      <div class="bdp-pwd-box">提取码: <strong>w5ng</strong></div>
                    </div>
                    <div class="bdp-card bdp-quark">
                      <div class="bdp-card-title">夸克网盘扫码</div>
                      <div class="bdp-qrcode-box">
                        <img src="https://api.qrserver.com/v1/create-qr-code/?size=150x150&#038;data=https%3A%2F%2Fpan.quark.cn%2Fs%2F5ede9e" />
                      </div>
                      <div class="bdp-pwd-box">手机夸克App扫码</div>
                    </div>
                    <div class="bdp-card bdp-xunlei">
                      <div class="bdp-card-title">迅雷云盘</div>
                      <a href="https://pan.xunlei.com/s/VP7V5?pwd=xeje" class="bdp-btn">极速下载</a>
                    </div>
                  </div>
                </div>
              </div>
            </article>
            </body></html>
        """.trimIndent()

        val detail = Gamer520Parser.parseDetailPage(sampleHtml, "https://www.gamer520.com/6990.html")
        assertEquals("喵斯快跑|官方中文|", detail.title)
        assertEquals("laoquzhang.com", detail.unzipPassword)
        assertEquals(listOf("https://cdn.example.com/shot1.jpg", "https://cdn.example.com/shot2.jpg"), detail.screenshots)
        assertEquals(listOf("节奏跑酷游戏推荐。"), detail.descriptionParagraphs)
        assertEquals(3, detail.downloads.size)

        val baidu = detail.downloads[0]
        assertEquals(DownloadKind.BAIDU, baidu.kind)
        assertEquals("https://pan.baidu.com/s/1TEST?pwd=w5ng", baidu.targetUrl)
        assertEquals("w5ng", baidu.extractCode)

        val quark = detail.downloads[1]
        assertEquals(DownloadKind.QUARK, quark.kind)
        assertEquals("https://pan.quark.cn/s/5ede9e", quark.targetUrl)
        assertEquals("手机夸克App扫码", quark.note)

        val xunlei = detail.downloads[2]
        assertEquals(DownloadKind.XUNLEI, xunlei.kind)
        assertEquals("https://pan.xunlei.com/s/VP7V5?pwd=xeje", xunlei.targetUrl)
    }

    @Test
    fun parseDetailPage_fallsBackToWidgetPayWhenNoBdpContainer() {
        val sampleHtml = """
            <html><body>
            <article>
              <h1 class="entry-title">塞尔达传说 旷野之息</h1>
              <div class="entry-content">
                <p><img src="https://cdn.example.com/zelda.jpg" /></p>
                <p>海拉鲁冒险。</p>
              </div>
            </article>
            <aside class="widget-area">
              <div id="cao_widget_pay-4" class="widget widget-pay">
                <a href="https://www.gamer520.com/go?post_id=7702" class="go-downblank">立即下载</a>
                <span class="pwd">文件密码：<span class="copypaw" data-clipboard-text="11162">11162</span></span>
                <ul class="list-paybody"><li><span>最近更新</span><span>2026年02月18日</span></li></ul>
              </div>
            </aside>
            </body></html>
        """.trimIndent()

        val detail = Gamer520Parser.parseDetailPage(sampleHtml, "https://www.gamer520.com/7702.html")
        assertEquals("2026年02月18日", detail.updatedDate)
        assertEquals(1, detail.downloads.size)
        val dl = detail.downloads.first()
        assertEquals(DownloadKind.DIRECT, dl.kind)
        assertEquals("https://www.gamer520.com/go?post_id=7702", dl.targetUrl)
        assertEquals("11162", dl.extractCode)
        assertFalse(detail.screenshots.isEmpty())
    }
}
