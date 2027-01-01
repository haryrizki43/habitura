package app.project.habitura.data.repository

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import app.project.habitura.data.backup.BackupCrypto
import app.project.habitura.data.backup.BackupEnvelope
import app.project.habitura.data.local.entity.*
import app.project.habitura.domain.model.HabitData
import app.project.habitura.domain.usecase.CsvExport
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.regex.Pattern
import java.io.IOException

enum class BackupMode { AUTO, MANUAL }

/** Backup/restore JSON terenkripsi lewat Storage Access Framework. */
class BackupManager(private val context: Context) {
    companion object {
        const val STORAGE_PERMISSION_ERROR = "Gagal menyimpan backup. Periksa izin folder tujuan."

        fun autoFileName(date: LocalDate = LocalDate.now()): String =
            "habitura-auto-${date.format(DateTimeFormatter.ISO_DATE)}.hab"

        fun manualFileName(dateTime: LocalDateTime = LocalDateTime.now()): String =
            "habitura-manual-${dateTime.toLocalDate().format(DateTimeFormatter.ISO_DATE)}_${dateTime.format(DateTimeFormatter.ofPattern("HHmm"))}.hab"

        fun shouldDeleteAutoFile(date: LocalDate, now: LocalDate = LocalDate.now(), retentionDays: Long = 30): Boolean =
            date.isBefore(now.minusDays(retentionDays))
    }

    suspend fun createBackup(
        bk: javax.crypto.SecretKey,
        mode: BackupMode,
        envelopeSalt: ByteArray,
        iterations: Int,
        data: HabitData,
        dark: Boolean,
        notifications: Boolean,
        treeUri: Uri
    ) = withContext(Dispatchers.IO) {
        val plaintext = buildBackupJson(data, dark, notifications)
        val envelope = BackupCrypto.encrypt(plaintext, bk, envelopeSalt, iterations)
        val envelopeJson = envelopeToJson(envelope)
        val name = if (mode == BackupMode.AUTO) autoFileName() else manualFileName()
        val documentUri = if (mode == BackupMode.AUTO) {
            findChild(treeUri, name)?.let { it } ?: createChild(treeUri, name)
        } else {
            createChild(treeUri, name)
        }
        val output = context.contentResolver.openOutputStream(documentUri, "wt")
            ?: throw IOException("Tidak dapat membuka file backup")
        output.bufferedWriter(Charsets.UTF_8).use {
            it.write(envelopeJson.toString(2))
        }
        if (mode == BackupMode.AUTO) applyRetention(treeUri)
        documentUri
    }

    private fun createChild(treeUri: Uri, name: String): Uri {
        requireValidTreeUri(treeUri)
        val parentDocumentUri = DocumentsContract.buildDocumentUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri)
        )
        val mime = "application/octet-stream"
        return DocumentsContract.createDocument(context.contentResolver, parentDocumentUri, mime, name)
            ?: throw IllegalStateException("Tidak dapat membuat file backup")
    }

    private fun findChild(treeUri: Uri, name: String): Uri? {
        requireValidTreeUri(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri)
        )
        context.contentResolver.query(
            childrenUri,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null, null, null
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (cursor.moveToNext()) {
                if (cursor.getString(nameIndex) == name) {
                    val documentId = cursor.getString(idIndex)
                    return DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)
                }
            }
        }
        return null
    }

    private fun applyRetention(treeUri: Uri) {
        requireValidTreeUri(treeUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
            treeUri,
            DocumentsContract.getTreeDocumentId(treeUri)
        )
        context.contentResolver.query(
            childrenUri,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null, null, null
        )?.use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIndex = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val matcher = Pattern.compile("^habitura-auto-(\\d{4}-\\d{2}-\\d{2})\\.hab$")
            val toDelete = mutableListOf<String>()
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameIndex) ?: continue
                val match = matcher.matcher(name)
                if (match.matches()) {
                    runCatching {
                        val date = LocalDate.parse(match.group(1))
                        if (shouldDeleteAutoFile(date)) toDelete += cursor.getString(idIndex)
                    }
                }
            }
            toDelete.forEach {
                DocumentsContract.deleteDocument(
                    context.contentResolver,
                    DocumentsContract.buildDocumentUriUsingTree(treeUri, it)
                )
            }
        }
    }

    private fun requireValidTreeUri(treeUri: Uri) {
        require(treeUri.scheme == "content" && DocumentsContract.isTreeUri(treeUri)) {
            "Folder backup tidak valid"
        }
    }

    private fun buildBackupJson(data: HabitData, dark: Boolean, notifications: Boolean): ByteArray {
        val habits = JSONArray()
        data.habits.map { it.toEntity() }.forEach { h ->
            habits.put(JSONObject()
                .put("id", h.id).put("title", h.title).put("description", h.description)
                .put("category", h.category).put("icon", h.icon).put("color", h.color)
                .put("frequencyType", h.frequencyType).put("scheduledDays", h.scheduledDays)
                .put("weeklyTarget", h.weeklyTarget).put("targetValue", h.targetValue)
                .put("targetUnit", h.targetUnit).put("reminderEnabled", h.reminderEnabled)
                .put("reminderHour", h.reminderHour).put("reminderMinute", h.reminderMinute)
                .put("useAlarm", h.useAlarm)
                .put("vibrateEnabled", h.vibrateEnabled)
                .put("alarmSoundUri", h.alarmSoundUri)
                .put("isActive", h.isActive).put("createdAt", h.createdAt).put("updatedAt", h.updatedAt))
        }
        val logs = JSONArray()
        data.logs.forEach {
            logs.put(JSONObject().put("habitId", it.habitId).put("localDate", it.date.toString())
                .put("completedAt", it.completedAt).put("note", it.note))
        }
        return JSONObject().put("app", "habitura").put("version", 1)
            .put("darkTheme", dark).put("notifications", notifications)
            .put("habits", habits).put("logs", logs)
            .toString(2).toByteArray(Charsets.UTF_8)
    }

    private fun envelopeToJson(envelope: BackupEnvelope) = JSONObject()
        .put("version", envelope.version)
        .put("salt", envelope.salt)
        .put("iterations", envelope.iterations)
        .put("iv", envelope.iv)
        .put("ciphertext", envelope.ciphertext)
        .put("check", envelope.check)
    suspend fun write(uri: Uri, data: HabitData, dark: Boolean, notifications: Boolean, passphrase: CharArray) = withContext(Dispatchers.IO) {
        val habits = JSONArray()
        data.habits.map { it.toEntity() }.forEach { h ->
            habits.put(JSONObject()
                .put("id", h.id).put("title", h.title).put("description", h.description)
                .put("category", h.category).put("icon", h.icon).put("color", h.color)
                .put("frequencyType", h.frequencyType).put("scheduledDays", h.scheduledDays)
                .put("weeklyTarget", h.weeklyTarget).put("targetValue", h.targetValue)
                .put("targetUnit", h.targetUnit).put("reminderEnabled", h.reminderEnabled)
                .put("reminderHour", h.reminderHour).put("reminderMinute", h.reminderMinute)
                .put("useAlarm", h.useAlarm)
                .put("vibrateEnabled", h.vibrateEnabled)
                .put("alarmSoundUri", h.alarmSoundUri)
                .put("isActive", h.isActive).put("createdAt", h.createdAt).put("updatedAt", h.updatedAt))
        }
        val logs = JSONArray()
        data.logs.forEach {
            logs.put(JSONObject().put("habitId", it.habitId).put("localDate", it.date.toString())
                .put("completedAt", it.completedAt).put("note", it.note))
        }
        val root = JSONObject().put("app", "habitura").put("version", 1)
            .put("darkTheme", dark).put("notifications", notifications)
            .put("habits", habits).put("logs", logs)

        val plaintext = root.toString(2).toByteArray(Charsets.UTF_8)
        val envelope = BackupCrypto.encrypt(plaintext, passphrase)

        val envelopeJson = JSONObject()
            .put("version", envelope.version)
            .put("salt", envelope.salt)
            .put("iterations", envelope.iterations)
            .put("iv", envelope.iv)
            .put("ciphertext", envelope.ciphertext)
            .put("check", envelope.check)

        context.contentResolver.openOutputStream(uri, "wt")!!.bufferedWriter().use { it.write(envelopeJson.toString(2)) }
    }

    suspend fun writeCsv(uri: Uri, data: HabitData) = withContext(Dispatchers.IO) {
        // BOM agar Excel membaca UTF-8 dengan benar.
        context.contentResolver.openOutputStream(uri, "wt")!!.bufferedWriter().use {
            it.write("\uFEFF" + CsvExport.build(data))
        }
    }

    /** Melempar exception bila berkas rusak / tidak kompatibel / passphrase salah; database belum disentuh. */
    suspend fun read(uri: Uri, passphrase: CharArray): Triple<HabitData, Boolean, Boolean> = withContext(Dispatchers.IO) {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Tidak dapat membuka file")

        val bytes = inputStream.use { stream ->
            val available = stream.available()
            if (available > BackupCrypto.MAX_FILE_SIZE) {
                throw IllegalArgumentException("Ukuran file terlalu besar (maks 10 MB)")
            }
            stream.readBytes()
        }
        require(bytes.size <= BackupCrypto.MAX_FILE_SIZE) { "Ukuran file terlalu besar (maks 10 MB)" }

        val envelopeJson = JSONObject(String(bytes, Charsets.UTF_8))
        val envelope = BackupEnvelope(
            version = envelopeJson.getInt("version"),
            salt = envelopeJson.getString("salt"),
            iterations = envelopeJson.getInt("iterations"),
            iv = envelopeJson.getString("iv"),
            ciphertext = envelopeJson.getString("ciphertext"),
            check = envelopeJson.getString("check")
        )

        val decryptedBytes = BackupCrypto.decrypt(envelope, passphrase)
        val text = String(decryptedBytes, Charsets.UTF_8)

        val root = JSONObject(text)
        require(root.getString("app") == "habitura" && root.getInt("version") == 1)
        val h = root.getJSONArray("habits")
        val habits = (0 until h.length()).map { i ->
            val o = h.getJSONObject(i)
            HabitEntity(
                o.getLong("id"), o.getString("title"), o.optString("description"), o.getString("category"),
                o.getString("icon"), o.getString("color"), o.getString("frequencyType"),
                o.getString("scheduledDays"), o.getInt("weeklyTarget"),
                if (o.has("targetValue")) o.getInt("targetValue") else null, o.optString("targetUnit"),
                o.getBoolean("reminderEnabled"), o.optInt("reminderHour", 20), o.optInt("reminderMinute", 0),
                o.optBoolean("useAlarm", false),
                o.optBoolean("vibrateEnabled", true),
                o.optString("alarmSoundUri", ""),
                o.getBoolean("isActive"), o.getLong("createdAt"), o.getLong("updatedAt"),
            ).toModel()
        }
        require(habits.all { it.reminderHour in 0..23 && it.reminderMinute in 0..59 && it.weeklyTarget in 1..7 })
        val ids = habits.map { it.id }.toSet()
        val l = root.getJSONArray("logs")
        val logs = (0 until l.length()).map { i ->
            val o = l.getJSONObject(i)
            HabitLogEntity(
                habitId = o.getLong("habitId"), localDate = LocalDate.parse(o.getString("localDate")).toString(),
                completedAt = if (o.has("completedAt")) o.getLong("completedAt") else null,
                note = if (o.has("note")) o.getString("note") else null,
            ).toModel()
        }
        require(logs.all { it.habitId in ids })
        Triple(HabitData(habits, logs), root.optBoolean("darkTheme"), root.optBoolean("notifications", true))
    }
}
