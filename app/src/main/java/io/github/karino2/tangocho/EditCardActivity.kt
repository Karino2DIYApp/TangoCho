package io.github.karino2.tangocho

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.documentfile.provider.DocumentFile
import androidx.core.net.toUri

class EditCardActivity : AppCompatActivity() {

    private lateinit var tvEditorDeckTitle: TextView
    private lateinit var btnEditorAddCard: Button
    private lateinit var listViewCards: ListView
    private lateinit var tvEditorEmptyState: TextView

    private var deckFile: DocumentFile? = null
    private var deckListDir: DocumentFile? = null
    private val editingDeckLines = mutableListOf<DeckLine>()
    private val editingCards = mutableListOf<Flashcard>()
    private val editingProgress = mutableListOf<CardProgress>()
    private lateinit var cardAdapter: CardAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_card)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val uriString = intent.getStringExtra(EXTRA_DECK_URI)
        val deckDirUriString = intent.getStringExtra(EXTRA_DECK_DIR_URI)
        if (uriString == null) {
            Toast.makeText(this, "No deck URI provided", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val uri = Uri.parse(uriString)
        deckFile = DocumentFile.fromSingleUri(this, uri)
        if (deckFile == null || !deckFile!!.exists()) {
            Toast.makeText(this, "Deck file not found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        deckListDir = if (deckDirUriString != null) {
            DocumentFile.fromTreeUri(this, deckDirUriString.toUri())
        } else {
            deckFile?.parentFile
        }

        tvEditorDeckTitle = findViewById(R.id.tv_editor_deck_title)
        btnEditorAddCard = findViewById(R.id.btn_editor_add_card)
        listViewCards = findViewById(R.id.listViewCards)
        tvEditorEmptyState = findViewById(R.id.tv_editor_empty_state)

        cardAdapter = CardAdapter(
            context = this,
            cards = editingCards,
            onEditClick = { position, card -> promptEditCardDialog(position, card) },
            onDeleteClick = { position, card -> confirmAndDeleteCard(position, card) }
        )
        listViewCards.adapter = cardAdapter

        btnEditorAddCard.setOnClickListener {
            promptAddCardDialog()
        }

        val deckName = deckFile?.name ?: "Edit Deck"
        tvEditorDeckTitle.text = deckName

        loadDeckCards()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun loadDeckCards() {
        val file = deckFile ?: return
        val deckLines = try {
            contentResolver.openInputStream(file.uri)?.use { inputStream ->
                CardParser.parseDeckLines(inputStream)
            } ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Failed to read deck file: ${e.message}", Toast.LENGTH_SHORT).show()
            emptyList()
        }

        editingDeckLines.clear()
        editingDeckLines.addAll(deckLines)
        syncEditingCardsFromLines()

        val cards = editingCards
        val dir = deckListDir
        val progress = if (dir != null) {
            ProgressManager.loadProgress(contentResolver, dir, file, cards.size)
        } else {
            List(cards.size) { CardProgress.DEFAULT }
        }
        editingProgress.clear()
        editingProgress.addAll(progress)

        cardAdapter.notifyDataSetChanged()
        updateEditorEmptyState()
    }

    private fun syncEditingCardsFromLines() {
        editingCards.clear()
        for (line in editingDeckLines) {
            if (line is DeckLine.Card) {
                editingCards.add(line.card)
            }
        }
    }

    private fun findDeckLineIndexForCardIndex(cardIndex: Int): Int {
        var cardCount = 0
        for (i in editingDeckLines.indices) {
            if (editingDeckLines[i] is DeckLine.Card) {
                if (cardCount == cardIndex) return i
                cardCount++
            }
        }
        return -1
    }

    private fun updateEditorEmptyState() {
        if (editingCards.isEmpty()) {
            tvEditorEmptyState.visibility = View.VISIBLE
            listViewCards.visibility = View.GONE
        } else {
            tvEditorEmptyState.visibility = View.GONE
            listViewCards.visibility = View.VISIBLE
        }
    }

    private fun saveEditingDeckToFile(): Boolean {
        val file = deckFile ?: return false
        val dir = deckListDir
        val success = try {
            contentResolver.openOutputStream(file.uri, "wt")?.use { outputStream ->
                CardSerializer.serializeDeckLinesToOutputStream(editingDeckLines, outputStream)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Failed to save deck file: ${e.message}", Toast.LENGTH_SHORT).show()
            false
        }
        if (success && dir != null) {
            ProgressManager.saveProgress(contentResolver, dir, file, editingProgress)
        }
        return success
    }

    private fun promptAddCardDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_card, null)
        val etFront = dialogView.findViewById<EditText>(R.id.et_card_front)
        val etBack = dialogView.findViewById<EditText>(R.id.et_card_back)

        AlertDialog.Builder(this)
            .setTitle("Add New Card")
            .setView(dialogView)
            .setPositiveButton("Add") { _, _ ->
                val front = etFront.text.toString().trim()
                val back = etBack.text.toString().trim()
                if (front.isNotEmpty() || back.isNotEmpty()) {
                    editingDeckLines.add(DeckLine.Card(Flashcard(front, back)))
                    editingProgress.add(CardProgress.DEFAULT)
                    syncEditingCardsFromLines()
                    cardAdapter.notifyDataSetChanged()
                    updateEditorEmptyState()
                    saveEditingDeckToFile()
                } else {
                    Toast.makeText(this, "Card cannot be completely empty", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun promptEditCardDialog(position: Int, card: Flashcard) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_edit_card, null)
        val etFront = dialogView.findViewById<EditText>(R.id.et_card_front)
        val etBack = dialogView.findViewById<EditText>(R.id.et_card_back)

        etFront.setText(card.front)
        etBack.setText(card.back)

        AlertDialog.Builder(this)
            .setTitle("Edit Card")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val front = etFront.text.toString().trim()
                val back = etBack.text.toString().trim()
                if (front.isNotEmpty() || back.isNotEmpty()) {
                    val lineIndex = findDeckLineIndexForCardIndex(position)
                    if (lineIndex != -1) {
                        editingDeckLines[lineIndex] = DeckLine.Card(Flashcard(front, back))
                        syncEditingCardsFromLines()
                        cardAdapter.notifyDataSetChanged()
                        updateEditorEmptyState()
                        saveEditingDeckToFile()
                    }
                } else {
                    Toast.makeText(this, "Card cannot be completely empty", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmAndDeleteCard(position: Int, card: Flashcard) {
        val cardText = if (card.front.isNotEmpty()) card.front else card.back
        AlertDialog.Builder(this)
            .setTitle("Delete Card")
            .setMessage("Are you sure you want to delete '$cardText'?")
            .setPositiveButton("Delete") { _, _ ->
                val lineIndex = findDeckLineIndexForCardIndex(position)
                if (lineIndex != -1) {
                    editingDeckLines.removeAt(lineIndex)
                    if (position in editingProgress.indices) {
                        editingProgress.removeAt(position)
                    }
                    syncEditingCardsFromLines()
                    cardAdapter.notifyDataSetChanged()
                    updateEditorEmptyState()
                    saveEditingDeckToFile()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    companion object {
        const val EXTRA_DECK_URI = "extra_deck_uri"
        const val EXTRA_DECK_DIR_URI = "extra_deck_dir_uri"
    }

    class CardAdapter(
        private val context: Context,
        private val cards: List<Flashcard>,
        private val onEditClick: (Int, Flashcard) -> Unit,
        private val onDeleteClick: (Int, Flashcard) -> Unit
    ) : BaseAdapter() {

        override fun getCount(): Int = cards.size
        override fun getItem(position: Int): Any = cards[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: LayoutInflater.from(context)
                .inflate(R.layout.item_card_editor, parent, false)
            val card = cards[position]

            val tvFrontText = view.findViewById<TextView>(R.id.tv_card_front_text)
            val tvBackText = view.findViewById<TextView>(R.id.tv_card_back_text)
            val btnEditCard = view.findViewById<Button>(R.id.btn_edit_card)
            val btnDeleteCard = view.findViewById<Button>(R.id.btn_delete_card)

            tvFrontText.text = if (card.front.isNotEmpty()) card.front else "(Empty)"
            tvBackText.text = if (card.back.isNotEmpty()) card.back else "(Empty)"

            btnEditCard.setOnClickListener {
                onEditClick(position, card)
            }
            btnDeleteCard.setOnClickListener {
                onDeleteClick(position, card)
            }

            return view
        }
    }
}
