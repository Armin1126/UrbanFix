package com.example.urbanfix;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ImageView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.airbnb.lottie.LottieAnimationView;
import com.bumptech.glide.Glide;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.yalantis.ucrop.UCrop;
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
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.Calendar;
import java.util.Objects;
import java.util.UUID;

public class ProfileActivity extends AppCompatActivity {

    private TextInputEditText etFirstName, etLastName, etDob, etEmail, etPhone, etCountry, etCity, etZipCode, etAddress;
    private MaterialButton btnSaveProfile, btnLogout, btnEditPhoto;
    private LottieAnimationView lottieLoading;
    private ImageView ivAvatar;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String userId;
    private String currentProfileImageUrl = "";

    private ActivityResultLauncher<Intent> pickImageLauncher;
    private static final String IMGBB_API_KEY = "0ad6180b5952df1e2ad7e5741acf9053";
    private final OkHttpClient client = new OkHttpClient();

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

        initializeViews();
        setupNavigation();
        setupImagePicker();

        etEmail.setText(user.getEmail());
        fetchProfileData();

        etDob.setOnClickListener(v -> showDatePicker());
        btnSaveProfile.setOnClickListener(v -> {
            setLoadingState(true);
            saveProfileData();
        });
        
        // FIXED: Wired the Logout button logic
        btnLogout.setOnClickListener(v -> handleLogout());
        
        btnEditPhoto.setOnClickListener(v -> showPhotoOptionsDialog());
    }

    private void initializeViews() {
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etDob = findViewById(R.id.etDob);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etCountry = findViewById(R.id.etCountry);
        etCity = findViewById(R.id.etCity);
        etZipCode = findViewById(R.id.etZipCode);
        etAddress = findViewById(R.id.etAddress);
        btnSaveProfile = findViewById(R.id.btnSaveProfile);
        btnLogout = findViewById(R.id.btnLogout);
        btnEditPhoto = findViewById(R.id.btnEditPhoto);
        lottieLoading = findViewById(R.id.lottieLoading);
        ivAvatar = findViewById(R.id.ivAvatar);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> finish());
        }
    }

    private void showPhotoOptionsDialog() {
        String[] options = {"Change Photo", "Remove Photo"};
        new MaterialAlertDialogBuilder(this)
                .setTitle("Profile Picture")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                        pickImageLauncher.launch(intent);
                    } else {
                        removeProfilePhoto();
                    }
                })
                .show();
    }

    private void removeProfilePhoto() {
        currentProfileImageUrl = "";
        ivAvatar.setPadding(24, 24, 24, 24); 
        ivAvatar.setImageResource(R.drawable.user);
        ivAvatar.setImageTintList(ContextCompat.getColorStateList(this, R.color.primary));
        ivAvatar.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        saveProfileData();
        SnackbarHelper.showSuccessSnackbar(findViewById(android.R.id.content), "Photo removed");
    }

    private void setupImagePicker() {
        pickImageLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                Uri sourceUri = result.getData().getData();
                if (sourceUri != null) startCrop(sourceUri);
            }
        });
    }

    private void startCrop(@NonNull Uri uri) {
        String destinationFileName = UUID.randomUUID().toString() + ".jpg";
        UCrop uCrop = UCrop.of(uri, Uri.fromFile(new File(getCacheDir(), destinationFileName)));
        
        UCrop.Options options = new UCrop.Options();
        options.setCircleDimmedLayer(true);
        options.setCompressionFormat(Bitmap.CompressFormat.JPEG);
        options.setCompressionQuality(80);
        options.setToolbarColor(ContextCompat.getColor(this, R.color.primary));
        options.setStatusBarColor(ContextCompat.getColor(this, R.color.primary));
        options.setActiveControlsWidgetColor(ContextCompat.getColor(this, R.color.primary));

        uCrop.withOptions(options)
             .withAspectRatio(1, 1)
             .start(this);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && requestCode == UCrop.REQUEST_CROP) {
            final Uri resultUri = UCrop.getOutput(data);
            if (resultUri != null) {
                try {
                    Bitmap bitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), resultUri);
                    uploadImageToImgBB(bitmap);
                } catch (IOException e) {
                    SnackbarHelper.showErrorSnackbar(findViewById(android.R.id.content), "Crop failed");
                }
            }
        }
    }

    private void uploadImageToImgBB(Bitmap bitmap) {
        setLoadingState(true);
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream);
        byte[] byteArray = stream.toByteArray();

        RequestBody requestBody = new MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("key", IMGBB_API_KEY)
                .addFormDataPart("image", "profile.jpg", RequestBody.create(byteArray, MediaType.parse("image/jpeg")))
                .build();

        Request request = new Request.Builder().url("https://api.imgbb.com/1/upload").post(requestBody).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() -> {
                    setLoadingState(false);
                    SnackbarHelper.showErrorSnackbar(findViewById(android.R.id.content), getString(R.string.upload_failed));
                });
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                try (ResponseBody responseBody = response.body()) {
                    if (response.isSuccessful() && responseBody != null) {
                        String url = new JSONObject(responseBody.string()).getJSONObject("data").getString("display_url");
                        runOnUiThread(() -> {
                            currentProfileImageUrl = url;
                            ivAvatar.setPadding(0, 0, 0, 0); 
                            ivAvatar.setImageTintList(null); 
                            ivAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
                            Glide.with(ProfileActivity.this).load(url).circleCrop().into(ivAvatar);
                            saveProfileData();
                        });
                    }
                } catch (Exception e) {
                    runOnUiThread(() -> setLoadingState(false));
                }
            }
        });
    }

    private void setupNavigation() {
        View bottomNav = findViewById(R.id.bottom_navigation);
        findViewById(R.id.navHome).setOnClickListener(v -> {
            Intent intent = new Intent(this, HomeActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            startActivity(intent);
            overridePendingTransition(0, 0);
        });
        findViewById(R.id.navReports).setOnClickListener(v -> {
            Intent intent = new Intent(this, MyReportsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            startActivity(intent);
            overridePendingTransition(0, 0);
        });
        findViewById(R.id.navProfile).setOnClickListener(v -> 
            SnackbarHelper.showSnackbarAboveBottomNav(findViewById(android.R.id.content), "Already on Profile", bottomNav, true)
        );
    }

    private void setLoadingState(boolean isLoading) {
        if (isLoading) {
            lottieLoading.setVisibility(View.VISIBLE);
            lottieLoading.playAnimation();
            btnSaveProfile.setText("");
        } else {
            lottieLoading.setVisibility(View.GONE);
            lottieLoading.cancelAnimation();
            btnSaveProfile.setText("SAVE PROFILE");
        }
        btnSaveProfile.setEnabled(!isLoading);
        btnLogout.setEnabled(!isLoading);
        btnEditPhoto.setEnabled(!isLoading);
    }

    private void fetchProfileData() {
        db.collection("users").document(userId).get().addOnSuccessListener(doc -> {
            if (doc.exists()) {
                UserProfile p = doc.toObject(UserProfile.class);
                if (p != null) {
                    etFirstName.setText(p.getFirstName());
                    etLastName.setText(p.getLastName());
                    etPhone.setText(p.getPhone());
                    etDob.setText(p.getDob());
                    etCountry.setText(p.getCountry());
                    etCity.setText(p.getCity());
                    etZipCode.setText(p.getZipCode());
                    etAddress.setText(p.getAddress());
                    currentProfileImageUrl = p.getProfileImageUrl();
                    if (currentProfileImageUrl != null && !currentProfileImageUrl.isEmpty()) {
                        ivAvatar.setPadding(0, 0, 0, 0);
                        ivAvatar.setImageTintList(null);
                        ivAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
                        Glide.with(this).load(currentProfileImageUrl).circleCrop().into(ivAvatar);
                    }
                }
            }
        });
    }

    private void saveProfileData() {
        UserProfile profile = new UserProfile(
                Objects.requireNonNull(etFirstName.getText()).toString().trim(),
                Objects.requireNonNull(etLastName.getText()).toString().trim(),
                Objects.requireNonNull(etPhone.getText()).toString().trim(),
                Objects.requireNonNull(etDob.getText()).toString().trim(),
                Objects.requireNonNull(etCountry.getText()).toString().trim(),
                Objects.requireNonNull(etCity.getText()).toString().trim(),
                Objects.requireNonNull(etZipCode.getText()).toString().trim(),
                Objects.requireNonNull(etAddress.getText()).toString().trim(),
                currentProfileImageUrl
        );

        db.collection("users").document(userId).set(profile)
                .addOnSuccessListener(aVoid -> {
                    setLoadingState(false);
                    SnackbarHelper.showSuccessSnackbar(findViewById(android.R.id.content), "Profile Saved!");
                })
                .addOnFailureListener(e -> {
                    setLoadingState(false);
                    SnackbarHelper.showErrorSnackbar(findViewById(android.R.id.content), "Error: " + e.getMessage());
                });
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(this, (view, y, m, d) -> {
            String dob = d + "/" + (m + 1) + "/" + y;
            etDob.setText(dob);
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void handleLogout() {
        mAuth.signOut();
        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
