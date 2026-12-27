package io.github.karino2.tangocho

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.documentfile.provider.DocumentFile
import com.google.android.material.card.MaterialCardView
import androidx.core.net.toUri

class StudyCardActivity : AppCompatActivity() {

    // Study Mode Views
    private lateinit var tvStudyDeckTitle: TextView
    private lateinit var tvCardProgress: TextView
    private lateinit var cvFlashcard: MaterialCardView
    private lateinit var tvCardLabel: TextView
    private lateinit var tvCardText: TextView
    private lateinit var tvStudyEmptyState: TextView
    private lateinit var layoutStudyRatings: View
    private lateinit var btnRatingAgain: Button
    private lateinit var btnRatingHard: Button
    private lateinit var btnRatingGood: Button
    private lateinit var btnRatingEasy: Button

    // State
    private lateinit var deckFile: DocumentFile
    private lateinit var deckListDir: DocumentFile
    private val currentDeckCards = mutableListOf<Flashcard>()
    private val currentDeckProgress = mutableListOf<CardProgress>()
    private val dueCardIndices = mutableListOf<Int>()
    private val againCardIndices = mutableSetOf<Int>()
    private var currentSessionIndex: Int = 0
    private var isShowingAnswer: Boolean = false
    private var isProgressDirty: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_study_card)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        val deckUriString = intent.getStringExtra(EXTRA_DECK_URI)
        val deckDirUriString = intent.getStringExtra(EXTRA_DECK_DIR_URI)
        if (deckUriString == null || deckDirUriString == null) {
            Toast.makeText(this, "No deck URI provided", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        val dfile = DocumentFile.fromSingleUri(this, deckUriString.toUri())
        val ddir =  DocumentFile.fromTreeUri(this, deckDirUriString.toUri())

        if (dfile == null || ddir == null) {
            Toast.makeText(this, "Deck file uri is stale.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        deckFile = dfile
        deckListDir = ddir

        // Initialize Study Mode Views
        tvStudyDeckTitle = findViewById(R.id.tv_study_deck_title)
        tvCardProgress = findViewById(R.id.tv_card_progress)
        cvFlashcard = findViewById(R.id.cv_flashcard)
        tvCardLabel = findViewById(R.id.tv_card_label)
        tvCardText = findViewById(R.id.tv_card_text)
        tvStudyEmptyState = findViewById(R.id.tv_study_empty_state)
        layoutStudyRatings = findViewById(R.id.layout_study_ratings)
        btnRatingAgain = findViewById(R.id.btn_rating_again)
        btnRatingHard = findViewById(R.id.btn_rating_hard)
        btnRatingGood = findViewById(R.id.btn_rating_good)
        btnRatingEasy = findViewById(R.id.btn_rating_easy)

        btnRatingAgain.setOnClickListener { rateCard(1) }
        btnRatingHard.setOnClickListener { rateCard(3) }
        btnRatingGood.setOnClickListener { rateCard(4) }
        btnRatingEasy.setOnClickListener { rateCard(5) }

        cvFlashcard.setOnClickListener {
            if (dueCardIndices.isNotEmpty() && currentSessionIndex in dueCardIndices.indices) {
                isShowingAnswer = !isShowingAnswer
                updateStudyCardContent()
            }
        }

        val deckName = deckFile.name ?: "Deck"
        tvStudyDeckTitle.text = deckName

        loadDeckData()
        updateStudyUI()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_study_card, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            R.id.action_edit_deck -> {
                val intent = Intent(this, EditCardActivity::class.java).apply {
                    putExtra(EditCardActivity.EXTRA_DECK_URI, deckFile.uri.toString())
                    putExtra(EditCardActivity.EXTRA_DECK_DIR_URI, deckListDir.uri.toString())
                }
                startActivity(intent)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onResume() {
        super.onResume()
        // Reload deck data in case cards were modified in EditCardActivity
        loadDeckData()
        updateStudyUI()
    }

    override fun onStop() {
        super.onStop()
        saveProgressIfNeeded()
    }

    private fun saveProgressIfNeeded() {
        if (isProgressDirty) {
            ProgressManager.saveProgress(contentResolver, deckListDir, deckFile, currentDeckProgress)
            isProgressDirty = false
        }
    }

    private fun loadDeckData() {
        val cards = try {
            contentResolver.openInputStream(deckFile.uri)?.use { inputStream ->
                CardParser.parseCards(inputStream)
            } ?: emptyList()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Failed to read deck file: ${e.message}", Toast.LENGTH_SHORT).show()
            emptyList()
        }

        val progress = ProgressManager.loadProgress(contentResolver, deckListDir, deckFile, cards.size)

        currentDeckCards.clear()
        currentDeckCards.addAll(cards)

        currentDeckProgress.clear()
        currentDeckProgress.addAll(progress)

        dueCardIndices.clear()
        againCardIndices.clear()
        val currentTime = System.currentTimeMillis()
        for (i in currentDeckCards.indices) {
            val prog = if (i < currentDeckProgress.size) currentDeckProgress[i] else CardProgress.DEFAULT
            if (prog.dueDate <= currentTime) {
                dueCardIndices.add(i)
            }
        }
        dueCardIndices.shuffle()

        if (currentSessionIndex >= dueCardIndices.size) {
            currentSessionIndex = maxOf(0, dueCardIndices.size - 1)
        }
        isShowingAnswer = false
    }

    private fun rateCard(quality: Int) {
        if (currentSessionIndex !in dueCardIndices.indices) return

        val cardIndex = dueCardIndices[currentSessionIndex]
        if (cardIndex !in currentDeckCards.indices || cardIndex !in currentDeckProgress.indices) return

        if (quality < 3) {
            againCardIndices.add(cardIndex)
        }

        val currentProg = currentDeckProgress[cardIndex]
        val newProg = Sm2Algorithm.calculate(currentProg, quality)
        currentDeckProgress[cardIndex] = newProg

        isProgressDirty = true

        isShowingAnswer = false
        currentSessionIndex++
        if (currentSessionIndex >= dueCardIndices.size) {
            if (againCardIndices.isNotEmpty()) {
                dueCardIndices.clear()
                dueCardIndices.addAll(againCardIndices.shuffled())
                againCardIndices.clear()
                currentSessionIndex = 0
            } else {
                Toast.makeText(this, "Deck study completed!", Toast.LENGTH_SHORT).show()
                dueCardIndices.clear()
                currentSessionIndex = 0
                saveProgressIfNeeded()
            }
        }
        updateStudyUI()
    }

    private fun updateStudyUI() {
        if (currentSessionIndex >= dueCardIndices.size && dueCardIndices.isNotEmpty()) {
            if (againCardIndices.isNotEmpty()) {
                dueCardIndices.clear()
                dueCardIndices.addAll(againCardIndices.shuffled())
                againCardIndices.clear()
                currentSessionIndex = 0
            } else {
                dueCardIndices.clear()
                currentSessionIndex = 0
            }
        }

        if (currentDeckCards.isEmpty()) {
            tvStudyEmptyState.text = "This deck is empty.\nNo cards found to study."
            tvStudyEmptyState.visibility = View.VISIBLE
            cvFlashcard.visibility = View.GONE
            tvCardProgress.visibility = View.GONE
            layoutStudyRatings.visibility = View.GONE
        } else if (dueCardIndices.isEmpty()) {
            tvStudyEmptyState.text = "No cards due for review right now!"
            tvStudyEmptyState.visibility = View.VISIBLE
            cvFlashcard.visibility = View.GONE
            tvCardProgress.visibility = View.GONE
            layoutStudyRatings.visibility = View.GONE
        } else {
            tvStudyEmptyState.visibility = View.GONE
            cvFlashcard.visibility = View.VISIBLE
            tvCardProgress.visibility = View.VISIBLE

            if (currentSessionIndex !in dueCardIndices.indices) {
                currentSessionIndex = maxOf(0, dueCardIndices.size - 1)
            }

            tvCardProgress.text = "Card ${currentSessionIndex + 1} of ${dueCardIndices.size}"
            updateStudyCardContent()

            layoutStudyRatings.visibility = View.VISIBLE
        }
    }

    private fun updateStudyCardContent() {
        if (dueCardIndices.isEmpty() || currentSessionIndex !in dueCardIndices.indices) return
        val cardIndex = dueCardIndices[currentSessionIndex]
        if (cardIndex !in currentDeckCards.indices) return
        val card = currentDeckCards[cardIndex]
        if (isShowingAnswer) {
            tvCardLabel.text = "ANSWER"
            tvCardText.text = if (card.back.isNotEmpty()) card.back else "(No answer provided)"
        } else {
            tvCardLabel.text = "QUESTION"
            tvCardText.text = card.front
        }
    }

    companion object {
        const val EXTRA_DECK_URI = "extra_deck_uri"
        const val EXTRA_DECK_DIR_URI = "extra_deck_dir_uri"
    }
}
