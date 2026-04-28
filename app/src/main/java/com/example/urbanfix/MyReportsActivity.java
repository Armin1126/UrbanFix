package com.example.urbanfix;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class MyReportsActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ComplaintAdapter adapter;
    private List<Complaint> complaintList;
    private View layoutEmptyState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_my_reports);

        // 1. Functional Back Button
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        recyclerView = findViewById(R.id.recyclerViewMyReports);
        layoutEmptyState = findViewById(R.id.layoutEmptyState);
        
        if (recyclerView != null) {
            recyclerView.setLayoutManager(new LinearLayoutManager(this));

            complaintList = new ArrayList<>();
            adapter = new ComplaintAdapter(this, complaintList);
            recyclerView.setAdapter(adapter);

            String currentUserId = FirebaseAuth.getInstance().getCurrentUser() != null ? FirebaseAuth.getInstance().getCurrentUser().getUid() : "";

            FirebaseFirestore.getInstance().collection("complaints")
                .whereEqualTo("userId", currentUserId) 
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null) {
                        SnackbarHelper.showErrorSnackbar(findViewById(android.R.id.content), "Error: " + error.getMessage());
                        return;
                    }

                    complaintList.clear();
                    if (value != null) {
                        for (QueryDocumentSnapshot doc : value) {
                            Complaint c = doc.toObject(Complaint.class);
                            complaintList.add(c);
                        }
                    }
                    adapter.notifyDataSetChanged();
                    
                    if (layoutEmptyState != null) {
                        if (complaintList.isEmpty()) {
                            recyclerView.setVisibility(View.GONE);
                            layoutEmptyState.setVisibility(View.VISIBLE);
                        } else {
                            recyclerView.setVisibility(View.VISIBLE);
                            layoutEmptyState.setVisibility(View.GONE);
                        }
                    }
                });
        }

        // 2. Wired FAB for My Reports
        ExtendedFloatingActionButton fabReportIssue = findViewById(R.id.fabReportIssue);
        if (fabReportIssue != null) {
            fabReportIssue.setOnClickListener(v -> {
                startActivity(new Intent(MyReportsActivity.this, ReportIssueActivity.class));
            });
        }

        setupBottomNavigation();
    }

    private void setupBottomNavigation() {
        View navHome = findViewById(R.id.navHome);
        View navReports = findViewById(R.id.navReports);
        View navProfile = findViewById(R.id.navProfile);

        if (navHome != null) {
            navHome.setOnClickListener(v -> {
                startActivity(new Intent(this, HomeActivity.class));
                overridePendingTransition(0, 0);
                finish();
            });
        }
        
        if (navReports != null) {
            navReports.setOnClickListener(v -> 
                SnackbarHelper.showSnackbarAboveBottomNav(findViewById(android.R.id.content), "Already on My Reports", findViewById(R.id.bottom_navigation), true)
            );
        }
        
        if (navProfile != null) {
            navProfile.setOnClickListener(v -> {
                startActivity(new Intent(this, ProfileActivity.class));
                overridePendingTransition(0, 0);
                finish();
            });
        }
    }
}
