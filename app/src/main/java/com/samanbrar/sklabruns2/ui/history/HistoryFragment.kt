package com.samanbrar.sklabruns2.ui.history

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.samanbrar.sklabruns2.database.ExerciseDatabase
import com.samanbrar.sklabruns2.database.ExerciseRepository
import com.samanbrar.sklabruns2.database.ExerciseViewModel
import com.samanbrar.sklabruns2.database.ExerciseViewModelFactory
import com.samanbrar.sklabruns2.databinding.FragmentHistoryBinding
import com.samanbrar.sklabruns2.ui.start.MapDisplayActivity

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var listAdapter: HistoryListAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        val root: View = binding.root

        // Initialize RecyclerView
        listAdapter = HistoryListAdapter { exercise ->
            // This is the click listener. Check the input type and start the correct activity.
            val intent = if (exercise.inputType == 0) { // Manual Entry
                Intent(requireActivity(), HistoryDisplayActivity::class.java)
            } else { // GPS or Automatic, then a new view
                Intent(requireActivity(), DisplayMapHistoryActivity::class.java)
            }
            intent.putExtra(MapDisplayActivity.EXTRA_EXERCISE_ID, exercise.id)
            startActivity(intent)


        }

        binding.historyRecycler.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = listAdapter
        }

        // Setup ViewModel
        val dao = ExerciseDatabase.getInstance(requireActivity().application).exerciseDatabaseDao
        val repository = ExerciseRepository(dao)
        val factory = ExerciseViewModelFactory(repository)
        val viewModel = ViewModelProvider(this, factory)[ExerciseViewModel::class.java]

        // Observe changes in the database
        viewModel.allExercisesLiveData.observe(viewLifecycleOwner) {
            listAdapter.submitList(it)
        }

        return root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
