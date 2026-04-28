package com.example.urbanfix;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.search.SearchBar;
import com.google.android.material.search.SearchView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class HomeActivity extends AppCompatActivity {

    private RecyclerView mainRecyclerView, searchRecyclerView;
    private ComplaintAdapter mainAdapter, searchAdapter;
    private List<Complaint> allComplaints = new ArrayList<>();
    private List<Complaint> filteredList = new ArrayList<>();
    private TextView tvCommunityImpactCount;
    private View layoutDashboardEmpty;
    private SearchBar searchBar;
    private SearchView searchView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        searchBar = findViewById(R.id.search_bar);
        searchView = findViewById(R.id.search_view);
        tvCommunityImpactCount = findViewById(R.id.tvCommunityImpactCount);
        layoutDashboardEmpty = findViewById(R.id.layoutDashboardEmpty);
        
        mainRecyclerView = findViewById(R.id.recyclerView);
        mainRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        mainAdapter = new ComplaintAdapter(this, allComplaints);
        mainRecyclerView.setAdapter(mainAdapter);

        searchRecyclerView = findViewById(R.id.search_results_recycler);
        searchRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        searchAdapter = new ComplaintAdapter(this, filteredList);
        searchRecyclerView.setAdapter(searchAdapter);

        loadResolvedComplaints();
        updateImpactCount();
        setupSearchLogic();
        setupNavigation();

        ExtendedFloatingActionButton fab = findViewById(R.id.fabReportIssue);
        if (fab != null) fab.setOnClickListener(v -> startActivity(new Intent(this, ReportIssueActivity.class)));
    }

    private void setupSearchLogic() {
        if (searchView != null) {
            searchView.getEditText().setTextColor(Color.BLACK);
            searchView.getEditText().setHintTextColor(Color.GRAY);
            searchView.getEditText().addTextChangedListener(new android.text.TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    performFilter(s.toString());
                }
                @Override public void afterTextChanged(android.text.Editable s) {}
            });
        }
    }

    private void loadResolvedComplaints() {
        long oneWeekAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000L);

        FirebaseFirestore.getInstance().collection("complaints")
            .whereEqualTo("status", "Resolved")
            .whereGreaterThanOrEqualTo("timestamp", oneWeekAgo)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener((value, error) -> {
                if (error != null) return;
                allComplaints.clear();
                if (value != null) {
                    for (QueryDocumentSnapshot doc : value) {
                        Complaint c = doc.toObject(Complaint.class);
                        allComplaints.add(c);
                    }
                }
                
                // Toggle Empty State Visibility
                if (allComplaints.isEmpty()) {
                    mainRecyclerView.setVisibility(View.GONE);
                    layoutDashboardEmpty.setVisibility(View.VISIBLE);
                } else {
                    mainRecyclerView.setVisibility(View.VISIBLE);
                    layoutDashboardEmpty.setVisibility(View.GONE);
                }
                
                mainAdapter.notifyDataSetChanged();
            });
    }

    private void performFilter(String text) {
        filteredList.clear();
        String query = text.toLowerCase().trim();
        for (Complaint item : allComplaints) {
            if (item.getTitle().toLowerCase().contains(query) || 
                item.getCategory().toLowerCase().contains(query)) {
                filteredList.add(item);
            }
        }
        searchAdapter.notifyDataSetChanged();
    }

    private void updateImpactCount() {
        FirebaseFirestore.getInstance().collection("complaints")
            .addSnapshotListener((v, e) -> {
                if (e == null && v != null && tvCommunityImpactCount != null) {
                    tvCommunityImpactCount.setText(String.valueOf(v.size()));
                }
            });
    }

    private void setupNavigation() {
        View bottomNav = findViewById(R.id.bottom_navigation);
        findViewById(R.id.navHome).setOnClickListener(v -> 
            SnackbarHelper.showSnackbarAboveBottomNav(findViewById(android.R.id.content), "Already on Home", bottomNav, true)
        );

        findViewById(R.id.navReports).setOnClickListener(v -> {
            Intent intent = new Intent(this, MyReportsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            startActivity(intent);
            overridePendingTransition(0, 0);
        });

        findViewById(R.id.navProfile).setOnClickListener(v -> {
            Intent intent = new Intent(this, ProfileActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            startActivity(intent);
            overridePendingTransition(0, 0);
        });
    }
}
