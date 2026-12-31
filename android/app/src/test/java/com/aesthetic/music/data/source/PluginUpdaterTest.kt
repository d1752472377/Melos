package com.aesthetic.music.data.source

import com.aesthetic.music.data.userapi.UserApiEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [PluginUpdater] 的纯逻辑单元测试：
 * 覆盖星海插件识别、旧域名迁移、版本接口 JSON 解析、vers.php 下载页两步提取（排除 MusicFree/APK/历史版本）、
 * 通用下载页提取以及语义化版本比较。
 */
class PluginUpdaterTest {

    @Test
    fun `星海插件可以通过名称或脚本特征准确识别`() {
        assertTrue(PluginUpdater.isXingHaiPlugin("星海音乐源", null))
        assertTrue(PluginUpdater.isXingHaiPlugin("自定义", "const SCRIPT_NAME = 'XingHaiMusicSource';"))
        assertTrue(PluginUpdater.isXingHaiPlugin("自定义", "version: '/lx/versionh2.php'"))
        assertFalse(PluginUpdater.isXingHaiPlugin("六音音源", "const API = 'https://sixyin.example/api';"))
    }

    @Test
    fun `星海域名提取会自动跳过已封禁旧域名并优先可用域名`() {
        val oldScript = """
            const URL_CONFIG = {
                domains: {
                    primary: 'yy.zddyr.top',
                    gdStudio: 'music-api.gdstudio.xyz'
                }
            };
        """.trimIndent()
        assertEquals(
            listOf(PluginUpdater.XINGHAI_ACTIVE_DOMAIN),
            PluginUpdater.extractXingHaiDomains(oldScript),
        )

        val futureScript = """
            const URL_CONFIG = {
                domains: {
                    primary: 'yy.next-xinghai.top'
                }
            };
        """.trimIndent()
        assertEquals(
            listOf("yy.next-xinghai.top", PluginUpdater.XINGHAI_ACTIVE_DOMAIN),
            PluginUpdater.extractXingHaiDomains(futureScript),
        )
    }

    @Test
    fun `提取脚本内 SCRIPT_VERSION 优先于元数据版本号`() {
        val script = "const SCRIPT_VERSION = 'v3.2.17';"
        assertEquals("v3.2.17", PluginUpdater.extractScriptVersion(script, "3.0.0"))
        assertEquals("3.2.23", PluginUpdater.extractScriptVersion("no version const", "3.2.23"))
    }

    @Test
    fun `解析星海版本接口的新版本与最新版本响应`() {
        val hasUpdateJson = """
            {
              "version": "v3.2.23",
              "changelog": "旧域名已被注册局封禁，必须更新到本版才能继续使用",
              "update_url": "https://yy.kxwa.top/lx/vers.php",
              "ip_query_url": "https://yy.kxwa.top/ip.php"
            }
        """.trimIndent()
        val info = PluginUpdater.parseXingHaiVersionResponse(hasUpdateJson)
        assertEquals("v3.2.23", info.version)
        assertEquals("https://yy.kxwa.top/lx/vers.php", info.updateUrl)
        assertTrue(info.changelog.contains("旧域名已被注册局封禁"))

        val upToDateJson = """
            {
              "message": "你已是最新版本",
              "update_url": null
            }
        """.trimIndent()
        val latest = PluginUpdater.parseXingHaiVersionResponse(upToDateJson)
        assertEquals("", latest.updateUrl)
        assertEquals("你已是最新版本", latest.message)
    }

    @Test
    fun `星海 vers_php 两步解析精准命中 LX 正式版并排除 App 与 MusicFree`() {
        val sampleHtml = """
            <!DOCTYPE html>
            <html lang="zh">
            <body>
            <h2>⚡ LX 星海插件</h2>
            <div class="sub-block">
              <div class="version-section">
                <h3>📦 正式版本 - v3.2.23</h3>
                <table>
                  <tbody><tr>
                    <td>xinghai-music-sourcev3.2.23.js</td>
                    <td>v3.2.23</td>
                    <td><a href="https://yy.kxwa.top/lx/xinghai-music-sourcev3.2.23.js" download>下载</a>
                        <button onclick="copyAddress('https://yy.kxwa.top/lx/xinghai-music-sourcev3.2.23.js')">复制地址</button></td>
                  </tr></tbody>
                </table>
                <details>
                  <summary>历史版本</summary>
                  <a href="https://yy.kxwa.top/lx/xinghai-music-sourcev3.2.17.js" download>旧版</a>
                </details>
              </div>
            </div>
            <h2>📱 星海音乐 App</h2>
            <a href="https://yy1.zddyr.top/lx/api/download.php?v=1.0.4" download>下载 APK</a>
            <h2>🎵 MusicFree 插件</h2>
            <a href="https://yy.kxwa.top/musicfree/qs/xinghai-music-source-qs-v1.3.0.js" download>下载 MF</a>
            </body>
            </html>
        """.trimIndent()

        val extracted = PluginUpdater.extractJsUrlFromHtml(
            html = sampleHtml,
            pageUrl = "https://yy.kxwa.top/lx/vers.php",
            pluginName = "星海音乐源",
            expectedVersion = "v3.2.23",
        )
        assertEquals("https://yy.kxwa.top/lx/xinghai-music-sourcev3.2.23.js", extracted)
    }

    @Test
    fun `通用下载页解析支持相对路径并跳过网页库脚本`() {
        val html = """
            <!DOCTYPE html>
            <html>
            <head><script src="/assets/jquery.min.js"></script></head>
            <body>
              <a href="/static/vendor.min.js">ignored</a>
              <a href="/releases/demo-lx-source-v2.1.0.js" download>下载插件</a>
            </body>
            </html>
        """.trimIndent()

        val extracted = PluginUpdater.extractJsUrlFromHtml(
            html = html,
            pageUrl = "https://plugins.example.com/download/index.html",
            pluginName = "demo",
            expectedVersion = "v2.1.0",
        )
        assertEquals("https://plugins.example.com/releases/demo-lx-source-v2.1.0.js", extracted)
    }

    @Test
    fun `无脚本直链的纯介绍网页返回 null 交给浏览器打开`() {
        val html = """
            <!DOCTYPE html>
            <html><body><a href="https://pan.example.com/s/abcdef">前往网盘下载</a></body></html>
        """.trimIndent()
        assertNull(
            PluginUpdater.extractJsUrlFromHtml(
                html = html,
                pageUrl = "https://example.com/update",
            )
        )
    }

    @Test
    fun `版本号语义化比较正确处理 v 前缀与多位数`() {
        assertTrue(PluginUpdater.compareVersions("v3.2.23", "v3.2.17") > 0)
        assertTrue(PluginUpdater.compareVersions("3.2.17", "v3.2.23") < 0)
        assertEquals(0, PluginUpdater.compareVersions("v3.2.23", "3.2.23"))
        assertTrue(PluginUpdater.compareVersions("1.10.0", "1.2.9") > 0)
    }

    @Test
    fun `从 LX updateAlert 构建更新通知保留直链与下载页信息`() {
        val plugin = SourcePlugin(id = "p1", name = "独家音源", version = "1.0.0")
        val directAlert = UserApiEngine.ScriptUpdateAlert(
            pluginId = "p1",
            log = "发现新版本 v1.2.0，修复网易云取链",
            updateUrl = "https://cdn.example.com/dujia-v1.2.0.js",
        )
        val notice = PluginUpdater.noticeFromLxAlert(plugin, directAlert)
        assertEquals("v1.2.0", notice.latestVersion)
        assertEquals("https://cdn.example.com/dujia-v1.2.0.js", notice.directJsUrl)
        assertTrue(notice.hasVersionDiff)

        val pageAlert = UserApiEngine.ScriptUpdateAlert(
            pluginId = "p1",
            log = "请前往下载页更新",
            updateUrl = "https://example.com/download.html",
        )
        val pageNotice = PluginUpdater.noticeFromLxAlert(plugin, pageAlert)
        assertEquals("", pageNotice.directJsUrl)
        assertEquals("https://example.com/download.html", pageNotice.updatePageUrl)
    }
}
