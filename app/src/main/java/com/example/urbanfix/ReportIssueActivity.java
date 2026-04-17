package com.example.urbanfix;

import android.Manifest;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONObject;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ReportIssueActivity extends AppCompatActivity {

    private static final String TAG = "ReportIssueActivity";
    private static final String IMGBB_API_KEY = "0ad6180b5952df1e2ad7e5741acf9053"; 
    
    private Uri photoUri;
    private boolean isPhotoTaken = false;
    private ImageView ivPhotoPreview;
    private View layoutCapturePlaceholder;
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<String> requestPermissionLauncher;
    private OkHttpClient client = new OkHttpClient();

    private FusedLocationProviderClient fusedLocationClient;
    private String currentLocationAddress = "Fetching location...";
    private TextView tvCurrentLocation;
    private ActivityResultLauncher<String[]> requestLocationPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_issue);

        Spinner spinnerCategory = findViewById(R.id.spinnerCategory);
        TextInputEditText etDescription = findViewById(R.id.etDescription);
        MaterialButton btnSubmit = findViewById(R.id.btnSubmit);
        View layoutCapture = findViewById(R.id.layoutCapture);
        ivPhotoPreview = findViewById(R.id.ivPhotoPreview);
        layoutCapturePlaceholder = findViewById(R.id.layoutCapturePlaceholder);

        tvCurrentLocation = findViewById(R.id.tvCurrentLocation);
        TextView btnChangeLocation = findViewById(R.id.btnChangeLocation);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        requestPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
            if (isGranted) {
                capturePhoto();
            } else {
                Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
            }
        });

        takePictureLauncher = registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
            if (success) {
                isPhotoTaken = true;
                ivPhotoPreview.setImageURI(photoUri);
                ivPhotoPreview.setVisibility(View.VISIBLE);
                layoutCapturePlaceholder.setVisibility(View.GONE);
            } else {
                isPhotoTaken = false;
                Log.d(TAG, "Photo capture cancelled or failed");
            }
        });

        requestLocationPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                Boolean fineLocationGranted = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                Boolean coarseLocationGranted = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);

                if ((fineLocationGranted != null && fineLocationGranted) || (coarseLocationGranted != null && coarseLocationGranted)) {
                    fetchLocation();
                } else {
                    Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show();
                    tvCurrentLocation.setText("Location Access Denied");
                    currentLocationAddress = "Location Access Denied";
                }
            }
        );

        if (btnChangeLocation != null) {
            btnChangeLocation.setOnClickListener(v -> checkLocationPermission());
        }

        checkLocationPermission(); // Automatically fetch on load

        if (layoutCapture != null) {
            layoutCapture.setOnClickListener(v -> {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    capturePhoto();
                } else {
                    requestPermissionLauncher.launch(Manifest.permission.CAMERA);
                }
            });
        }

        btnSubmit.setOnClickListener(v -> {
            String category = spinnerCategory != null && spinnerCategory.getSelectedItem() != null ? spinnerCategory.getSelectedItem().toString() : "Other";
            String description = etDescription != null && etDescription.getText() != null ? etDescription.getText().toString().trim() : "";
            
            if (description.isEmpty()) {
                Toast.makeText(this, "Please provide a description", Toast.LENGTH_SHORT).show();
                return;
            }

            if (FirebaseAuth.getInstance().getCurrentUser() == null) {
                Toast.makeText(this, "You must be logged in to report an issue.", Toast.LENGTH_SHORT).show();
                return;
            }

            btnSubmit.setEnabled(false);
            btnSubmit.setText("Processing...");

            if (isPhotoTaken && photoUri != null) {
                if (IMGBB_API_KEY.equals("YOUR_IMGBB_API_KEY_HERE")) {
                    Toast.makeText(this, "Error: ImgBB API Key missing! Please add it in ReportIssueActivity.java", Toast.LENGTH_LONG).show();
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("Submit Report");
                    return;
                }
                btnSubmit.setText("Uploading Image...");
                uploadImageToImgBB(category, description, btnSubmit);
            } else {
                saveReportToFirestore(category, description, null, btnSubmit);
            }
        });

        ImageView btnBack = findViewById(R.id.btnBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }
    }

    private void checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fetchLocation();
        } else {
            requestLocationPermissionLauncher.launch(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    private void fetchLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        tvCurrentLocation.setText("Fetching location...");
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                getAddressFromLocation(location.getLatitude(), location.getLongitude());
            } else {
                tvCurrentLocation.setText("Location not found (Turn on GPS)");
                currentLocationAddress = "Location not found";
            }
        }).addOnFailureListener(e -> {
            tvCurrentLocation.setText("Failed to get location");
            currentLocationAddress = "Unknown";
        });
    }

    private void getAddressFromLocation(double latitude, double longitude) {
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        try {
            List<Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address obj = addresses.get(0);
                String add = obj.getAddressLine(0);
                currentLocationAddress = add;
                tvCurrentLocation.setText(add);
            } else {
                String fallback = latitude + ", " + longitude;
                tvCurrentLocation.setText(fallback);
                currentLocationAddress = fallback;
            }
        } catch (IOException e) {
            e.printStackTrace();
            String fallback = latitude + ", " + longitude;
            tvCurrentLocation.setText(fallback);
            currentLocationAddress = fallback;
        }
    }

    private void capturePhoto() {
        try {
            File photoFile = createImageFile();
            photoUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photoFile);
            takePictureLauncher.launch(photoUri);
        } catch (IOException ex) {
            Log.e(TAG, "Error creating photo file", ex);
            Toast.makeText(this, "Error creating photo file", Toast.LENGTH_SHORT).show();
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }

    private void uploadImageToImgBB(String category, String description, MaterialButton btnSubmit) {
        File imageFile = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), photoUri.getLastPathSegment());
        
        File photoFile = null;
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (storageDir != null) {
            File[] files = storageDir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (photoUri.toString().contains(f.getName())) {
                        photoFile = f;
                        break;
                    }
                }
            }
        }

        if (photoFile == null || !photoFile.exists()) {
             runOnUiThread(() -> {
                Toast.makeText(this, "Error: Photo file not found", Toast.LENGTH_SHORT).show();
                btnSubmit.setEnabled(true);
                btnSubmit.setText("Submit Report");
            });
            return;
        }

        RequestBody requestBody = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("key", IMGBB_API_KEY)
                .addFormDataPart("image", photoFile.getName(),
                        RequestBody.create(photoFile, MediaType.parse("image/jpeg")))
                .build();

        Request request = new Request.Builder()
                .url("https://api.imgbb.com/1/upload")
                .post(requestBody)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    Toast.makeText(ReportIssueActivity.this, "Upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    btnSubmit.setEnabled(true);
                    btnSubmit.setText("Submit Report");
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful()) {
                    try {
                        String responseData = response.body().string();
                        JSONObject json = new JSONObject(responseData);
                        String imageUrl = json.getJSONObject("data").getString("display_url");
                        
                        runOnUiThread(() -> saveReportToFirestore(category, description, imageUrl, btnSubmit));
                    } catch (Exception e) {
                        runOnUiThread(() -> {
                            Toast.makeText(ReportIssueActivity.this, "Error parsing response", Toast.LENGTH_SHORT).show();
                            btnSubmit.setEnabled(true);
                            btnSubmit.setText("Submit Report");
                        });
                    }
                } else {
                    runOnUiThread(() -> {
                        Toast.makeText(ReportIssueActivity.this, "ImgBB Server Error", Toast.LENGTH_SHORT).show();
                        btnSubmit.setEnabled(true);
                        btnSubmit.setText("Submit Report");
                    });
                }
            }
        });
    }

    private void saveReportToFirestore(String category, String description, String imageUrl, MaterialButton btnSubmit) {
        String userId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        String title = category + " Issue";
        
        Complaint newComplaint = new Complaint(title, category, description, "Reported", userId, imageUrl, currentLocationAddress);
        
        FirebaseFirestore.getInstance().collection("complaints")
            .add(newComplaint)
            .addOnSuccessListener(documentReference -> {
                Toast.makeText(this, "Issue Reported Successfully!", Toast.LENGTH_SHORT).show();
                finish();
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Firestore save failed", e);
                Toast.makeText(this, "Error reporting issue: " + e.getMessage(), Toast.LENGTH_LONG).show();
                btnSubmit.setEnabled(true);
                btnSubmit.setText("Submit Report");
            });
    }
}
