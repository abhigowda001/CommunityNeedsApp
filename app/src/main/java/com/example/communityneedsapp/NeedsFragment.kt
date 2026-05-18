package com.example.communityneedsapp

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class NeedsFragment : Fragment() {

    private lateinit var rvExploreNeeds: RecyclerView
    private lateinit var etSearchNeeds: EditText
    private lateinit var adapter: NeedAdapter

    private val allNeedsList = mutableListOf<Need>()
    private val filteredList = mutableListOf<Need>()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_needs, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        rvExploreNeeds = view.findViewById(R.id.rvExploreNeeds)
        etSearchNeeds = view.findViewById(R.id.etSearchNeeds)

        rvExploreNeeds.layoutManager = LinearLayoutManager(requireContext())

        // Passing false because we don't want the delete button showing up here
        adapter = NeedAdapter(filteredList, false, null)
        rvExploreNeeds.adapter = adapter

        fetchExploreNeeds()
        setupSearchFilter()
    }

    private fun fetchExploreNeeds() {
        db.collection("needs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { value, error ->
                if (error != null) return@addSnapshotListener

                if (value != null) {
                    allNeedsList.clear()
                    for (doc in value.documents) {
                        val need = doc.toObject(Need::class.java)
                        if (need != null) allNeedsList.add(need)
                    }
                    // When data loads, show everything by default
                    filterList(etSearchNeeds.text.toString())
                }
            }
    }

    private fun setupSearchFilter() {
        etSearchNeeds.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterList(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun filterList(query: String) {
        filteredList.clear()
        if (query.isBlank()) {
            filteredList.addAll(allNeedsList)
        } else {
            val lowerCaseQuery = query.lowercase()
            for (need in allNeedsList) {
                // Search by title or description
                if (need.title.lowercase().contains(lowerCaseQuery) ||
                    need.description.lowercase().contains(lowerCaseQuery)) {
                    filteredList.add(need)
                }
            }
        }
        adapter.notifyDataSetChanged()
    }
}