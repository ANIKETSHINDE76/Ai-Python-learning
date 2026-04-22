package com.example.ldul.ui.home;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.ldul.data.entity.Level;
import com.example.ldul.databinding.ItemLevelBinding;
import java.util.ArrayList;
import java.util.List;

public class LevelAdapter extends RecyclerView.Adapter<LevelAdapter.LevelViewHolder> {

    private List<Level> levels = new ArrayList<>();
    private final OnLevelClickListener listener;

    public interface OnLevelClickListener {
        void onLevelClick(Level level);
    }

    public LevelAdapter(OnLevelClickListener listener) {
        this.listener = listener;
    }

    public void setLevels(List<Level> levels) {
        this.levels = levels;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LevelViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemLevelBinding binding = ItemLevelBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new LevelViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull LevelViewHolder holder, int position) {
        Level level = levels.get(position);
        holder.bind(level, listener);
    }

    @Override
    public int getItemCount() {
        return levels.size();
    }

    static class LevelViewHolder extends RecyclerView.ViewHolder {
        private final ItemLevelBinding binding;

        public LevelViewHolder(ItemLevelBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        public void bind(Level level, OnLevelClickListener listener) {
            binding.textLevelTitle.setText("Level " + level.id + ": " + level.title);
            binding.textDifficulty.setText(level.difficulty);
            binding.imageLock.setVisibility(level.unlocked ? View.GONE : View.VISIBLE);
            binding.getRoot().setEnabled(level.unlocked);
            binding.getRoot().setAlpha(level.unlocked ? 1.0f : 0.5f);

            binding.getRoot().setOnClickListener(v -> {
                if (level.unlocked) {
                    listener.onLevelClick(level);
                }
            });
        }
    }
}