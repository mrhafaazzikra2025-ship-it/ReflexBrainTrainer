package com.example.reflexbraintrainer;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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

    private Button btnBackToGame;
    private EditText etSearchScores;
    private TabLayout tabLayoutMode;
    private RecyclerView rvScoreHistory;

    private ScoreAdapter scoreAdapter;
    private List<Score> fullDatabaseList = new ArrayList<>();

    // 0 = Reflex Mode (default)
    private int selectedGameMode = 0;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {

        View view = inflater.inflate(
                R.layout.fragment_history,
                container,
                false
        );

        btnBackToGame = view.findViewById(R.id.btnBackToGame);
        etSearchScores = view.findViewById(R.id.etSearchScores);
        tabLayoutMode = view.findViewById(R.id.tabLayoutMode);
        rvScoreHistory = view.findViewById(R.id.rvScoreHistory);

        setupRecyclerView();
        setupBackButtonListener();
        setupTabLayoutListener();
        setupSearchFilterBar();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadScoresFromBackendServer();
    }

    private void setupBackButtonListener() {

        if (btnBackToGame == null) return;

        btnBackToGame.setOnClickListener(v -> {

            if (getActivity() == null || getView() == null) {
                return;
            }

            View parent = (View) getView().getParent();

            if (parent instanceof ViewGroup) {

                int containerId = parent.getId();

                if (containerId != View.NO_ID) {

                    getParentFragmentManager()
                            .beginTransaction()
                            .replace(containerId, new GameFragment())
                            .commit();
                }
            }
        });
    }

    private void setupRecyclerView() {

        if (getContext() == null) return;

        rvScoreHistory.setLayoutManager(
                new LinearLayoutManager(getContext())
        );

        scoreAdapter = new ScoreAdapter(
                new ArrayList<>(),
                (scoreId, position) ->
                        deleteScoreRecord(scoreId, position)
        );

        rvScoreHistory.setAdapter(scoreAdapter);
    }

    private void setupTabLayoutListener() {

        if (tabLayoutMode == null) return;

        tabLayoutMode.addOnTabSelectedListener(
                new TabLayout.OnTabSelectedListener() {

                    @Override
                    public void onTabSelected(TabLayout.Tab tab) {

                        selectedGameMode = tab.getPosition();

                        if (etSearchScores != null) {
                            etSearchScores.setText("");
                        }

                        loadScoresFromBackendServer();
                    }

                    @Override
                    public void onTabUnselected(TabLayout.Tab tab) {
                    }

                    @Override
                    public void onTabReselected(TabLayout.Tab tab) {
                    }
                });
    }

    private void setupSearchFilterBar() {

        if (etSearchScores == null) return;

        etSearchScores.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after
                    ) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count
                    ) {

                        filterScoreList(
                                s.toString().trim()
                        );
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s
                    ) {
                    }
                });
    }

    private void loadScoresFromBackendServer() {

        if (getContext() == null) return;

        int currentUserId =
                SharedPrefManager
                        .getInstance(getContext())
                        .getUserId();

        if (currentUserId == -1) {
            return;
        }

        RetrofitClient.getInstance()
                .getAPI()
                .getUserScores(
                        currentUserId,
                        selectedGameMode
                )
                .enqueue(new Callback<ApiResponse>() {

                    @Override
                    public void onResponse(
                            Call<ApiResponse> call,
                            Response<ApiResponse> response
                    ) {

                        if (!isAdded()) return;

                        if (response.isSuccessful()
                                && response.body() != null
                                && !response.body().isError()) {

                            List<Score> scores =
                                    response.body().getScores();

                            if (scores == null) {
                                scores = new ArrayList<>();
                            }

                            fullDatabaseList = scores;

                            scoreAdapter.updateData(
                                    fullDatabaseList
                            );

                        } else {

                            fullDatabaseList.clear();

                            scoreAdapter.updateData(
                                    new ArrayList<>()
                            );
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ApiResponse> call,
                            Throwable t
                    ) {

                        if (!isAdded()) return;

                        fullDatabaseList.clear();

                        scoreAdapter.updateData(
                                new ArrayList<>()
                        );

                        Toast.makeText(
                                getContext(),
                                "Unable to load score history.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private void filterScoreList(
            String searchInputText
    ) {

        if (scoreAdapter == null) return;

        if (searchInputText.isEmpty()) {

            scoreAdapter.updateData(
                    fullDatabaseList
            );

            return;
        }

        List<Score> filteredResults =
                new ArrayList<>();

        for (Score item : fullDatabaseList) {

            String reactionTime =
                    String.valueOf(
                            item.getReactionTime()
                    );

            if (reactionTime.contains(
                    searchInputText
            )) {
                filteredResults.add(item);
            }
        }

        scoreAdapter.updateData(
                filteredResults
        );
    }

    private void deleteScoreRecord(
            int databaseRecordId,
            int internalListPosition
    ) {

        if (getContext() == null) return;

        int currentUserId =
                SharedPrefManager
                        .getInstance(getContext())
                        .getUserId();

        if (currentUserId == -1) {
            return;
        }

        RetrofitClient.getInstance()
                .getAPI()
                .deleteScore(
                        databaseRecordId,
                        currentUserId
                )
                .enqueue(new Callback<ApiResponse>() {

                    @Override
                    public void onResponse(
                            Call<ApiResponse> call,
                            Response<ApiResponse> response
                    ) {

                        if (!isAdded()) return;

                        if (response.isSuccessful()
                                && response.body() != null
                                && !response.body().isError()) {

                            Toast.makeText(
                                    getContext(),
                                    "Record deleted.",
                                    Toast.LENGTH_SHORT
                            ).show();

                            // Refresh from server
                            loadScoresFromBackendServer();
                        }
                    }

                    @Override
                    public void onFailure(
                            Call<ApiResponse> call,
                            Throwable t
                    ) {

                        if (!isAdded()) return;

                        Toast.makeText(
                                getContext(),
                                "Delete failed.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }
}