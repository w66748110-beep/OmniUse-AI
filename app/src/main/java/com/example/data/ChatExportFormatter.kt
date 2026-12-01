package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.google.firebase.Timestamp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ChatExportPayload(
    val fileName: String,
    val content: String,
    val sessionCount: Int,
    val messageCount: Int
)

object ChatExportFormatter {

    private const val DIVIDER = "============================================================"
    private const val SUB_DIVIDER = "------------------------------------------------------------"

    fun buildExportFileName(
        sessionTitle: String?,
        exportAll: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val dateSuffix = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))
        if (exportAll) {
            return "OmniUse_All_Chats_$dateSuffix.txt"
        }
        val slug = sessionTitle
            .orEmpty()
            .trim()
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "Conversation" }
        return "OmniUse_${slug}_$dateSuffix.txt"
    }

    fun formatSingleSession(
        session: ChatSession,
        messages: List<ChatMessage>,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): ChatExportPayload {
        return formatSessions(
            sessionsWithMessages = listOf(session to messages),
            exportAll = false,
            exportedAtMillis = exportedAtMillis
        )
    }

    fun formatSessions(
        sessionsWithMessages: List<Pair<ChatSession, List<ChatMessage>>>,
        exportAll: Boolean,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): ChatExportPayload {
        val totalMessages = sessionsWithMessages.sumOf { it.second.size }
        val exportedAtText = formatDateTime(exportedAtMillis)
        val firstSessionTitle = sessionsWithMessages.firstOrNull()?.first?.title

        val builder = StringBuilder()
        builder.appendLine("OmniUse AI — Chat History Export")
        builder.appendLine("Exported: $exportedAtText")
        builder.appendLine("Scope: ${if (exportAll) "All Stored Conversations" else "Single Conversation"}")
        builder.appendLine("Conversations: ${sessionsWithMessages.size} | Messages: $totalMessages")
        builder.appendLine(DIVIDER)

        if (sessionsWithMessages.isEmpty()) {
            builder.appendLine()
            builder.appendLine("No stored messages found for this export.")
        } else {
            sessionsWithMessages.forEachIndexed { index, (session, rawMessages) ->
                val mode = ConversationMode.fromId(session.modeId)
                val messages = rawMessages.sortedBy { it.sequence }
                if (index > 0) {
                    builder.appendLine()
                    builder.appendLine(DIVIDER)
                }
                builder.appendLine()
                builder.appendLine("Conversation ${index + 1}: ${session.title.ifBlank { "Untitled Chat" }}")
                builder.appendLine("Mode: ${mode.badge} (${mode.title})")
                session.createdAt?.let {
                    builder.appendLine("Started: ${formatTimestamp(it)}")
                }
                session.updatedAt?.let {
                    builder.appendLine("Updated: ${formatTimestamp(it)}")
                }
                builder.appendLine("Messages: ${messages.size}")
                builder.appendLine(SUB_DIVIDER)

                if (messages.isEmpty()) {
                    builder.appendLine("(No messages in this conversation)")
                } else {
                    messages.forEach { message ->
                        val msgMode = ConversationMode.fromId(message.modeId)
                        val speaker = if (message.role == "user") {
                            "You"
                        } else {
                            "OmniUse AI (${msgMode.badge})"
                        }
                        val timestampLabel = message.createdAt?.let { formatTimestamp(it) }.orEmpty()
                        builder.appendLine()
                        if (timestampLabel.isNotBlank()) {
                            builder.appendLine("[$timestampLabel] $speaker:")
                        } else {
                            builder.appendLine("$speaker:")
                        }
                        builder.appendLine(message.text.trim())
                        if (message.medicalDisclaimer) {
                            builder.appendLine("[Notice: Standard Mode 2 medical & safety disclaimer shown]")
                        }
                    }
                }
            }
        }

        return ChatExportPayload(
            fileName = buildExportFileName(firstSessionTitle, exportAll, exportedAtMillis),
            content = builder.toString().trimEnd() + "\n",
            sessionCount = sessionsWithMessages.size,
            messageCount = totalMessages
        )
    }

    private fun formatTimestamp(timestamp: Timestamp): String =
        formatDateTime(timestamp.toDate().time)

    private fun formatDateTime(epochMillis: Long): String =
        SimpleDateFormat("yyyy-MM-dd h:mm a", Locale.US).format(Date(epochMillis))
}

object ChatFileExporter {
    private const val TAG = "ChatFileExporter"
    private const val EXPORT_DIR = "exports"

    fun writeTextToUri(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(content.toByteArray(Charsets.UTF_8))
            stream.flush()
        } ?: error("Unable to open destination file stream.")
    }

    fun shareTextFile(context: Context, fileName: String, content: String): Result<Unit> = runCatching {
        val exportFolder = File(context.cacheDir, EXPORT_DIR).apply {
            if (!exists()) mkdirs()
        }
        // Clean stale exports before writing the new file.
        exportFolder.listFiles()?.forEach { oldFile ->
            if (oldFile.isFile) oldFile.delete()
        }
        val targetFile = File(exportFolder, fileName)
        targetFile.writeText(content, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            targetFile
        )

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName.removeSuffix(".txt").replace('_', ' '))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, "Share chat history").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }.onFailure { err ->
        Log.e(TAG, "Failed to share exported chat history", err)
    }
}
