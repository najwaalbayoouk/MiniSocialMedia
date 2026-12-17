package com.example.minisocialmedia;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    private RecyclerView rvPosts;
    private TextView tvEmptyPosts;
    private ProgressBar progressBar;

    private PostAdapter postAdapter;
    private List<Post> postList;
    private FirebaseFirestore db;
    private ListenerRegistration postsListener;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_home, container, false);

        rvPosts = view.findViewById(R.id.rvPosts);
        tvEmptyPosts = view.findViewById(R.id.tvEmptyPosts);
        progressBar = view.findViewById(R.id.progressBarHome);

        db = FirebaseFirestore.getInstance();
        postList = new ArrayList<>();
        postAdapter = new PostAdapter(postList);

        rvPosts.setLayoutManager(new LinearLayoutManager(getContext()));
        rvPosts.setAdapter(postAdapter);

        listenForPosts();
        return view;
    }

    private void listenForPosts() {
        progressBar.setVisibility(View.VISIBLE);

        // Real-time Firestore listener ordered newest first
        postsListener = db.collection("posts")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (!isAdded()) return;
                    progressBar.setVisibility(View.GONE);

                    if (error != null) {
                        Toast.makeText(getContext(), "Error loading posts: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }

                    postList.clear();
                    if (snapshots != null) {
                        for (DocumentSnapshot doc : snapshots.getDocuments()) {
                            Post post = doc.toObject(Post.class);
                            if (post != null) {
                                postList.add(post);
                            }
                        }
                    }

                    postAdapter.notifyDataSetChanged();
                    tvEmptyPosts.setVisibility(postList.isEmpty() ? View.VISIBLE : View.GONE);
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (postsListener != null) {
            postsListener.remove();
            postsListener = null;
        }
    }
}