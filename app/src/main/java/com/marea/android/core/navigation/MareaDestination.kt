package com.marea.android.core.navigation

enum class MareaDestination(val title: String, val subtitle: String) {
    CHAT("Chat", "Conversations and companions"),
    CHAT_MANAGEMENT("Chat settings", "Conversation management"),
    CHAT_MODEL_SETTINGS("Chat model", "Model connection settings"),
    SETTINGS("Settings", "Appearance, privacy and app settings"),
    SETTINGS_PROFILE("Personal profile", "Your personal information"),
    SETTINGS_APPEARANCE("Appearance", "Theme and visual preferences"),
    SETTINGS_CHAT("Chat preferences", "Conversation appearance and behavior"),
    SETTINGS_MEMORY("Memory and data", "Memory, worldbooks and backup"),
    SETTINGS_CONNECTIONS("Connections", "MCP and external services"),
    SETTINGS_NOTIFICATIONS("Notifications", "Notifications and background behavior"),
    SETTINGS_PRIVACY("Privacy and security", "App protection and permissions"),
    SETTINGS_STORAGE("Storage", "Files, images and cache"),
    SETTINGS_ABOUT("About MAREA", "Version and app information"),
    MOMENTS("Moments", "Daily updates and shared moments"),
    DIARY("Diary", "Personal and shared journal"),
    CALENDAR("Calendar", "Dates, plans and reminders"),
    LIBRARY("Library", "Worldbooks, presets and audio"),
    ARCHIVE("Archive", "Long-term memories and shared history"),
    STUDY("Study", "Reading and knowledge notes"),
    GALLERY("Gallery", "Images, keepsakes and downloads"),
    STUDIO("Studio", "Themes, CSS styling and live preview"),
    CONSOLE("Console", "Models, APIs and connected tools"),
    CHAT_STYLE("Chat style", "Bubbles, avatars and typography"),
    CHAT_STYLE("Chat style", "Bubbles, avatars and typography")
}

val MareaDestination.cnTitle: String
    get() = when (this) {
        MareaDestination.CHAT -> "聊天"
        MareaDestination.CHAT_MANAGEMENT -> "聊天管理"
        MareaDestination.CHAT_MODEL_SETTINGS -> "聊天模型"
        MareaDestination.SETTINGS -> "设置"
        MareaDestination.SETTINGS_PROFILE -> "个人资料"
        MareaDestination.SETTINGS_APPEARANCE -> "外观与主题"
        MareaDestination.SETTINGS_CHAT -> "聊天设置"
        MareaDestination.SETTINGS_MEMORY -> "记忆与数据"
        MareaDestination.SETTINGS_CONNECTIONS -> "连接与工具"
        MareaDestination.SETTINGS_NOTIFICATIONS -> "通知与后台"
        MareaDestination.SETTINGS_PRIVACY -> "隐私与安全"
        MareaDestination.SETTINGS_STORAGE -> "存储与缓存"
        MareaDestination.SETTINGS_ABOUT -> "关于 MAREA"
        MareaDestination.MOMENTS -> "动态"
        MareaDestination.DIARY -> "日记"
        MareaDestination.CALENDAR -> "日历"
        MareaDestination.LIBRARY -> "资料库"
        MareaDestination.ARCHIVE -> "记忆档案"
        MareaDestination.STUDY -> "学习"
        MareaDestination.GALLERY -> "相册"
        MareaDestination.STUDIO -> "美化"
        MareaDestination.CONSOLE -> "控制台"
        MareaDestination.CHAT_STYLE -> "聊天样式"
        MareaDestination.CHAT_STYLE -> "聊天样式"
    }
