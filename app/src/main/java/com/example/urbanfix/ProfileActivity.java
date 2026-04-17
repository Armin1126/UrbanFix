package com.example.urbanfix;

import android.Manifest;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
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
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ProfileActivity extends AppCompatActivity {

    private static final String IMGBB_API_KEY = "0ad6180b5952df1e2ad7e5741acf9053"; 

    private TextInputEditText etFirstName, etLastName, etEmailStatic, etPhone, etDob, etCountry, etCity, etZipCode, etAddress;
    private MaterialButton btnSaveProfile, btnLogout;
    private ProgressBar pbUpdate;
    private ImageView ivAvatar;
    private TextView btnEditPhoto;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String userId;
    private boolean isEditMode = false;
    private String currentProfileImageUrl = "";

    private Uri photoUri;
    private ActivityResultLauncher<Uri> takePictureLauncher;
    private ActivityResultLauncher<String> requestPermissionLauncher;
    private ActivityResultLauncher<String> pickGalleryLauncher;
    private OkHttpClient client = new OkHttpClient();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        FirebaseUser user = mAuth.getCurrentUser();

        if (user == null) {
            startActivity(new Intent(ProfileActivity.this, LoginActivity.class));
            finish();
            return;
        }
        userId = user.getUid();

        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etEmailStatic = findViewById(R.id.etEmailStatic);
        etPhone = findViewById(R.id.etPhone);
        etDob = findViewById(R.id.etDob);
        etCountry = findViewById(R.id.etCountry);
        etCity = findViewById(R.id.etCity);
        etZipCode = findViewById(R.id.etZipCode);
        etAddress = findViewById(R.id.etAddress);
        btnSaveProfile = findViewById(R.id.btnSaveProfile);
        btnLogout = findViewById(R.id.btnLogout);
        pbUpdate = findViewById(R.id.pbUpdate);
        ivAvatar = findViewById(R.id.ivAvatar);
        btnEditPhoto = findViewById(R.id.btnEditPhoto);

        etEmailStatic.setText(user.getEmail());
        setFieldsEnabled(false);
        fetchProfileData();

        etDob.setOnClickListener(v -> { if (isEditMode) showDatePicker(); });

        btnSaveProfile.setOnClickListener(v -> {
            if (!isEditMode) enableEditMode();
            else saveProfileData();
        });

        btnLogout.setOnClickListener(v -> {
            mAuth.signOut();
            Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });

        // Setup Photo Pickers
        requestPermissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
            if (isGranted) capturePhoto();
            else Toast.makeText(this, "Camera permission denied", Toast.LENGTH_SHORT).show();
        });

        takePictureLauncher = registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
            if (success && photoUri != null) uploadImageToImgBB(photoUri, true);
        });

        pickGalleryLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) uploadImageToImgBB(uri, false);
        });

        btnEditPhoto.setOnClickListener(v -> showImagePickerDialog());

        // Nav
        findViewById(R.id.navHome).setOnClickListener(v -> {
            startActivity(new Intent(ProfileActivity.this, HomeActivity.class));
            overridePendingTransition(0, 0); finish();
        });
        findViewById(R.id.navReports).setOnClickListener(v -> {
            startActivity(new Intent(ProfileActivity.this, MyReportsActivity.class));
            overridePendingTransition(0, 0); finish();
        });
    }

    private void showImagePickerDialog() {
        String[] options = {"Take Photo", "Choose from Gallery"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Update Profile Picture");
        builder.setItems(options, (dialog, which) -> {
            if (which == 0) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) capturePhoto();
                else requestPermissionLauncher.launch(Manifest.permission.CAMERA);
            } else {
                pickGalleryLauncher.launch("image/*");
            }
        });
        builder.show();
    }

    private void capturePhoto() {
        try {
            File photoFile = createImageFile();
            photoUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", photoFile);
            takePictureLauncher.launch(photoUri);
        } catch (IOException ex) {
            Toast.makeText(this, "Error creating photo file", Toast.LENGTH_SHORT).show();
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        return File.createTempFile("JPEG_" + timeStamp + "_", ".jpg", storageDir);
    }

    private File getFileFromUri(Uri uri) throws IOException {
        InputStream is = getContentResolver().openInputStream(uri);
        File file = new File(getCacheDir(), "temp_profile_" + System.currentTimeMillis() + ".jpg");
        FileOutputStream fos = new FileOutputStream(file);
        byte[] buffer = new byte[1024];
        int len;
        while ((len = is.read(buffer)) != -1) fos.write(buffer, 0, len);
        fos.close();
        is.close();
        return file;
    }

    private void uploadImageToImgBB(Uri uri, boolean isCameraUri) {
        btnEditPhoto.setText("Uploading...");
        btnEditPhoto.setEnabled(false);

        new Thread(() -> {
            try {
                File photoFile = isCameraUri ? new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), uri.getLastPathSegment()) : getFileFromUri(uri);
                if (!photoFile.exists() && isCameraUri) {
                    File[] files = getExternalFilesDir(Environment.DIRECTORY_PICTURES).listFiles();
                    if (files != null) {
                        for (File f : files) {
                            if (uri.toString().contains(f.getName())) { photoFile = f; break; }
                        }
                    }
                }

                if (!photoFile.exists()) throw new IOException("File not found");

                RequestBody requestBody = new MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("key", IMGBB_API_KEY)
                        .addFormDataPart("image", photoFile.getName(), RequestBody.create(photoFile, MediaType.parse("image/jpeg")))
                        .build();

                Request request = new Request.Builder().url("https://api.imgbb.com/1/upload").post(requestBody).build();
                client.newCall(request).enqueue(new Callback() {
                    @Override
                    public void onFailure(Call call, IOException e) {
                        runOnUiThread(() -> resetImageUploadState("Upload failed"));
                    }

                    @Override
                    public void onResponse(Call call, Response response) throws IOException {
                        if (response.isSuccessful()) {
                            try {
                                String responseData = response.body().string();
                                JSONObject json = new JSONObject(responseData);
                                String imageUrl = json.getJSONObject("data").getString("display_url");
                                currentProfileImageUrl = imageUrl;
                                
                                runOnUiThread(() -> {
                                    db.collection("users").document(userId).update("profileImageUrl", imageUrl);
                                    loadAvatar(imageUrl);
                                    resetImageUploadState("Profile picture updated!");
                                });
                            } catch (Exception e) { runOnUiThread(() -> resetImageUploadState("Error parsing response")); }
                        } else {
                            runOnUiThread(() -> resetImageUploadState("ImgBB Error"));
                        }
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> resetImageUploadState("Error: " + e.getMessage()));
            }
        }).start();
    }

    private void resetImageUploadState(String toastMessage) {
        btnEditPhoto.setText("Edit Photo");
        btnEditPhoto.setEnabled(true);
        if (toastMessage != null) Toast.makeText(this, toastMessage, Toast.LENGTH_SHORT).show();
    }

    private void loadAvatar(String url) {
        if (url != null && !url.isEmpty()) {
            ivAvatar.setImageTintList(null);
            ivAvatar.setPadding(0, 0, 0, 0);
            Glide.with(this).load(url).diskCacheStrategy(DiskCacheStrategy.ALL).into(ivAvatar);
        }
    }

    private void enableEditMode() {
        isEditMode = true;
        setFieldsEnabled(true);
        btnSaveProfile.setText("Save Changes");
    }

    private void disableEditMode() {
        isEditMode = false;
        setFieldsEnabled(false);
        btnSaveProfile.setText("Edit Profile");
    }

    private void setFieldsEnabled(boolean enabled) {
        etFirstName.setEnabled(enabled); etLastName.setEnabled(enabled); etPhone.setEnabled(enabled);
        etDob.setEnabled(enabled); etCountry.setEnabled(enabled); etCity.setEnabled(enabled);
        etZipCode.setEnabled(enabled); etAddress.setEnabled(enabled);
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, (view, y, m, d) -> etDob.setText(d + "/" + (m + 1) + "/" + y), cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void fetchProfileData() {
        db.collection("users").document(userId).get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                UserProfile profile = documentSnapshot.toObject(UserProfile.class);
                if (profile != null) {
                    etFirstName.setText(profile.getFirstName()); etLastName.setText(profile.getLastName());
                    etPhone.setText(profile.getPhone()); etDob.setText(profile.getDob());
                    etCountry.setText(profile.getCountry()); etCity.setText(profile.getCity());
                    etZipCode.setText(profile.getZipCode()); etAddress.setText(profile.getAddress());
                    currentProfileImageUrl = profile.getProfileImageUrl();
                    loadAvatar(currentProfileImageUrl);
                    btnSaveProfile.setText("Edit Profile");
                }
            } else {
                enableEditMode();
                btnSaveProfile.setText("Save Profile");
            }
        });
    }

    private void saveProfileData() {
        if (etFirstName.getText().toString().trim().isEmpty() || etLastName.getText().toString().trim().isEmpty()) {
            etFirstName.setError("Required"); etLastName.setError("Required"); return;
        }

        pbUpdate.setVisibility(View.VISIBLE);
        btnSaveProfile.setEnabled(false);

        UserProfile profile = new UserProfile(etFirstName.getText().toString().trim(), etLastName.getText().toString().trim(),
                etPhone.getText().toString().trim(), etDob.getText().toString().trim(), etCountry.getText().toString().trim(),
                etCity.getText().toString().trim(), etZipCode.getText().toString().trim(), etAddress.getText().toString().trim(),
                currentProfileImageUrl);

        db.collection("users").document(userId).set(profile).addOnSuccessListener(aVoid -> {
            pbUpdate.setVisibility(View.GONE); btnSaveProfile.setEnabled(true);
            Toast.makeText(this, "Profile Saved Successfully!", Toast.LENGTH_SHORT).show();
            disableEditMode();
        }).addOnFailureListener(e -> {
            pbUpdate.setVisibility(View.GONE); btnSaveProfile.setEnabled(true);
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }
}
