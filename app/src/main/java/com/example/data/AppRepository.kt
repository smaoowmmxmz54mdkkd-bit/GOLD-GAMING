package com.example.data

import kotlinx.coroutines.flow.Flow

class AppRepository(private val appDao: AppDao) {
    val allMessages: Flow<List<MessageEntity>> = appDao.getAllMessagesFlow()
    val allSettings: Flow<List<SettingEntity>> = appDao.getAllSettingsFlow()

    suspend fun insertMessage(message: MessageEntity) {
        appDao.insertMessage(message)
    }

    suspend fun clearAllMessages() {
        appDao.clearAllMessages()
    }

    suspend fun saveSetting(key: String, value: String) {
        appDao.insertSetting(SettingEntity(key, value))
    }

    suspend fun getSetting(key: String): String? {
        return appDao.getSetting(key)?.value
    }
}
