package com.example.urbanfix;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import com.google.android.gms.location.CurrentLocationRequest;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.json.JSONObject;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class ReportIssueActivity extends AppCompatActivity {

    private static final String IMGBB_API_KEY = "0ad6180b5952df1e2ad7e5741acf9053"; 
    
    private Uri photoUri;
    private boolean isPhotoTaken = false;
    private ImageView ivPhotoPreview;
    private View layoutCapturePlaceholder;
    private AutoCompleteTextView autoCompleteCategory;
    private TextInputEditText etDescription;
    private MaterialButton btnSubmit;
    
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<String> requestPermissionLauncher;
    private final OkHttpClient client = new OkHttpClient();

    private FusedLocationProviderClient fusedLocationClient;
    private String currentLocationAddress = "";
    private TextView tvCurrentLocation;
    private ActivityResultLauncher<String[]> requestLocationPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_issue);

        currentLocationAddress = getString(R.string.gps_detecting);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        autoCompleteCategory = findViewById(R.id.autoCompleteCategory);
        etDescription = findViewById(R.id.etDescription);
        btnSubmit = findViewById(R.id.btnSubmit);
        View layoutCapture = findViewById(R.id.layoutCapture);
        ivPhotoPreview = findViewById(R.id.ivPhotoPreview);
        layoutCapturePlaceholder = findViewById(R.id.layoutCapturePlaceholder);
        tvCurrentLocation = findViewById(R.id.tvCurrentLocation);
        
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        String[] categories = getResources().getStringArray(R.array.complaint_categories);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, categories);
        autoCompleteCategory.setAdapter(adapter);

        requestPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
            if (isGranted) capturePhoto();
            else SnackbarHelper.showErrorSnackbar(findViewById(android.R.id.content), getString(R.string.camera_denied));
        });

        takePictureLauncher = registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
            if (success) {
                isPhotoTaken = true;
                ivPhotoPreview.setImageURI(photoUri);
                ivPhotoPreview.setVisibility(View.VISIBLE);
                layoutCapturePlaceholder.setVisibility(View.GONE);
            }
        });

        requestLocationPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fine = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                if (fine != null && fine) fetchLocation();
            }
        );

        findViewById(R.id.btnChangeLocation).setOnClickListener(v -> checkLocationPermission());
        checkLocationPermission(); 

        if (layoutCapture != null) {
            layoutCapture.setOnClickListener(v -> {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) capturePhoto();
                else requestPermissionLauncher.launch(Manifest.permission.CAMERA);
            });
        }

        btnSubmit.setOnClickListener(v -> handleSubmit());
    }

    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fetchLocation();
        } else {
            requestLocationPermissionLauncher.launch(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void fetchLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return;

        tvCurrentLocation.setText(R.string.fetching_location);
        
        CurrentLocationRequest locationRequest = new CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .build();

        fusedLocationClient.getCurrentLocation(locationRequest, null)
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        getAddressFromLocation(location.getLatitude(), location.getLongitude());
                    } else {
                        tvCurrentLocation.setText(R.string.location_not_found);
                    }
                });
    }

    private void getAddressFromLocation(double lat, double lon) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(lat, lon, 1);
            if (addresses != null && !addresses.isEmpty()) {
                currentLocationAddress = addresses.get(0).getAddressLine(0);
                tvCurrentLocation.setText(currentLocationAddress);
            }
        } catch (IOException e) {
            currentLocationAddress = lat + ", " + lon;
            tvCurrentLocation.setText(currentLocationAddress);
        }
    }

    private void handleSubmit() {
        // Validation: Block submission if GPS is still detecting to ensure exact location is saved
        if (currentLocationAddress.equals(getString(R.string.gps_detecting)) || 
            currentLocationAddress.equals(getString(R.string.fetching_location))) {
            SnackbarHelper.showErrorSnackbar(findViewById(android.R.id.content), "Waiting for GPS fix...");
            fetchLocation(); // Retry fetch
            return;
        }

        String category = autoCompleteCategory.getText().toString();
        String description = Objects.requireNonNull(etDescription.getText()).toString().trim();
        
        if (category.isEmpty()) {
            SnackbarHelper.showErrorSnackbar(findViewById(android.R.id.content), getString(R.string.select_category));
            return;
        }
        if (description.isEmpty()) {
            etDescription.setError(getString(R.string.description_required));
            return;
        }

        btnSubmit.setEnabled(false);
        btnSubmit.setText(R.string.processing);

        if (isPhotoTaken && photoUri != null) {
            uploadImageToImgBB(category, description);
        } else {
            saveReportToFirestore(category, description, null);
        }
    }

    private void capturePhoto() {
        try {
            File photoFile = createImageFile();
            photoUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photoFile);
            takePictureLauncher.launch(photoUri);
        } catch (IOException ex) {
            SnackbarHelper.showErrorSnackbar(findViewById(android.R.id.content), "Error creating photo file");
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        return File.createTempFile("JPEG_" + timeStamp + "_", ".jpg", storageDir);
    }

    private void uploadImageToImgBB(String cat, String desc) {
        if (photoUri.getLastPathSegment() == null) return;
        
        File photoFile = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), photoUri.getLastPathSegment());
        if (!photoFile.exists()) {
            File[] files = getExternalFilesDir(Environment.DIRECTORY_PICTURES).listFiles();
            if (files != null) {
                for (File f : files) { if (photoUri.toString().contains(f.getName())) { photoFile = f; break; } }
            }
        }

        RequestBody requestBody = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("key", IMGBB_API_KEY)
                .addFormDataPart("image", photoFile.getName(), RequestBody.create(photoFile, MediaType.parse("image/jpeg")))
                .build();

        Request request = new Request.Builder().url("https://api.imgbb.com/1/upload").post(requestBody).build();
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() -> { 
                    btnSubmit.setEnabled(true); 
                    btnSubmit.setText(R.string.report_issue);
                    SnackbarHelper.showErrorSnackbar(findViewById(android.R.id.content), getString(R.string.upload_failed));
                });
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                try (ResponseBody responseBody = response.body()) {
                    if (response.isSuccessful() && responseBody != null) {
                        String imageUrl = new JSONObject(responseBody.string()).getJSONObject("data").getString("display_url");
                        runOnUiThread(() -> saveReportToFirestore(cat, desc, imageUrl));
                    }
                } catch (Exception e) {
                    runOnUiThread(() -> btnSubmit.setEnabled(true));
                }
            }
        });
    }

    private void saveReportToFirestore(String category, String description, @Nullable String imageUrl) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        
        String userId = user.getUid();
        Complaint newComplaint = new Complaint(category + " Issue", category, description, "Reported", userId, imageUrl, currentLocationAddress);
        
        FirebaseFirestore.getInstance().collection("complaints").add(newComplaint)
            .addOnSuccessListener(ref -> { 
                SnackbarHelper.showSuccessSnackbar(findViewById(android.R.id.content), getString(R.string.issue_reported));
                finish(); 
            })
            .addOnFailureListener(e -> { 
                btnSubmit.setEnabled(true); 
                btnSubmit.setText(R.string.report_issue);
                SnackbarHelper.showErrorSnackbar(findViewById(android.R.id.content), getString(R.string.failed_save_report));
            });
    }
}
