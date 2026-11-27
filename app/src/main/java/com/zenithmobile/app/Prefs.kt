package com.zenithmobile.app

import android.content.Context
import android.content.SharedPreferences

/**
 * 全部可配置项的唯一来源。ConfigRepo 会把这里的值写进 ZenithProxy 的 config.json。
 */
object Prefs {

    private lateinit var sp: SharedPreferences

    fun init(ctx: Context) {
        sp = ctx.getSharedPreferences("zenith_mobile", Context.MODE_PRIVATE)
    }

    // ---- 目标 MC 服务器 ----
    var serverHost: String
        get() = sp.getString("server_host", "2b2t.org") ?: "2b2t.org"
        set(v) = sp.edit().putString("server_host", v.trim()).apply()

    var serverPort: Int
        get() = sp.getInt("server_port", 25565)
        set(v) = sp.edit().putInt("server_port", v).apply()

    // ---- 本机监听（手机 / 局域网 / VPN 都连这个端口）----
    var bindPort: Int
        get() = sp.getInt("bind_port", 25565)
        set(v) = sp.edit().putInt("bind_port", v).apply()

    // ---- 版本兼容 ----
    /** 目标服务器的 MC 版本，默认 1.21.4（代理原生支持，最稳） */
    var targetVersion: String
        get() = sp.getString("target_version", McVersions.DEFAULT) ?: McVersions.DEFAULT
        set(v) = sp.edit().putString("target_version", v).apply()

    /** true = 让 ViaVersion 自己嗅探（1.21.4 原生时推荐） */
    var autoProtocol: Boolean
        get() = sp.getBoolean("auto_protocol", true)
        set(v) = sp.edit().putBoolean("auto_protocol", v).apply()

    /** autoProtocol = false 时使用的协议号 */
    var protocolVersion: Int
        get() = sp.getInt("protocol_version", 769)
        set(v) = sp.edit().putInt("protocol_version", v).apply()

    /** ViaVersion 是否在 2b2t 上禁用（官方默认 true） */
    var disableViaOn2b2t: Boolean
        get() = sp.getBoolean("disable_via_2b2t", true)
        set(v) = sp.edit().putBoolean("disable_via_2b2t", v).apply()

    // ---- 账号 ----
    var accountType: String
        get() = sp.getString("account_type", "device_code") ?: "device_code"
        set(v) = sp.edit().putString("account_type", v).apply()

    var username: String
        get() = sp.getString("username", "") ?: ""
        set(v) = sp.edit().putString("username", v.trim()).apply()

    var email: String
        get() = sp.getString("email", "") ?: ""
        set(v) = sp.edit().putString("email", v.trim()).apply()

    var autoConnect: Boolean
        get() = sp.getBoolean("auto_connect", true)
        set(v) = sp.edit().putBoolean("auto_connect", v).apply()

    // ---- 性能 ----
    var maxHeapMb: Int
        get() = sp.getInt("max_heap", 512)
        set(v) = sp.edit().putInt("max_heap", v).apply()

    var keepAwake: Boolean
        get() = sp.getBoolean("keep_awake", true)
        set(v) = sp.edit().putBoolean("keep_awake", v).apply()

    // ---- jar 通道 ----
    /** 例如 java.1.21.4 */
    var releaseChannel: String
        get() = sp.getString("release_channel", "java.1.21.4") ?: "java.1.21.4"
        set(v) = sp.edit().putString("release_channel", v).apply()

    /** 例如 3.8.2+java.1.21.4 */
    var channelVersion: String
        get() = sp.getString("channel_version", "3.8.2+java.1.21.4") ?: "3.8.2+java.1.21.4"
        set(v) = sp.edit().putString("channel_version", v).apply()

    // ---- 一次性提示标记 ----
    fun getInstalledOnce(): Boolean = sp.getBoolean("flag_first_open", false)
    fun setInstalledOnce() = sp.edit().putBoolean("flag_first_open", true).apply()

    fun getBatteryAsked(): Boolean = sp.getBoolean("flag_battery_asked", false)
    fun setBatteryAsked() = sp.edit().putBoolean("flag_battery_asked", true).apply()

    // ---- Discord 机器人（ZenithProxy 原生支持）----
    var discordEnable: Boolean
        get() = sp.getBoolean("discord_enable", false)
        set(v) = sp.edit().putBoolean("discord_enable", v).apply()

    var discordToken: String
        get() = sp.getString("discord_token", "") ?: ""
        set(v) = sp.edit().putString("discord_token", v.trim()).apply()

    var discordChannelId: String
        get() = sp.getString("discord_channel_id", "") ?: ""
        set(v) = sp.edit().putString("discord_channel_id", v.trim()).apply()

    // ---- 插件系统 ----
    var pluginsEnabled: Boolean
        get() = sp.getBoolean("plugins_enabled", true)
        set(v) = sp.edit().putBoolean("plugins_enabled", v).apply()

    // ---- 外部通知推送 ----
    /** ntfy | pushplus | telegram | bark | wecom | dingtalk | discord | onebot_private | onebot_group | raw */
    var notifyKind: String
        get() = sp.getString("notify_kind", "ntfy") ?: "ntfy"
        set(v) = sp.edit().putString("notify_kind", v).apply()

    var notifyEnabled: Boolean
        get() = sp.getBoolean("notify_enabled", false)
        set(v) = sp.edit().putBoolean("notify_enabled", v).apply()

    /** OneBot: http://ip:3000 ；Discord: webhook 完整地址 */
    var notifyUrl: String
        get() = sp.getString("notify_url", "") ?: ""
        set(v) = sp.edit().putString("notify_url", v.trim()).apply()

    /** OneBot access_token（没设就留空） */
    var notifyToken: String
        get() = sp.getString("notify_token", "") ?: ""
        set(v) = sp.edit().putString("notify_token", v.trim()).apply()

    /** OneBot 的 QQ 号 / 群号 */
    var notifyTarget: String
        get() = sp.getString("notify_target", "") ?: ""
        set(v) = sp.edit().putString("notify_target", v.trim()).apply()

    var notifyLoginCode: Boolean
        get() = sp.getBoolean("notify_login_code", true)
        set(v) = sp.edit().putBoolean("notify_login_code", v).apply()

    var notifyConnect: Boolean
        get() = sp.getBoolean("notify_connect", true)
        set(v) = sp.edit().putBoolean("notify_connect", v).apply()

    var notifyDisconnect: Boolean
        get() = sp.getBoolean("notify_disconnect", true)
        set(v) = sp.edit().putBoolean("notify_disconnect", v).apply()

    var notifyQueue: Boolean
        get() = sp.getBoolean("notify_queue", false)
        set(v) = sp.edit().putBoolean("notify_queue", v).apply()

    // ---- 本地通知（手机自己弹，不走外部渠道）----
    /** 掉血 / 死亡时弹通知 */
    var alertDamage: Boolean
        get() = sp.getBoolean("alert_damage", true)
        set(v) = sp.edit().putBoolean("alert_damage", v).apply()

    /** 有玩家进入附近范围时弹通知 */
    var alertNear: Boolean
        get() = sp.getBoolean("alert_near", true)
        set(v) = sp.edit().putBoolean("alert_near", v).apply()

    /** 玩家靠近判定半径（格） */
    var nearRadius: Int
        get() = sp.getInt("near_radius", 48)
        set(v) = sp.edit().putInt("near_radius", v).apply()

    /** 白名单：这些人靠近不提醒。逗号 / 换行 / 空格分隔 */
    var nearWhitelist: String
        get() = sp.getString("near_whitelist", "") ?: ""
        set(v) = sp.edit().putString("near_whitelist", v).apply()

    // ---- 外观皮肤 ----
    /** card = 卡片式（浅色、大标题、分组卡片、底部导航）；classic = 原版深色 */
    var uiStyle: String
        get() = sp.getString("ui_style", UiStyle.CARD) ?: UiStyle.CARD
        set(v) = sp.edit().putString("ui_style", v).apply()

    // ---- 内置插件版本（决定要不要覆盖旧插件）----
    var bundledPluginRev: Int
        get() = sp.getInt("bundled_plugin_rev", 0)
        set(v) = sp.edit().putInt("bundled_plugin_rev", v).apply()
}
