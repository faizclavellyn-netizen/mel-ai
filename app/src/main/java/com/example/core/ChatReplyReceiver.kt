package com.example.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.example.R
import com.example.data.MelChatRepository
import com.example.data.isDevAccountEmail
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ChatReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ChatNotificationHelper.ACTION_REPLY) return
        val remoteInput = RemoteInput.getResultsFromIntent(intent) ?: return
        val replyText = remoteInput.getCharSequence(ChatNotificationHelper.KEY_TEXT_REPLY)
            ?.toString()
            ?.trim()
            .orEmpty()
        if (replyText.isEmpty()) return

        val myUid = intent.getStringExtra(ChatNotificationHelper.EXTRA_MY_UID).orEmpty()
        val peerUid = intent.getStringExtra(ChatNotificationHelper.EXTRA_PEER_UID).orEmpty()
        val threadId = intent.getStringExtra(ChatNotificationHelper.EXTRA_THREAD_ID).orEmpty()
        val senderName = intent.getStringExtra(ChatNotificationHelper.EXTRA_SENDER_NAME).orEmpty()
        val senderUsername = intent.getStringExtra(ChatNotificationHelper.EXTRA_SENDER_USERNAME).orEmpty()

        val auth = Firebase.auth
        val currentUser = auth.currentUser ?: return
        if (myUid.isBlank() || peerUid.isBlank() || threadId.isBlank() || currentUser.uid != myUid) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dbId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                val repo = MelChatRepository(db, auth)

                val sendRes = repo.sendDmText(myUid, peerUid, replyText)
                if (sendRes.isSuccess) {
                    val myDisplayName = currentUser.displayName?.ifBlank { "Pengguna Mel" } ?: "Pengguna Mel"
                    val myUsername = currentUser.email?.substringBefore("@")?.take(32).orEmpty()
                    val myIsDev = isDevAccountEmail(currentUser.email, currentUser.isEmailVerified)
                    runCatching {
                        repo.sendSocialNotification(
                            recipientUid = peerUid,
                            actorUid = myUid,
                            actorName = myDisplayName,
                            actorUsername = myUsername,
                            actorPhotoUrl = currentUser.photoUrl?.toString(),
                            actorAvatarData = null,
                            actorIsDev = myIsDev,
                            type = "dm",
                            message = "mengirim pesan: \"${replyText.replace("\n", " ").take(90)}\""
                        )
                    }
                    val header = if (senderUsername.isNotBlank()) "@$senderUsername" else senderName.ifBlank { "MelChat" }
                    ChatNotificationHelper.updateNotificationAfterReply(
                        context = appContext,
                        threadId = threadId,
                        peerUsernameHeader = header,
                        replyText = replyText
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
