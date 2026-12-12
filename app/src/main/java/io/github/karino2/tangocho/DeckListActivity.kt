package io.github.karino2.tangocho

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class DeckItem(
    val file: DocumentFile,
    val totalCards: Int,
    val dueCards: Int
)

class DeckListActivity : AppCompatActivity() {

    // Deck List Views
    private lateinit var tvFolderPath: TextView
    private lateinit var btnSelectFolder: Button
    private lateinit var btnCreateDeck: Button
    private lateinit var listViewDecks: ListView
    private lateinit var tvEmptyState: TextView

    // Folder and Deck state
    private var currentFolderUri: Uri? = null
    private var currentFolderFile: DocumentFile? = null
    private val deckItems = mutableListOf<DeckItem>()
    private lateinit var deckAdapter: DeckAdapter

    private val openDocumentTreeLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            try {
                contentResolver.takePersistableUriPermission(uri, flags)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            saveFolderUri(uri)
            onFolderSelected(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_deck_list)

        tvFolderPath = findViewById(R.id.tv_folder_path)
        btnSelectFolder = findViewById(R.id.btn_select_folder)
        btnCreateDeck = findViewById(R.id.btn_create_deck)
        listViewDecks = findViewById(R.id.listViewDecks)
        tvEmptyState = findViewById(R.id.tv_empty_state)

        deckAdapter = DeckAdapter(
            context = this,
            items = deckItems,
            onDeckClick = { file -> openStudyCardActivity(currentFolderUri!!, file.uri) },
            onEditClick = { file -> openEditCardActivity(currentFolderUri!!, file.uri) },
            onDeleteClick = { fileToDelete -> confirmAndDeleteDeck(fileToDelete) }
        )
        listViewDecks.adapter = deckAdapter

        btnSelectFolder.setOnClickListener {
            openDocumentTreeLauncher.launch(null)
        }

        btnCreateDeck.setOnClickListener {
            promptCreateDeckDialog()
        }

        loadSavedFolderUri()
    }

    override fun onResume() {
        super.onResume()
        currentFolderFile?.let {
            refreshDeckList()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_deck_list, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_reload -> {
                Toast.makeText(this, "Reload", Toast.LENGTH_SHORT).show()
                refreshDeckList()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun getPrefs() = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)

    private fun saveFolderUri(uri: Uri) {
        getPrefs().edit().putString(KEY_FOLDER_URI, uri.toString()).apply()
    }

    private fun loadSavedFolderUri() {
        val uriStr = getPrefs().getString(KEY_FOLDER_URI, null)
        if (uriStr != null) {
            val uri = Uri.parse(uriStr)
            onFolderSelected(uri)
        } else {
            updateFolderUI(null)
        }
    }

    private fun onFolderSelected(uri: Uri) {
        currentFolderUri = uri
        val treeFile = DocumentFile.fromTreeUri(this, uri)
        if (treeFile != null && treeFile.exists() && treeFile.isDirectory) {
            currentFolderFile = treeFile
            updateFolderUI(treeFile)
            refreshDeckList()
        } else {
            currentFolderFile = null
            updateFolderUI(null)
            Toast.makeText(this, "Selected folder is inaccessible", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateFolderUI(folderFile: DocumentFile?) {
        if (folderFile != null) {
            val name = folderFile.name ?: currentFolderUri?.toString() ?: "Selected Folder"
            tvFolderPath.text = name
            btnCreateDeck.isEnabled = true
        } else {
            tvFolderPath.text = "No folder selected"
            btnCreateDeck.isEnabled = false
            deckItems.clear()
            deckAdapter.notifyDataSetChanged()
            updateEmptyState()
        }
    }

    private fun refreshDeckList() {
        val folder = currentFolderFile
        if (folder == null || !folder.exists()) {
            deckItems.clear()
            deckAdapter.notifyDataSetChanged()
            updateEmptyState()
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            val files = folder.listFiles()
            val filtered = files.filter { file ->
                file.isFile && DeckFileManager.isDeckFile(file.name, file.type)
            }.sortedBy { it.name?.lowercase() ?: "" }

            val items = filtered.map { file ->
                val cards = try {
                    contentResolver.openInputStream(file.uri)?.use { inputStream ->
                        CardParser.parseCards(inputStream)
                    } ?: emptyList()
                } catch (e: Exception) {
                    emptyList()
                }
                val totalCards = cards.size
                val progressList = ProgressManager.loadProgress(contentResolver, folder, file, totalCards)
                val dueCards = progressList.count { it.dueDate <= System.currentTimeMillis() }
                DeckItem(file, totalCards, dueCards)
            }

            withContext(Dispatchers.Main) {
                deckItems.clear()
                deckItems.addAll(items)
                deckAdapter.notifyDataSetChanged()
                updateEmptyState()
            }
        }
    }

    private fun updateEmptyState() {
        if (currentFolderFile == null) {
            tvEmptyState.visibility = View.VISIBLE
            tvEmptyState.text = "No folder selected.\nClick 'Select Folder' to choose a deck directory."
            listViewDecks.visibility = View.GONE
        } else if (deckItems.isEmpty()) {
            tvEmptyState.visibility = View.VISIBLE
            tvEmptyState.text = "No deck files (.txt) found in selected folder.\nClick 'Create Deck' to add a new deck file."
            listViewDecks.visibility = View.GONE
        } else {
            tvEmptyState.visibility = View.GONE
            listViewDecks.visibility = View.VISIBLE
        }
    }

    private fun openStudyCardActivity(deckListDir: Uri, deckUri: Uri) {
        val intent = Intent(this, StudyCardActivity::class.java).apply {
            putExtra(StudyCardActivity.EXTRA_DECK_DIR_URI, deckListDir.toString())
            putExtra(StudyCardActivity.EXTRA_DECK_URI, deckUri.toString())
        }
        startActivity(intent)
    }

    private fun openEditCardActivity(deckListDir: Uri, uri: Uri) {
        val intent = Intent(this, EditCardActivity::class.java).apply {
            putExtra(EditCardActivity.EXTRA_DECK_DIR_URI, deckListDir.toString())
            putExtra(EditCardActivity.EXTRA_DECK_URI, uri.toString())
        }
        startActivity(intent)
    }

    private fun promptCreateDeckDialog() {
        val folder = currentFolderFile
        if (folder == null || !folder.canWrite()) {
            Toast.makeText(this, "Cannot write to selected folder", Toast.LENGTH_SHORT).show()
            return
        }

        val input = EditText(this).apply {
            hint = "deck_name.txt"
            inputType = InputType.TYPE_CLASS_TEXT
        }

        AlertDialog.Builder(this)
            .setTitle("Create New Deck File")
            .setMessage("Enter deck file name:")
            .setView(input)
            .setPositiveButton("Create") { _, _ ->
                val rawName = input.text.toString().trim()
                if (rawName.isNotEmpty()) {
                    val name = DeckFileManager.ensureTxtExtension(rawName)
                    createDeckFile(folder, name)
                } else {
                    Toast.makeText(this, "File name cannot be empty", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun createDeckFile(folder: DocumentFile, fileName: String) {
        try {
            val existing = folder.findFile(fileName)
            if (existing != null && existing.exists()) {
                Toast.makeText(this, "File '$fileName' already exists", Toast.LENGTH_SHORT).show()
                return
            }
            val newFile = folder.createFile("text/plain", fileName)
            if (newFile != null) {
                Toast.makeText(this, "Created deck '$fileName'", Toast.LENGTH_SHORT).show()
                refreshDeckList()
            } else {
                Toast.makeText(this, "Failed to create deck file", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error creating deck file: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmAndDeleteDeck(file: DocumentFile) {
        val fileName = file.name ?: "selected file"
        AlertDialog.Builder(this)
            .setTitle("Delete Deck")
            .setMessage("Are you sure you want to delete '$fileName'?")
            .setPositiveButton("Delete") { _, _ ->
                if (file.delete()) {
                    Toast.makeText(this, "Deleted '$fileName'", Toast.LENGTH_SHORT).show()
                    refreshDeckList()
                } else {
                    Toast.makeText(this, "Failed to delete file", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    companion object {
        private const val PREFS_NAME = "tangocho_prefs"
        private const val KEY_FOLDER_URI = "folder_uri"
    }

    class DeckAdapter(
        private val context: Context,
        private val items: List<DeckItem>,
        private val onDeckClick: (DocumentFile) -> Unit,
        private val onEditClick: (DocumentFile) -> Unit,
        private val onDeleteClick: (DocumentFile) -> Unit
    ) : BaseAdapter() {

        override fun getCount(): Int = items.size
        override fun getItem(position: Int): Any = items[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: LayoutInflater.from(context)
                .inflate(R.layout.item_deck_file, parent, false)
            val item = items[position]

            val tvDeckName = view.findViewById<TextView>(R.id.tv_deck_name)
            val tvDeckStats = view.findViewById<TextView>(R.id.tv_deck_stats)
            val btnEditDeck = view.findViewById<Button>(R.id.btn_edit_deck)
            val btnDeleteDeck = view.findViewById<Button>(R.id.btn_delete_deck)

            tvDeckName.text = item.file.name ?: "Unnamed File"
            tvDeckStats.text = "(${item.dueCards}/${item.totalCards})"

            view.setOnClickListener {
                onDeckClick(item.file)
            }
            btnEditDeck.setOnClickListener {
                onEditClick(item.file)
            }
            btnDeleteDeck.setOnClickListener {
                onDeleteClick(item.file)
            }

            return view
        }
    }
}
