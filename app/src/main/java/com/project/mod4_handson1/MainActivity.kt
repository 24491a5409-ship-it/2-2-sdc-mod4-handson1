package com.project.mod4_handson1

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import project.project1.R
import project.project1.data.model.Note
import project.project1.databinding.ActivityMainBinding
import project.project1.ui.NotesAdapter
import project.project1.viewmodel.NoteViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var viewModel: NoteViewModel? = null
    private lateinit var adapter: NotesAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivityMainBinding.inflate(layoutInflater)
            setContentView(binding.root)

            setupRecyclerView()
            
            viewModel = try {
                ViewModelProvider(this)[NoteViewModel::class.java]
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }

            if (viewModel != null) {
                setupListeners()
                observeData()
            } else {
                Toast.makeText(this, "Error: Could not initialize ViewModel", Toast.LENGTH_LONG).show()
            }
            
        } catch (e: Exception) {
            e.printStackTrace()
            // This will show if setContentView or binding inflation fails
        }
    }

    private fun setupRecyclerView() {
        adapter = NotesAdapter { note ->
            showEditNoteDialog(note)
        }
        binding.recyclerViewNotes.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }
    }

    private fun setupListeners() {
        binding.fabAddNote.setOnClickListener {
            showAddNoteDialog()
        }

        binding.fabSync.setOnClickListener {
            viewModel?.syncNotes()
            Snackbar.make(binding.root, "Sync started...", Snackbar.LENGTH_SHORT).show()
        }

        binding.swipeRefreshLayout.setOnRefreshListener {
            viewModel?.syncNotes()
        }
    }

    private fun observeData() {
        viewModel?.allNotes?.observe(this) { notes ->
            adapter.submitList(notes)
            binding.swipeRefreshLayout.isRefreshing = false

            binding.textViewEmpty.visibility = if (notes.isNullOrEmpty()) View.VISIBLE else View.GONE
            binding.recyclerViewNotes.visibility = if (notes.isNullOrEmpty()) View.GONE else View.VISIBLE
        }

        viewModel?.syncStatus?.observe(this) { status ->
            binding.textViewSyncStatus.text = status
        }

        viewModel?.isOnline?.observe(this) { isOnline ->
            try {
                if (isOnline == true) {
                    binding.imageViewSyncStatus.setImageResource(R.drawable.ic_sync_online)
                    binding.textViewSyncStatus.text = "Online"
                } else {
                    binding.imageViewSyncStatus.setImageResource(R.drawable.ic_sync_offline)
                    binding.textViewSyncStatus.text = "Offline"
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun showAddNoteDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_note, null)
        val titleEditText = dialogView.findViewById<TextInputEditText>(R.id.editTextNoteTitle)
        val contentEditText = dialogView.findViewById<TextInputEditText>(R.id.editTextNoteContent)

        MaterialAlertDialogBuilder(this)
            .setTitle("Add New Note")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val title = titleEditText?.text?.toString() ?: ""
                val content = contentEditText?.text?.toString() ?: ""

                if (title.isNotEmpty() && content.isNotEmpty()) {
                    val note = Note(
                        title = title,
                        content = content,
                        timestamp = System.currentTimeMillis()
                    )
                    viewModel?.insertNote(note)
                    Toast.makeText(this, "Note saved locally", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showEditNoteDialog(note: Note) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_note, null)
        val titleEditText = dialogView.findViewById<TextInputEditText>(R.id.editTextNoteTitle)
        val contentEditText = dialogView.findViewById<TextInputEditText>(R.id.editTextNoteContent)

        titleEditText?.setText(note.title)
        contentEditText?.setText(note.content)

        MaterialAlertDialogBuilder(this)
            .setTitle("Edit Note")
            .setView(dialogView)
            .setPositiveButton("Update") { _, _ ->
                val title = titleEditText?.text?.toString() ?: ""
                val content = contentEditText?.text?.toString() ?: ""

                if (title.isNotEmpty() && content.isNotEmpty()) {
                    val updatedNote = note.copy(
                        title = title,
                        content = content,
                        isSynced = false
                    )
                    viewModel?.updateNote(updatedNote)
                }
            }
            .setNegativeButton("Delete") { _, _ ->
                viewModel?.deleteNote(note)
            }
            .setNeutralButton("Cancel", null)
            .show()
    }
}