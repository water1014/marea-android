package com.marea.android.core.navigation

enum class MareaDestination(val title: String, val subtitle: String) {
    CHAT("Chat", "Conversations and companions"),
    CHAT_MANAGEMENT("Chat settings", "Conversation management"),
    CHAT_MODEL_SETTINGS("Chat model", "Model connection settings"),
    MOMENTS("Moments", "Daily updates and shared moments"),
    DIARY("Diary", "Personal and shared journal"),
    CALENDAR("Calendar", "Dates, plans and reminders"),
    LIBRARY("Library", "Worldbooks, presets and audio"),
    ARCHIVE("Archive", "Long-term memories and shared history"),
    STUDY("Study", "Reading and knowledge notes"),
    GALLERY("Gallery", "Images, keepsakes and downloads"),
    STUDIO("Studio", "Themes, CSS styling and live preview"),
    CONSOLE("Console", "Models, APIs and connected tools"),
    SETTINGS("Settings", "Appearance, privacy and app settings")
}
