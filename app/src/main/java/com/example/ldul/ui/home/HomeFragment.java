package com.example.ldul.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.ldul.data.entity.Level;
import com.example.ldul.databinding.FragmentHomeBinding;
import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private HomeViewModel homeViewModel;
    private LevelAdapter adapter;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        homeViewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adapter = new LevelAdapter(level -> {
            Bundle bundle = new Bundle();
            bundle.putInt("levelId", level.id);
            Navigation.findNavController(view).navigate(com.example.ldul.R.id.action_home_to_lesson, bundle);
        });

        binding.recyclerLevels.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.recyclerLevels.setAdapter(adapter);

        homeViewModel.getAllLevels().observe(getViewLifecycleOwner(), levels -> {
            if (levels == null || levels.isEmpty()) {
                insertDummyLevels();
            } else {
                adapter.setLevels(levels);
                int unlocked = 0;
                for (Level level : levels) {
                    if (level.unlocked) unlocked++;
                }
                int completed = Math.max(0, unlocked - 1);
                binding.textProgressSummary.setText("Completed " + completed + " / 10 levels");
                binding.progressHome.setProgress((int) ((completed / 10f) * 100));
            }
        });

        homeViewModel.getUser().observe(getViewLifecycleOwner(), user -> {
            if (user != null) {
                binding.textHomeStreak.setText(String.valueOf(user.streak));
                binding.textHomeMaxStreak.setText(String.valueOf(user.maxStreak));
            }
        });

        binding.buttonRefreshQuestions.setOnClickListener(v -> homeViewModel.syncQuestionsFromSupabase());

        homeViewModel.getSyncStatus().observe(getViewLifecycleOwner(), status -> {
            if (status != null && !status.trim().isEmpty()) {
                Toast.makeText(getContext(), status, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void insertDummyLevels() {
        List<Level> levels = new ArrayList<>();
        levels.add(new Level(1, "Syntax & Print", "Easy", true));
        levels.add(new Level(2, "Variables", "Easy", false));
        levels.add(new Level(3, "Conditionals", "Easy-Medium", false));
        levels.add(new Level(4, "Loops", "Medium", false));
        levels.add(new Level(5, "Functions", "Medium", false));
        levels.add(new Level(6, "Lists", "Medium", false));
        levels.add(new Level(7, "Dictionaries", "Medium-Hard", false));
        levels.add(new Level(8, "File Handling", "Hard", false));
        levels.add(new Level(9, "OOP", "Hard", false));
        levels.add(new Level(10, "Problem Solving", "Very Hard", false));
        homeViewModel.insertInitialData(levels);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}