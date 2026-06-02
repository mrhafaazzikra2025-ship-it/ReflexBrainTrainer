package com.example.reflexbraintrainer;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.tabs.TabLayout;
import java.util.ArrayList;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HistoryFragment extends Fragment {

    private EditText etSearchScores;
    private TabLayout tabLayoutMode;
    private RecyclerView rvScoreHistory;

    private ScoreAdapter scoreAdapter;
    private List<Score> fullDatabaseList = new ArrayList<>();

    // Default current selection track status pointer: 0 (Normal Mode)
    private int selectedGameMode = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_history, container, false);

        etSearchScores = view.findViewById(R.id.etSearchScores);
        tabLayoutMode = view.findViewById(R.id.tabLayoutMode);
        rvScoreHistory = view.findViewById(R.id.rvScoreHistory);

        setupRecyclerView();
        setupTabLayoutListener();
        setupSearchFilterBar();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadScoresFromBackendServer(); // Fetch records whenever screen takes focus
    }

    private void setupRecyclerView() {
        rvScoreHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        scoreAdapter = new ScoreAdapter(new ArrayList<>(), (scoreId, position) -> deleteScoreRecord(scoreId, position));
        rvScoreHistory.setAdapter(scoreAdapter);
    }

    private void setupTabLayoutListener() {
        tabLayoutMode.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                // Change current view state based on tab tracking position
                selectedGameMode = tab.getPosition();
                etSearchScores.setText(""); // Wipe text entry filter arrays on switch
                loadScoresFromBackendServer();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void loadScoresFromBackendServer() {
        int currentUserId = SharedPrefManager.getInstance(getContext()).getUserId();
        if (currentUserId == -1) return;

        // Execute remote data retrieval, passing the active state selection parameter filter
        RetrofitClient.getInstance().getAPI().getUserScores(currentUserId, selectedGameMode)
                .enqueue(new Callback<ApiResponse>() {
                    @Override
                    public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                        if (response.isSuccessful() && response.body() != null && !response.body().isError()) {
                            fullDatabaseList = response.body().getScores();
                            scoreAdapter.updateData(fullDatabaseList);
                        } else {
                            fullDatabaseList.clear();
                            scoreAdapter.updateData(new ArrayList<>());
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse> call, Throwable t) {
                        Toast.makeText(getContext(), "Server offline. Displaying empty.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setupSearchFilterBar() {
        etSearchScores.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterScoreList(s.toString().trim());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void filterScoreList(String searchInputText) {
        if (searchInputText.isEmpty()) {
            scoreAdapter.updateData(fullDatabaseList);
            return;
        }

        List<Score> filteredResults = new ArrayList<>();
        for (Score item : fullDatabaseList) {
            String valString = String.valueOf(item.getReactionTime());
            if (valString.contains(searchInputText)) {
                filteredResults.add(item);
            }
        }
        scoreAdapter.updateData(filteredResults);
    }

    private void deleteScoreRecord(int databaseRecordId, int internalListPosition) {
        int currentUserId = SharedPrefManager.getInstance(getContext()).getUserId();

        RetrofitClient.getInstance().getAPI().deleteScore(databaseRecordId, currentUserId)
                .enqueue(new Callback<ApiResponse>() {
                    @Override
                    public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                        if (response.isSuccessful() && response.body() != null && !response.body().isError()) {
                            Toast.makeText(getContext(), "Record removed permanently.", Toast.LENGTH_SHORT).show();
                            loadScoresFromBackendServer(); // Perform full reload sync refresh
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse> call, Throwable t) {
                        Toast.makeText(getContext(), "Failed to execute delete transaction.", Toast.LENGTH_SHORT).show();
                    }
                });
    }
}