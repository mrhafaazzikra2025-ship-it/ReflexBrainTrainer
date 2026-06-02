package com.example.reflexbraintrainer;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class ScoreAdapter extends RecyclerView.Adapter<ScoreAdapter.ScoreViewHolder> {

    private final List<Score> originalList;
    private final List<Score> displayList;
    private final OnDeleteClickListener deleteClickListener;

    public interface OnDeleteClickListener {
        void onDeleteClick(int scoreId, int position);
    }

    public ScoreAdapter(
            List<Score> scoreList,
            OnDeleteClickListener deleteClickListener) {

        this.originalList = scoreList;
        this.displayList = new ArrayList<>(scoreList);
        this.deleteClickListener = deleteClickListener;
    }

    /**
     * Refresh adapter dataset dynamically.
     */
    public void updateData(List<Score> newList) {

        originalList.clear();
        originalList.addAll(newList);

        displayList.clear();
        displayList.addAll(newList);

        notifyDataSetChanged();
    }

    /**
     * Search filter functionality.
     */
    public void filter(String queryText) {

        displayList.clear();

        if (queryText == null || queryText.trim().isEmpty()) {

            displayList.addAll(originalList);

        } else {

            String query =
                    queryText.toLowerCase().trim();

            for (Score score : originalList) {

                if (String.valueOf(
                                score.getReactionTime())
                        .contains(query)) {

                    displayList.add(score);
                }
            }
        }

        notifyDataSetChanged();
    }

    /**
     * Remove deleted item from both lists.
     */
    public void removeItemFromDisplayList(int position) {

        if (position >= 0 &&
                position < displayList.size()) {

            Score targetScore =
                    displayList.get(position);

            displayList.remove(position);
            originalList.remove(targetScore);

            notifyItemRemoved(position);
        }
    }

    /**
     * Empty-state helper.
     */
    public boolean isDisplayListEmpty() {
        return displayList.isEmpty();
    }

    @NonNull
    @Override
    public ScoreViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        View view =
                LayoutInflater.from(
                                parent.getContext())
                        .inflate(
                                R.layout.item_score,
                                parent,
                                false
                        );

        return new ScoreViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull ScoreViewHolder holder,
            int position) {

        Score currentScore =
                displayList.get(position);

        // Reflex Mode
        if (currentScore.getGameMode() == 0) {

            holder.tvScoreValue.setText(
                    currentScore.getReactionTime()
                            + " ms"
            );

        }
        // Streak Mode
        else if (currentScore.getGameMode() == 1) {

            holder.tvScoreValue.setText(
                    currentScore.getReactionTime()
                            + " Waves Survived 🔥"
            );

        }
        // Fallback
        else {

            holder.tvScoreValue.setText(
                    String.valueOf(
                            currentScore.getReactionTime()
                    )
            );
        }

        holder.tvScoreDate.setText(
                currentScore.getCreatedAt()
        );

        holder.btnDeleteScore.setOnClickListener(v -> {

            int adapterPosition =
                    holder.getBindingAdapterPosition();

            if (adapterPosition ==
                    RecyclerView.NO_POSITION) {
                return;
            }

            if (deleteClickListener != null) {

                Score score =
                        displayList.get(
                                adapterPosition
                        );

                deleteClickListener.onDeleteClick(
                        score.getId(),
                        adapterPosition
                );
            }
        });
    }

    @Override
    public int getItemCount() {
        return displayList == null
                ? 0
                : displayList.size();
    }

    /**
     * ViewHolder
     */
    static class ScoreViewHolder
            extends RecyclerView.ViewHolder {

        TextView tvScoreValue;
        TextView tvScoreDate;
        ImageButton btnDeleteScore;

        public ScoreViewHolder(
                @NonNull View itemView) {

            super(itemView);

            tvScoreValue =
                    itemView.findViewById(
                            R.id.tvScoreValue
                    );

            tvScoreDate =
                    itemView.findViewById(
                            R.id.tvScoreDate
                    );

            btnDeleteScore =
                    itemView.findViewById(
                            R.id.btnDeleteScore
                    );
        }
    }
}