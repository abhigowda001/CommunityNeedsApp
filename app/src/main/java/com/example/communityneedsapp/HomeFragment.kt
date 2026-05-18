package com.example.communityneedsapp

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class HomeFragment : Fragment() {

    private lateinit var rvNeeds: RecyclerView
    private lateinit var needAdapter: NeedAdapter
    private val needsList = mutableListOf<Need>()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Find the RecyclerView inside the Fragment's view
        rvNeeds = view.findViewById(R.id.rvNeeds)
        rvNeeds.layoutManager = LinearLayoutManager(requireContext())

        needAdapter = NeedAdapter(needsList)
        rvNeeds.adapter = needAdapter

        fetchNeedsFromFirebase()
    }

    private fun fetchNeedsFromFirebase() {
        db.collection("needs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { value, error ->
                if (error != null) return@addSnapshotListener

                if (value != null) {
                    needsList.clear()
                    for (doc in value.documents) {
                        val need = doc.toObject(Need::class.java)
                        if (need != null) needsList.add(need)
                    }
                    needAdapter.notifyDataSetChanged()
                }
            }
    }
}