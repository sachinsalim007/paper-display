package com.paper.reader.data

import android.annotation.SuppressLint
import android.content.Context
import android.provider.Telephony
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class PaperChatMessage(
    val id: String,
    val body: String,
    val timeLabel: String,
    val fromMe: Boolean
)

data class PaperMessageThread(
    val id: String,
    val sender: String,
    val address: String,
    val preview: String,
    val timeLabel: String,
    val unread: Boolean,
    val archived: Boolean,
    val isSmsSynced: Boolean = false,
    val messages: List<PaperChatMessage> = emptyList()
)

class MessagesRepository(private val context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _localThreads = MutableStateFlow(loadLocalThreads())
    private val _smsThreads = MutableStateFlow<List<PaperMessageThread>>(emptyList())
    private val _threads = MutableStateFlow(merge(_localThreads.value, _smsThreads.value))
    val threads: StateFlow<List<PaperMessageThread>> = _threads.asStateFlow()

    fun markThreadRead(threadId: String) {
        _localThreads.update { list ->
            list.map { if (it.id == threadId) it.copy(unread = false) else it }.also(::saveLocalThreads)
        }
        _smsThreads.update { list ->
            list.map { if (it.id == threadId) it.copy(unread = false) else it }
        }
        refresh()
    }

    fun toggleArchive(threadId: String) {
        _localThreads.update { list ->
            list.map { if (it.id == threadId) it.copy(archived = !it.archived) else it }.also(::saveLocalThreads)
        }
        _smsThreads.update { list ->
            list.map { if (it.id == threadId) it.copy(archived = !it.archived) else it }
        }
        refresh()
    }

    fun sendReply(threadId: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val nowStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
        val msg = PaperChatMessage(
            id = UUID.randomUUID().toString(),
            body = clean,
            timeLabel = nowStr,
            fromMe = true
        )
        var updatedLocal = false
        _localThreads.update { list ->
            list.map { t ->
                if (t.id == threadId) {
                    updatedLocal = true
                    t.copy(
                        preview = "You: $clean",
                        timeLabel = nowStr,
                        unread = false,
                        messages = t.messages + msg
                    )
                } else {
                    t
                }
            }.also(::saveLocalThreads)
        }
        if (!updatedLocal) {
            _smsThreads.update { list ->
                list.map { t ->
                    if (t.id == threadId) {
                        t.copy(
                            preview = "You: $clean",
                            timeLabel = nowStr,
                            unread = false,
                            messages = t.messages + msg
                        )
                    } else {
                        t
                    }
                }
            }
        }
        refresh()
    }

    fun startNewThread(recipient: String, message: String): PaperMessageThread? {
        val cleanRecipient = recipient.trim()
        val cleanMsg = message.trim()
        if (cleanRecipient.isEmpty() || cleanMsg.isEmpty()) return null
        val nowStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
        val thread = PaperMessageThread(
            id = UUID.randomUUID().toString(),
            sender = cleanRecipient,
            address = cleanRecipient,
            preview = "You: $cleanMsg",
            timeLabel = nowStr,
            unread = false,
            archived = false,
            messages = listOf(
                PaperChatMessage(
                    id = UUID.randomUUID().toString(),
                    body = cleanMsg,
                    timeLabel = nowStr,
                    fromMe = true
                )
            )
        )
        _localThreads.update { list ->
            (listOf(thread) + list).also(::saveLocalThreads)
        }
        refresh()
        return thread
    }

    @SuppressLint("MissingPermission")
    fun syncDeviceSms(): Int {
        val byThread = linkedMapOf<String, MutableList<Triple<String, Long, Boolean>>>()
        val unreadThreads = hashSetOf<String>()

        runCatching {
            val projection = arrayOf(
                Telephony.Sms.THREAD_ID,
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.READ,
                Telephony.Sms.TYPE
            )
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                projection,
                null,
                null,
                "${Telephony.Sms.DATE} DESC"
            )?.use { cursor ->
                val idxTid = cursor.getColumnIndex(Telephony.Sms.THREAD_ID)
                val idxAddr = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val idxBody = cursor.getColumnIndex(Telephony.Sms.BODY)
                val idxDate = cursor.getColumnIndex(Telephony.Sms.DATE)
                val idxRead = cursor.getColumnIndex(Telephony.Sms.READ)
                val idxType = cursor.getColumnIndex(Telephony.Sms.TYPE)

                var count = 0
                while (cursor.moveToNext() && count < 120) {
                    count++
                    val addr = (if (idxAddr >= 0) cursor.getString(idxAddr) else null)?.takeIf { it.isNotBlank() } ?: "Unknown"
                    val tid = if (idxTid >= 0) "sms_${cursor.getLong(idxTid)}" else "sms_$addr"
                    val body = (if (idxBody >= 0) cursor.getString(idxBody) else null).orEmpty()
                    val dateMs = if (idxDate >= 0) cursor.getLong(idxDate) else System.currentTimeMillis()
                    val read = if (idxRead >= 0) cursor.getInt(idxRead) == 1 else true
                    val type = if (idxType >= 0) cursor.getInt(idxType) else Telephony.Sms.MESSAGE_TYPE_INBOX
                    val fromMe = type != Telephony.Sms.MESSAGE_TYPE_INBOX
                    if (!read && !fromMe) unreadThreads.add(tid)
                    val list = byThread.getOrPut(tid) { mutableListOf() }
                    if (list.size < 12) {
                        list.add(Triple("$addr|||$body", dateMs, fromMe))
                    }
                }
            }
        }

        val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
        val synced = byThread.entries.map { (tid, rawMsgs) ->
            val sortedAsc = rawMsgs.sortedBy { it.second }
            val latest = sortedAsc.last()
            val addr = latest.first.substringBefore("|||")
            val chatMessages = sortedAsc.mapIndexed { index, item ->
                PaperChatMessage(
                    id = "${tid}_$index",
                    body = item.first.substringAfter("|||"),
                    timeLabel = timeFmt.format(Date(item.second)),
                    fromMe = item.third
                )
            }
            PaperMessageThread(
                id = tid,
                sender = addr,
                address = addr,
                preview = chatMessages.last().body,
                timeLabel = timeFmt.format(Date(latest.second)),
                unread = tid in unreadThreads,
                archived = false,
                isSmsSynced = true,
                messages = chatMessages
            )
        }
        _smsThreads.value = synced
        refresh()
        return synced.size
    }

    private fun refresh() {
        _threads.value = merge(_localThreads.value, _smsThreads.value)
    }

    private fun merge(
        local: List<PaperMessageThread>,
        sms: List<PaperMessageThread>
    ): List<PaperMessageThread> {
        return sms + local
    }

    private fun loadLocalThreads(): List<PaperMessageThread> {
        val raw = prefs.getString(KEY_THREADS_JSON, null)
        if (raw != null) {
            runCatching {
                val arr = JSONArray(raw)
                return buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val msgArr = o.optJSONArray("messages")
                        val msgs = buildList {
                            if (msgArr != null) {
                                for (m in 0 until msgArr.length()) {
                                    val mo = msgArr.getJSONObject(m)
                                    add(
                                        PaperChatMessage(
                                            id = mo.getString("id"),
                                            body = mo.getString("body"),
                                            timeLabel = mo.optString("timeLabel", ""),
                                            fromMe = mo.optBoolean("fromMe", false)
                                        )
                                    )
                                }
                            }
                        }
                        add(
                            PaperMessageThread(
                                id = o.getString("id"),
                                sender = o.getString("sender"),
                                address = o.optString("address", o.getString("sender")),
                                preview = o.optString("preview", ""),
                                timeLabel = o.optString("timeLabel", ""),
                                unread = o.optBoolean("unread", false),
                                archived = o.optBoolean("archived", false),
                                isSmsSynced = false,
                                messages = msgs
                            )
                        )
                    }
                }
            }
        }
        return seedThreads().also(::saveLocalThreads)
    }

    private fun saveLocalThreads(threads: List<PaperMessageThread>) {
        val arr = JSONArray()
        threads.forEach { t ->
            val msgArr = JSONArray()
            t.messages.forEach { m ->
                msgArr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("body", m.body)
                        put("timeLabel", m.timeLabel)
                        put("fromMe", m.fromMe)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("sender", t.sender)
                    put("address", t.address)
                    put("preview", t.preview)
                    put("timeLabel", t.timeLabel)
                    put("unread", t.unread)
                    put("archived", t.archived)
                    put("messages", msgArr)
                }
            )
        }
        prefs.edit().putString(KEY_THREADS_JSON, arr.toString()).apply()
    }

    private fun seedThreads(): List<PaperMessageThread> = listOf(
        PaperMessageThread(
            id = "thread_maya",
            sender = "Maya Chen",
            address = "Maya Chen",
            preview = "I'll meet you outside the library.",
            timeLabel = "9:24 AM",
            unread = true,
            archived = false,
            messages = listOf(
                PaperChatMessage("m1", "Are we still on for the morning reading session?", "9:18 AM", false),
                PaperChatMessage("m2", "Yes, bringing my notebook.", "9:21 AM", true),
                PaperChatMessage("m3", "I'll meet you outside the library.", "9:24 AM", false)
            )
        ),
        PaperMessageThread(
            id = "thread_club",
            sender = "Sunday book club",
            address = "Sunday book club",
            preview = "Elena: Chapter seven for next week?",
            timeLabel = "8:45 AM",
            unread = true,
            archived = false,
            messages = listOf(
                PaperChatMessage("c1", "Everyone settled into the new pace?", "8:30 AM", false),
                PaperChatMessage("c2", "Elena: Chapter seven for next week?", "8:45 AM", false)
            )
        ),
        PaperMessageThread(
            id = "thread_theo",
            sender = "Theo Martin",
            address = "Theo Martin",
            preview = "The coffee shop opens at eight.",
            timeLabel = "Yesterday",
            unread = false,
            archived = false,
            messages = listOf(
                PaperChatMessage("t1", "The coffee shop opens at eight.", "Yesterday", false)
            )
        ),
        PaperMessageThread(
            id = "thread_nora",
            sender = "Nora Lee",
            address = "Nora Lee",
            preview = "I left the book on your desk.",
            timeLabel = "Yesterday",
            unread = false,
            archived = false,
            messages = listOf(
                PaperChatMessage("n1", "I left the book on your desk.", "Yesterday", false)
            )
        ),
        PaperMessageThread(
            id = "thread_ari",
            sender = "Ari Brooks",
            address = "Ari Brooks",
            preview = "Thanks for the recommendation.",
            timeLabel = "Wed",
            unread = false,
            archived = false,
            messages = listOf(
                PaperChatMessage("a1", "Thanks for the recommendation.", "Wed", false)
            )
        ),
        PaperMessageThread(
            id = "thread_sam",
            sender = "Sam Patel",
            address = "Sam Patel",
            preview = "See you at the station.",
            timeLabel = "Tue",
            unread = false,
            archived = false,
            messages = listOf(
                PaperChatMessage("s1", "See you at the station.", "Tue", false)
            )
        )
    )

    companion object {
        private const val PREFS_NAME = "paper_messages_prefs"
        private const val KEY_THREADS_JSON = "threads_json"
    }
}
