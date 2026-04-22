package com.example.ldul.ui.profile;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import com.google.android.material.card.MaterialCardView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.example.ldul.auth.SupabaseAuthManager;
import com.example.ldul.databinding.FragmentProfileBinding;
import com.example.ldul.data.entity.Level;
import com.example.ldul.ui.auth.AuthActivity;
import java.util.ArrayList;
import java.util.List;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private ProfileViewModel profileViewModel;
    private SupabaseAuthManager authManager;
    private int completedLevels = 0;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        profileViewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        authManager = new SupabaseAuthManager(requireContext());
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        profileViewModel.getUser().observe(getViewLifecycleOwner(), user -> {
            if (user != null) {
                binding.textUserName.setText(user.name);
                String email = (user.email == null || user.email.trim().isEmpty())
                        ? getString(com.example.ldul.R.string.profile_email_placeholder)
                        : user.email;
                binding.textUserEmail.setText(email);
                binding.textStreakCount.setText(String.valueOf(user.streak));
                binding.textMaxStreak.setText(String.valueOf(user.maxStreak));
                renderAchievements(user.streak, user.maxStreak, completedLevels);
            } else {
                String name = authManager.getSavedName();
                if (name == null || name.trim().isEmpty()) {
                    name = "Python Learner";
                }
                profileViewModel.upsertUserFromAuth(name, authManager.getSavedEmail(), authManager.getSavedUserId());
            }
        });

        binding.buttonSignOut.setOnClickListener(v -> {
            new Thread(() -> {
                authManager.signOut();
                profileViewModel.clearUser();
                requireActivity().runOnUiThread(() -> {
                    Intent intent = new Intent(requireContext(), AuthActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    requireActivity().finish();
                });
            }).start();
        });

        profileViewModel.getLevels().observe(getViewLifecycleOwner(), levels -> {
            completedLevels = countCompleted(levels);
            binding.textCompletedLevels.setText(String.valueOf(completedLevels));
            if (binding.textStreakCount.getText() != null && binding.textMaxStreak.getText() != null) {
                int streak = parseSafe(binding.textStreakCount.getText().toString());
                int maxStreak = parseSafe(binding.textMaxStreak.getText().toString());
                renderAchievements(streak, maxStreak, completedLevels);
            }
        });
    }

    private int parseSafe(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private int countCompleted(List<Level> levels) {
        if (levels == null || levels.isEmpty()) return 0;
        int unlocked = 0;
        for (Level level : levels) {
            if (level.unlocked) unlocked++;
        }
        return Math.max(0, unlocked - 1);
    }

    private void renderAchievements(int streak, int maxStreak, int completed) {
        binding.layoutAchievements.removeAllViews();

        List<Achievement> achievements = new ArrayList<>();
        achievements.add(new Achievement("First Step", "Complete your first level", completed >= 1));
        achievements.add(new Achievement("Pathfinder", "Complete 5 levels", completed >= 5));
        achievements.add(new Achievement("LDUL Legend", "Complete all 10 levels", completed >= 10));
        achievements.add(new Achievement("Consistency Champ", "Maintain 3-day streak", streak >= 3));
        achievements.add(new Achievement("Streak Master", "Reach 7 max streak", maxStreak >= 7));

        for (Achievement item : achievements) {
            binding.layoutAchievements.addView(createAchievementCard(item));
        }
    }

    private View createAchievementCard(Achievement achievement) {
        LinearLayout root = new LinearLayout(requireContext());
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24, 20, 24, 20);

        TextView title = new TextView(requireContext());
        title.setText(achievement.title + (achievement.earned ? "  ✅" : "  🔒"));
        title.setTextSize(16);
        title.setTypeface(title.getTypeface(), android.graphics.Typeface.BOLD);

        TextView subtitle = new TextView(requireContext());
        subtitle.setText(achievement.description);
        subtitle.setAlpha(0.8f);

        root.addView(title);
        root.addView(subtitle);

        MaterialCardView card = new MaterialCardView(requireContext());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = 16;
        card.setLayoutParams(params);
        card.setRadius(20f);
        card.setCardElevation(2f);
        card.setCardBackgroundColor(achievement.earned ? 0xFFEFFDE5 : 0xFFF4F4F4);
        card.addView(root);

        return card;
    }

    private static class Achievement {
        final String title;
        final String description;
        final boolean earned;

        Achievement(String title, String description, boolean earned) {
            this.title = title;
            this.description = description;
            this.earned = earned;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}