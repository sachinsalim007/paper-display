package com.paper.reader.data

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID
import kotlin.math.absoluteValue

enum class BookFormat {
    TEXT,
    PDF
}

data class BookItem(
    val id: String,
    val title: String,
    val author: String,
    val chapterLabel: String,
    val chapterTitle: String,
    val content: String,
    val currentPage: Int = 1,
    val totalPages: Int = 12,
    val coverMotif: CoverMotif = CoverMotif.HORIZON,
    val format: BookFormat = BookFormat.TEXT,
    val pdfFilePath: String? = null,
    val isBuiltInSample: Boolean = false
) {
    val progressPercent: Int
        get() = ((currentPage.toFloat() / totalPages.coerceAtLeast(1)) * 100f)
            .toInt()
            .coerceIn(0, 100)
}

enum class CoverMotif {
    HORIZON,
    LEAF,
    GRID,
    LAMP
}

data class NoteChecklistItem(
    val id: String,
    val text: String,
    val checked: Boolean = false
)

data class PaperNote(
    val id: String,
    val bookId: String,
    val bookTitle: String,
    val pageNumber: Int,
    val text: String,
    val createdAtLabel: String,
    val title: String = "",
    val notebookLabel: String = "PERSONAL NOTEBOOK",
    val checklistHeader: String = "",
    val checklist: List<NoteChecklistItem> = emptyList()
)

class BookRepository(private val context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _books = MutableStateFlow(loadBooks())
    val books: StateFlow<List<BookItem>> = _books.asStateFlow()

    private val _notes = MutableStateFlow(loadNotes())
    val notes: StateFlow<List<PaperNote>> = _notes.asStateFlow()

    private val _activeBookId = MutableStateFlow(
        prefs.getString(KEY_ACTIVE_BOOK, null) ?: _books.value.first().id
    )
    val activeBookId: StateFlow<String> = _activeBookId.asStateFlow()

    fun getActiveBook(): BookItem {
        val list = _books.value
        return list.firstOrNull { it.id == _activeBookId.value } ?: list.first()
    }

    fun selectBook(bookId: String) {
        _activeBookId.value = bookId
        prefs.edit().putString(KEY_ACTIVE_BOOK, bookId).apply()
    }

    fun updateBookProgress(bookId: String, currentPage: Int, totalPages: Int) {
        _books.update { list ->
            val updated = list.map { book ->
                if (book.id == bookId) {
                    book.copy(
                        currentPage = currentPage.coerceIn(1, totalPages.coerceAtLeast(1)),
                        totalPages = totalPages.coerceAtLeast(1)
                    )
                } else {
                    book
                }
            }
            saveBooks(updated)
            updated
        }
    }

    suspend fun importDocument(uri: Uri, displayName: String?, mimeType: String?): BookItem? =
        withContext(Dispatchers.IO) {
            val isPdf = mimeType?.contains("pdf", ignoreCase = true) == true ||
                displayName?.endsWith(".pdf", ignoreCase = true) == true
            if (isPdf) {
                importPdfDocument(uri, displayName)
            } else {
                importTextDocument(uri, displayName)
            }
        }

    fun deleteBook(bookId: String) {
        val target = _books.value.firstOrNull { it.id == bookId } ?: return
        if (target.isBuiltInSample) return

        target.pdfFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        _books.update { current ->
            val next = current.filterNot { it.id == bookId }
            saveBooks(next)
            next
        }
        if (_activeBookId.value == bookId) {
            _books.value.firstOrNull()?.let { selectBook(it.id) }
        }
    }

    private fun importPdfDocument(uri: Uri, displayName: String?): BookItem? {
        val pdfDir = File(context.filesDir, "pdfs").apply { mkdirs() }
        val id = "pdf_${UUID.randomUUID()}"
        val destFile = File(pdfDir, "$id.pdf")

        val copied = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } != null
        }.getOrDefault(false)

        if (!copied || !destFile.exists() || destFile.length() == 0L) {
            runCatching { destFile.delete() }
            return null
        }

        val pageCount = runCatching {
            ParcelFileDescriptor.open(destFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount
                }
            }
        }.getOrElse {
            runCatching { destFile.delete() }
            return null
        }.coerceAtLeast(1)

        val cleanTitle = cleanTitleFromFilename(displayName, "Imported PDF")
        val motif = CoverMotif.entries[cleanTitle.hashCode().absoluteValue % CoverMotif.entries.size]
        val book = BookItem(
            id = id,
            title = cleanTitle,
            author = "PDF · $pageCount pages",
            chapterLabel = "PDF",
            chapterTitle = cleanTitle,
            content = "",
            currentPage = 1,
            totalPages = pageCount,
            coverMotif = motif,
            format = BookFormat.PDF,
            pdfFilePath = destFile.absolutePath,
            isBuiltInSample = false
        )

        _books.update { current ->
            val next = listOf(book) + current
            saveBooks(next)
            next
        }
        selectBook(book.id)
        return book
    }

    fun importTextDocument(uri: Uri, displayName: String?): BookItem? {
        val rawText = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()?.trim()

        if (rawText.isNullOrBlank()) return null

        val cleanTitle = cleanTitleFromFilename(displayName, "Imported Document")
        val motif = CoverMotif.entries[cleanTitle.hashCode().absoluteValue % CoverMotif.entries.size]

        val book = BookItem(
            id = "imported_${UUID.randomUUID()}",
            title = cleanTitle,
            author = "Local File",
            chapterLabel = "Document",
            chapterTitle = cleanTitle,
            content = rawText,
            currentPage = 1,
            totalPages = 1,
            coverMotif = motif,
            format = BookFormat.TEXT,
            pdfFilePath = null,
            isBuiltInSample = false
        )

        _books.update { current ->
            val next = listOf(book) + current
            saveBooks(next)
            next
        }
        selectBook(book.id)
        return book
    }

    private fun cleanTitleFromFilename(displayName: String?, fallback: String): String {
        return (displayName ?: fallback)
            .substringBeforeLast('.')
            .replace('_', ' ')
            .ifBlank { fallback }
    }

    fun addNote(book: BookItem, pageNumber: Int, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val note = PaperNote(
            id = UUID.randomUUID().toString(),
            bookId = book.id,
            bookTitle = book.title,
            pageNumber = pageNumber,
            text = trimmed,
            createdAtLabel = "p. $pageNumber"
        )
        _notes.update { current ->
            val next = listOf(note) + current
            saveNotes(next)
            next
        }
    }

    fun addQuickNote(
        text: String,
        title: String = "",
        notebookLabel: String = "PERSONAL NOTEBOOK",
        checklistHeader: String = "",
        checklist: List<NoteChecklistItem> = emptyList()
    ): PaperNote? {
        val trimmed = text.trim()
        val cleanTitle = title.trim()
        if (trimmed.isEmpty() && cleanTitle.isEmpty() && checklist.isEmpty()) return null
        val timeLabel = java.text.SimpleDateFormat("d MMMM · h:mm a", java.util.Locale.getDefault())
            .format(java.util.Date())
            .uppercase(java.util.Locale.getDefault())
        val note = PaperNote(
            id = UUID.randomUUID().toString(),
            bookId = QUICK_NOTE_BOOK_ID,
            bookTitle = if (cleanTitle.isNotBlank()) cleanTitle else "Reading notes",
            pageNumber = 0,
            text = trimmed,
            createdAtLabel = timeLabel,
            title = cleanTitle.ifBlank { "Untitled note" },
            notebookLabel = notebookLabel,
            checklistHeader = checklistHeader,
            checklist = checklist
        )
        _notes.update { current ->
            val next = listOf(note) + current
            saveNotes(next)
            next
        }
        return note
    }

    fun updateNoteContent(noteId: String, title: String, text: String, checklistHeader: String) {
        _notes.update { current ->
            val next = current.map { n ->
                if (n.id == noteId) {
                    n.copy(
                        title = title.trim().ifBlank { n.title },
                        text = text.trim(),
                        checklistHeader = checklistHeader.trim()
                    )
                } else {
                    n
                }
            }
            saveNotes(next)
            next
        }
    }

    fun toggleChecklistItem(noteId: String, itemId: String) {
        _notes.update { current ->
            val next = current.map { n ->
                if (n.id == noteId) {
                    n.copy(
                        checklist = n.checklist.map { item ->
                            if (item.id == itemId) item.copy(checked = !item.checked) else item
                        }
                    )
                } else {
                    n
                }
            }
            saveNotes(next)
            next
        }
    }

    fun addChecklistItem(noteId: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val newItem = NoteChecklistItem(id = UUID.randomUUID().toString(), text = trimmed, checked = false)
        _notes.update { current ->
            val next = current.map { n ->
                if (n.id == noteId) {
                    n.copy(
                        checklistHeader = n.checklistHeader.ifBlank { "CHECKLIST" },
                        checklist = n.checklist + newItem
                    )
                } else {
                    n
                }
            }
            saveNotes(next)
            next
        }
    }

    fun deleteNote(noteId: String) {
        _notes.update { current ->
            val next = current.filterNot { it.id == noteId }
            saveNotes(next)
            next
        }
    }

    private fun loadBooks(): List<BookItem> {
        val savedJson = prefs.getString(KEY_BOOKS_JSON, null)
        if (savedJson != null) {
            runCatching {
                val arr = JSONArray(savedJson)
                val parsed = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val bookId = obj.getString("id")
                        add(
                            BookItem(
                                id = bookId,
                                title = obj.getString("title"),
                                author = obj.getString("author"),
                                chapterLabel = obj.getString("chapterLabel"),
                                chapterTitle = obj.getString("chapterTitle"),
                                content = obj.getString("content"),
                                currentPage = obj.optInt("currentPage", 1),
                                totalPages = obj.optInt("totalPages", 10),
                                coverMotif = runCatching {
                                    CoverMotif.valueOf(obj.optString("coverMotif", "HORIZON"))
                                }.getOrDefault(CoverMotif.HORIZON),
                                format = runCatching {
                                    BookFormat.valueOf(obj.optString("format", "TEXT"))
                                }.getOrDefault(BookFormat.TEXT),
                                pdfFilePath = obj.optString("pdfFilePath", "").ifBlank { null },
                                isBuiltInSample = obj.optBoolean("isBuiltInSample", bookId.startsWith("essay_"))
                            )
                        )
                    }
                }
                if (parsed.isNotEmpty()) return parsed
            }
        }
        return defaultSampleBooks()
    }

    private fun saveBooks(books: List<BookItem>) {
        val arr = JSONArray()
        books.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("author", b.author)
                    put("chapterLabel", b.chapterLabel)
                    put("chapterTitle", b.chapterTitle)
                    put("content", b.content)
                    put("currentPage", b.currentPage)
                    put("totalPages", b.totalPages)
                    put("coverMotif", b.coverMotif.name)
                    put("format", b.format.name)
                    if (b.pdfFilePath != null) put("pdfFilePath", b.pdfFilePath)
                    put("isBuiltInSample", b.isBuiltInSample)
                }
            )
        }
        prefs.edit().putString(KEY_BOOKS_JSON, arr.toString()).apply()
    }

    private fun loadNotes(): List<PaperNote> {
        val savedJson = prefs.getString(KEY_NOTES_JSON, null)
        if (savedJson != null) {
            runCatching {
                val arr = JSONArray(savedJson)
                return buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val checklistArr = obj.optJSONArray("checklist")
                        val checklist = buildList {
                            if (checklistArr != null) {
                                for (c in 0 until checklistArr.length()) {
                                    val cObj = checklistArr.getJSONObject(c)
                                    add(
                                        NoteChecklistItem(
                                            id = cObj.getString("id"),
                                            text = cObj.getString("text"),
                                            checked = cObj.optBoolean("checked", false)
                                        )
                                    )
                                }
                            }
                        }
                        add(
                            PaperNote(
                                id = obj.getString("id"),
                                bookId = obj.getString("bookId"),
                                bookTitle = obj.getString("bookTitle"),
                                pageNumber = obj.optInt("pageNumber", 1),
                                text = obj.getString("text"),
                                createdAtLabel = obj.optString("createdAtLabel", "p. 1"),
                                title = obj.optString("title", ""),
                                notebookLabel = obj.optString("notebookLabel", "PERSONAL NOTEBOOK"),
                                checklistHeader = obj.optString("checklistHeader", ""),
                                checklist = checklist
                            )
                        )
                    }
                }
            }
        }
        val todayStamp = java.text.SimpleDateFormat("d MMMM · h:mm a", java.util.Locale.getDefault())
            .format(java.util.Date())
            .uppercase(java.util.Locale.getDefault())
        return listOf(
            PaperNote(
                id = "seed_note_quiet_hour",
                bookId = QUICK_NOTE_BOOK_ID,
                bookTitle = "Reading notes",
                pageNumber = 0,
                title = "The quiet hour",
                notebookLabel = "PERSONAL NOTEBOOK",
                createdAtLabel = todayStamp,
                text = "I read a few pages before opening anything else. The book was still on the table where I'd left it, with the receipt marking my place.\n\nTomorrow: leave the book out again.",
                checklistHeader = "FOR THE WEEKEND",
                checklist = listOf(
                    NoteChecklistItem("chk_1", "Return Austen to the library", checked = true),
                    NoteChecklistItem("chk_2", "Look for a copy of Walden", checked = false),
                    NoteChecklistItem("chk_3", "Copy a passage into my notebook", checked = false)
                )
            ),
            PaperNote(
                id = "seed_note_1",
                bookId = "essay_matte_light",
                bookTitle = "Notes on Matte Light",
                pageNumber = 2,
                title = "Matte Light",
                notebookLabel = "READING HIGHLIGHT",
                text = "Reading comfort comes less from brightness than from removing mirror glare and sudden motion.",
                createdAtLabel = "P. 2"
            )
        )
    }

    private fun saveNotes(notes: List<PaperNote>) {
        val arr = JSONArray()
        notes.forEach { n ->
            val chkArr = JSONArray()
            n.checklist.forEach { c ->
                chkArr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("text", c.text)
                        put("checked", c.checked)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("bookId", n.bookId)
                    put("bookTitle", n.bookTitle)
                    put("pageNumber", n.pageNumber)
                    put("text", n.text)
                    put("createdAtLabel", n.createdAtLabel)
                    put("title", n.title)
                    put("notebookLabel", n.notebookLabel)
                    put("checklistHeader", n.checklistHeader)
                    put("checklist", chkArr)
                }
            )
        }
        prefs.edit().putString(KEY_NOTES_JSON, arr.toString()).apply()
    }

    private fun defaultSampleBooks(): List<BookItem> {
        return listOf(
            BookItem(
                id = "essay_matte_light",
                title = "Notes on Matte Light",
                author = "Paper Field Guide",
                chapterLabel = "Chapter I",
                chapterTitle = "Why Uncoated Pages Rest the Eye",
                currentPage = 2,
                totalPages = 6,
                coverMotif = CoverMotif.HORIZON,
                isBuiltInSample = true,
                content = """
                    Hold an uncoated sheet of cotton paper beside a pane of polished glass, and your eyes recognize the difference before you can name it. The glass throws back every lamp and window behind your shoulder. The paper drinks that light in, scattering it evenly until only the charcoal ink asks for your attention.

                    Most modern phones were built like shop windows: high saturation, gleaming highlights, and constant motion designed to catch a passing glance. That brilliance works well for a photograph or a map at noon, yet it wears down the reader who simply wishes to spend forty quiet minutes with a book before sleep.

                    When we soften contrast from stark white to warm cream, and replace infinite scrolling with deliberate page turns, the screen stops behaving like a broadcast. Each page stays still until your thumb moves it forward. There are no badges trembling in the corner, no glossy gradients sliding past, and no flicker of rapid transitions.

                    Even the spacing around a paragraph matters. Generous margins frame the block of prose the way a quiet room frames a conversation. You do not skim faster; instead, you notice the cadence of a sentence and remember where an idea sat on the page.

                    Turning a pocket display into paper is partly optics and partly restraint. Remove the neon accents, quiet the motion, warm the white point, and let the words stand alone.
                """.trimIndent()
            ),
            BookItem(
                id = "essay_quiet_hours",
                title = "The Quiet Hour",
                author = "M. K. Takahashi",
                chapterLabel = "Chapter II",
                chapterTitle = "Morning Without Feeds",
                currentPage = 1,
                totalPages = 5,
                coverMotif = CoverMotif.LEAF,
                isBuiltInSample = true,
                content = """
                    For several winters I kept a small notebook beside the kettle so I would not reach for a glowing timeline before breakfast. The habit worked at home, yet on trains and in waiting rooms I still carried only a phone.

                    What changed my mornings was not leaving the device behind, but changing its temperament. At seven in the morning a phone does not need sixty frames a second or a dozen competing color alerts. It only needs legible serif type on a calm ground.

                    Once the screen shifts to warm monochrome and pauses background motion, the impulse to check five apps in ninety seconds fades quickly. A long essay or a chapter of history suddenly feels at home in your hand.

                    Restraint in software is rare because stillness does not generate clicks. Yet stillness is precisely what turns a tool back into a companion.
                """.trimIndent()
            ),
            BookItem(
                id = "essay_typography",
                title = "Ink, Grain & Margin",
                author = "Clara Lindholm",
                chapterLabel = "Section III",
                chapterTitle = "Proportion on Small Screens",
                currentPage = 1,
                totalPages = 5,
                coverMotif = CoverMotif.GRID,
                isBuiltInSample = true,
                content = """
                    Good book typography rarely announces itself. When a serif typeface is set with steady line height and clear word spacing, the eye glides from left to right without stumbling at the end of a line.

                    On narrow handheld screens, cramped margins make every paragraph feel urgent and crowded. Giving text twenty-four pixels of breathing room on either side reduces line length to a comfortable measure and prevents accidental taps along the bezel.

                    Micro-dithering and warm off-white backgrounds serve a similar purpose: they break up the clinical uniformity of flat digital rectangles so long blocks of prose feel grounded and tactile.
                """.trimIndent()
            ),
            BookItem(
                id = "essay_energy",
                title = "Low-Energy Stillness",
                author = "Paper Engineering Notes",
                chapterLabel = "Appendix A",
                chapterTitle = "Refresh Cadence & Display Power",
                currentPage = 1,
                totalPages = 4,
                coverMotif = CoverMotif.LAMP,
                isBuiltInSample = true,
                content = """
                    A display spends energy in two main ways: illuminating pixels and redrawing frames. When you scroll continuously through a bright feed, the processor, graphics pipeline, and panel controller wake dozens of times each second.

                    In Paper Mode, reading views avoid continuous scrolling and animations altogether. On modern variable-refresh panels, holding a static page allows the display to step down to a low refresh cadence until you tap to turn the page.

                    Pairing Night Ink or reduced white-point cream tones with page-turn-only updates meaningfully reduces hourly drain during long reading sessions while keeping your phone immediately ready whenever you switch Paper Mode off.
                """.trimIndent()
            )
        )
    }

    companion object {
        private const val PREFS_NAME = "paper_library"
        private const val KEY_BOOKS_JSON = "books_json"
        private const val KEY_NOTES_JSON = "notes_json"
        private const val KEY_ACTIVE_BOOK = "active_book_id"
        const val QUICK_NOTE_BOOK_ID = "quick_note"
    }
}
