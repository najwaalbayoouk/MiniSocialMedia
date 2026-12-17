package com.example.minisocialmedia;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class AddPostFragment extends Fragment {

    private EditText etPostText;
    private Button btnPublishPost;
    private ProgressBar progressBar;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add_post, container, false);

        etPostText = view.findViewById(R.id.etPostText);
        btnPublishPost = view.findViewById(R.id.btnPublishPost);
        progressBar = view.findViewById(R.id.progressBarPost);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        btnPublishPost.setOnClickListener(v -> publishPost());
        return view;
    }

    private void publishPost() {
        String text = etPostText.getText().toString().trim();
        if (TextUtils.isEmpty(text)) {
            etPostText.setError("Write something first");
            etPostText.requestFocus();
            return;
        }

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(getContext(), "Please log in again", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        String uid = user.getUid();

        // Fetch latest display name from Firestore profile
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    String authorName = doc.getString("name");
                    if (TextUtils.isEmpty(authorName)) {
                        authorName = !TextUtils.isEmpty(user.getDisplayName())
                                ? user.getDisplayName() : user.getEmail();
                    }
                    savePostToFirestore(text, uid, authorName);
                })
                .addOnFailureListener(e -> {
                    String fallbackName = !TextUtils.isEmpty(user.getDisplayName())
                            ? user.getDisplayName() : user.getEmail();
                    savePostToFirestore(text, uid, fallbackName);
                });
    }

    private void savePostToFirestore(String text, String uid, String authorName) {
        Post post = new Post(text, uid, authorName, System.currentTimeMillis());

        db.collection("posts").add(post)
                .addOnSuccessListener(ref -> {
                    if (!isAdded()) return;
                    setLoading(false);
                    etPostText.setText("");
                    Toast.makeText(getContext(), "Post published!", Toast.LENGTH_SHORT).show();

                    if (getActivity() instanceof MainActivity) {
                        ((MainActivity) getActivity()).switchToTab(0);
                    }
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    setLoading(false);
                    Toast.makeText(getContext(), "Failed to publish: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void setLoading(boolean loading) {
        progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnPublishPost.setEnabled(!loading);
    }
}