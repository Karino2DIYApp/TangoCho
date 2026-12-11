package io.github.karino2.tangocho

import android.content.Intent
import android.os.Bundle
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
    private lateinit var btnBackToDecks: Button
    private lateinit var btnEditCurrentDeck: Button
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
    private var currentCardIndex: Int = 0
    private var isShowingAnswer: Boolean = false




    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_study_card)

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
        btnBackToDecks = findViewById(R.id.btn_back_to_decks)
        btnEditCurrentDeck = findViewById(R.id.btn_edit_current_deck)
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

        btnBackToDecks.setOnClickListener {
            finish()
        }

        btnEditCurrentDeck.setOnClickListener {
            val intent = Intent(this, EditCardActivity::class.java).apply {
                putExtra(EditCardActivity.EXTRA_DECK_URI, deckFile.uri.toString())
            }
            startActivity(intent)
        }

        cvFlashcard.setOnClickListener {
            if (currentDeckCards.isNotEmpty()) {
                isShowingAnswer = !isShowingAnswer
                updateStudyCardContent()
            }
        }

        val deckName = deckFile.name ?: "Deck"
        tvStudyDeckTitle.text = deckName

        loadDeckData()
        updateStudyUI()
    }

    override fun onResume() {
        super.onResume()
        // Reload deck data in case cards were modified in EditCardActivity
        loadDeckData()
        updateStudyUI()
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

        val progress = ProgressManager.loadProgress(contentResolver, deckFile, cards.size)

        currentDeckCards.clear()
        currentDeckCards.addAll(cards)

        currentDeckProgress.clear()
        currentDeckProgress.addAll(progress)

        if (currentCardIndex >= currentDeckCards.size) {
            currentCardIndex = maxOf(0, currentDeckCards.size - 1)
        }
        isShowingAnswer = false
    }

    private fun rateCard(quality: Int) {
        if (currentCardIndex !in currentDeckCards.indices || currentCardIndex !in currentDeckProgress.indices) return

        val currentProg = currentDeckProgress[currentCardIndex]
        val newProg = Sm2Algorithm.calculate(currentProg, quality)
        currentDeckProgress[currentCardIndex] = newProg

        ProgressManager.saveProgress(contentResolver, deckListDir, deckFile, currentDeckProgress)

        isShowingAnswer = false
        if (currentCardIndex < currentDeckCards.size - 1) {
            currentCardIndex++
            updateStudyUI()
        } else {
            Toast.makeText(this, "Deck study completed!", Toast.LENGTH_SHORT).show()
            currentCardIndex = 0
            updateStudyUI()
        }
    }

    private fun updateStudyUI() {
        if (currentDeckCards.isEmpty()) {
            tvStudyEmptyState.visibility = View.VISIBLE
            cvFlashcard.visibility = View.GONE
            tvCardProgress.visibility = View.GONE
            layoutStudyRatings.visibility = View.GONE
        } else {
            tvStudyEmptyState.visibility = View.GONE
            cvFlashcard.visibility = View.VISIBLE
            tvCardProgress.visibility = View.VISIBLE

            if (currentCardIndex !in currentDeckCards.indices) {
                currentCardIndex = maxOf(0, currentDeckCards.size - 1)
            }

            tvCardProgress.text = "Card ${currentCardIndex + 1} of ${currentDeckCards.size}"
            updateStudyCardContent()

            layoutStudyRatings.visibility = View.VISIBLE
        }
    }

    private fun updateStudyCardContent() {
        if (currentDeckCards.isEmpty() || currentCardIndex !in currentDeckCards.indices) return
        val card = currentDeckCards[currentCardIndex]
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
