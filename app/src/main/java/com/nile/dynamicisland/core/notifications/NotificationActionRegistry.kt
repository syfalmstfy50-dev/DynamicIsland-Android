package com.nile.dynamicisland.core.notifications

import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import java.util.concurrent.ConcurrentHashMap

data class StoredNotificationAction(
    val contentIntent: PendingIntent? = null,
    val replyIntent: PendingIntent? = null,
    val remoteInputs: Array<RemoteInput>? = null,
    val primaryInputKey: String? = null
) {
    val canReply: Boolean
        get() = replyIntent != null && !remoteInputs.isNullOrEmpty() && !primaryInputKey.isNullOrBlank()
}

/**
 * Holds live PendingIntents for active notification-driven activities (open app + RemoteInput quick reply).
 */
object NotificationActionRegistry {
    private const val MAX_ENTRIES = 32
    private val map = ConcurrentHashMap<String, StoredNotificationAction>()

    fun put(activityId: String, action: StoredNotificationAction) {
        if (map.size >= MAX_ENTRIES) {
            map.keys.firstOrNull()?.let { map.remove(it) }
        }
        map[activityId] = action
    }

    fun get(activityId: String): StoredNotificationAction? = map[activityId]

    fun remove(activityId: String) {
        map.remove(activityId)
    }

    fun clear() {
        map.clear()
    }

    fun openContentIntent(activityId: String): Boolean {
        val intent = map[activityId]?.contentIntent ?: return false
        return runCatching {
            intent.send()
            true
        }.getOrDefault(false)
    }

    fun sendQuickReply(context: Context, activityId: String, replyText: String): Boolean {
        val stored = map[activityId] ?: return false
        val replyPi = stored.replyIntent ?: return false
        val inputs = stored.remoteInputs ?: return false
        val key = stored.primaryInputKey ?: return false
        if (replyText.isBlank()) return false

        val bundle = Bundle().apply {
            putCharSequence(key, replyText)
        }
        val fillInIntent = Intent().apply {
            RemoteInput.addResultsToIntent(inputs, this, bundle)
        }
        return runCatching {
            replyPi.send(context, 0, fillInIntent)
            true
        }.getOrDefault(false)
    }
}
