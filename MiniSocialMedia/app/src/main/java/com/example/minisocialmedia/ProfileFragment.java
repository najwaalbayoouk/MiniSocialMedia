package com.example.minisocialmedia;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class ProfileFragment extends Fragment {

    private ImageView ivProfilePhoto;
    private TextView tvChangePhoto, tvEmail;
    private EditText etProfileName, etProfileBio;
    private Button btnSaveProfile, btnLogout;
    private ProgressBar progressBar;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private ActivityResultLauncher<String> pickImageLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Modern gallery image picker
        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        saveProfilePhoto(uri);
                    }
                }
        );
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        ivProfilePhoto = view.findViewById(R.id.ivProfilePhoto);
        tvChangePhoto = view.findViewById(R.id.tvChangePhoto);
        tvEmail = view.findViewById(R.id.tvEmail);
        etProfileName = view.findViewById(R.id.etProfileName);
        etProfileBio = view.findViewById(R.id.etProfileBio);
        btnSaveProfile = view.findViewById(R.id.btnSaveProfile);
        btnLogout = view.findViewById(R.id.btnLogout);
        progressBar = view.findViewById(R.id.progressBarProfile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        ivProfilePhoto.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        tvChangePhoto.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        btnSaveProfile.setOnClickListener(v -> saveProfileDetails());
        btnLogout.setOnClickListener(v -> logoutUser());

        loadProfile();
        return view;
    }

    private void loadProfile() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        tvEmail.setText(user.getEmail());
        setLoading(true);

        db.collection("users").document(user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    if (!isAdded()) return;
                    setLoading(false);

                    if (doc.exists()) {
                        String name = doc.getString("name");
                        String bio = doc.getString("bio");
                        String photoUrl = doc.getString("photoUrl");
                        String photoBase64 = doc.getString("photoBase64");

                        etProfileName.setText(name != null ? name : "");
                        etProfileBio.setText(bio != null ? bio : "");

                        if (!TextUtils.isEmpty(photoBase64)) {
                            displayBase64Image(photoBase64);
                        } else if (!TextUtils.isEmpty(photoUrl)) {
                            Glide.with(this)
                                    .load(photoUrl)
                                    .placeholder(android.R.drawable.ic_menu_camera)
                                    .into(ivProfilePhoto);
                        }
                    } else {
                        etProfileName.setText(user.getDisplayName());
                    }
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    setLoading(false);
                    Toast.makeText(getContext(), "Failed to load profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void saveProfileDetails() {
        String name = etProfileName.getText().toString().trim();
        String bio = etProfileBio.getText().toString().trim();

        if (TextUtils.isEmpty(name)) {
            etProfileName.setError("Name cannot be empty");
            etProfileName.requestFocus();
            return;
        }

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        setLoading(true);

        // Update Auth display name
        UserProfileChangeRequest updates = new UserProfileChangeRequest.Builder()
                .setDisplayName(name)
                .build();
        user.updateProfile(updates);

        // Update Firestore profile document
        Map<String, Object> profileData = new HashMap<>();
        profileData.put("uid", user.getUid());
        profileData.put("name", name);
        profileData.put("email", user.getEmail());
        profileData.put("bio", bio);

        db.collection("users").document(user.getUid())
                .set(profileData, SetOptions.merge())
                .addOnSuccessListener(unused -> {
                    if (!isAdded()) return;
                    setLoading(false);
                    Toast.makeText(getContext(), "Profile updated!", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    setLoading(false);
                    Toast.makeText(getContext(), "Update failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    /**
     * Compresses the selected image and saves it to Firestore as Base64.
     * Used because Firebase Storage requires the paid Blaze billing plan.
     */
    private void saveProfilePhoto(Uri imageUri) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null || getContext() == null) return;

        setLoading(true);
        try {
            InputStream inputStream = getContext().getContentResolver().openInputStream(imageUri);
            Bitmap original = BitmapFactory.decodeStream(inputStream);
            if (inputStream != null) inputStream.close();

            if (original == null) {
                setLoading(false);
                Toast.makeText(getContext(), "Could not read selected image", Toast.LENGTH_SHORT).show();
                return;
            }

            // Resize to max 300x300 and compress to keep Firestore document lightweight
            Bitmap resized = resizeBitmap(original, 300);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            resized.compress(Bitmap.CompressFormat.JPEG, 70, baos);
            String base64 = Base64.encodeToString(baos.toByteArray(), Base64.DEFAULT);

            Map<String, Object> update = new HashMap<>();
            update.put("photoBase64", base64);

            db.collection("users").document(user.getUid())
                    .set(update, SetOptions.merge())
                    .addOnSuccessListener(unused -> {
                        if (!isAdded()) return;
                        setLoading(false);
                        ivProfilePhoto.setImageBitmap(resized);
                        Toast.makeText(getContext(), "Profile photo updated!", Toast.LENGTH_SHORT).show();
                    })
                    .addOnFailureListener(e -> {
                        if (!isAdded()) return;
                        setLoading(false);
                        Toast.makeText(getContext(), "Photo save failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    });

        } catch (Exception e) {
            setLoading(false);
            Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Reference implementation for Firebase Storage upload.
     * Ready to use if the Firebase project is upgraded to the Blaze plan.
     */
    @SuppressWarnings("unused")
    private void uploadPhotoToFirebaseStorage(Uri imageUri) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        StorageReference ref = FirebaseStorage.getInstance()
                .getReference("profile_photos/" + user.getUid() + ".jpg");

        ref.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> ref.getDownloadUrl()
                        .addOnSuccessListener(downloadUri -> {
                            Map<String, Object> update = new HashMap<>();
                            update.put("photoUrl", downloadUri.toString());
                            db.collection("users").document(user.getUid())
                                    .set(update, SetOptions.merge());
                        }));
    }

    private Bitmap resizeBitmap(Bitmap bitmap, int maxSize) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        float ratio = (float) width / height;

        if (ratio > 1) {
            width = maxSize;
            height = Math.round(width / ratio);
        } else {
            height = maxSize;
            width = Math.round(height * ratio);
        }
        return Bitmap.createScaledBitmap(bitmap, width, height, true);
    }

    private void displayBase64Image(String base64) {
        try {
            byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
            Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            if (bitmap != null) {
                ivProfilePhoto.setImageBitmap(bitmap);
            }
        } catch (Exception ignored) {
        }
    }

    private void logoutUser() {
        mAuth.signOut();
        Intent intent = new Intent(getActivity(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        if (getActivity() != null) {
            getActivity().finish();
        }
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnSaveProfile.setEnabled(!loading);
    }
}