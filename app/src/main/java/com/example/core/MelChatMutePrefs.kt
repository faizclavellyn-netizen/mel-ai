package com.example.core

import android.content.Context

/**
 * Local per-peer mute storage for MelChat notifications.
 */
object MelChatMutePrefs {
    private const val PREFS_NAME = "mel_chat_mute_prefs"
    private const val KEY_MUTED_PEERS = "muted_peer_uids"

    fun getMutedPeers(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_MUTED_PEERS, emptySet())?.toSet().orEmpty()
    }

    fun isPeerMuted(context: Context, peerUid: String): Boolean {
        if (peerUid.isBlank()) return false
        return peerUid in getMutedPeers(context)
    }

    fun setPeerMuted(context: Context, peerUid: String, muted: Boolean): Set<String> {
        if (peerUid.isBlank()) return getMutedPeers(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = getMutedPeers(context).toMutableSet()
        if (muted) updated.add(peerUid) else updated.remove(peerUid)
        prefs.edit().putStringSet(KEY_MUTED_PEERS, updated).apply()
        return updated
    }
}
