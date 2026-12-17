package com.example.minisocialmedia;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;

public class ChatFragment extends Fragment {

    private static final String RTDB_URL =
            "https://minisocialmedia-83de2-default-rtdb.europe-west1.firebasedatabase.app";

    private RecyclerView rvChat;
    private TextView tvEmptyChat;
    private ProgressBar progressBar;
    private EditText etMessage;
    private Button btnSend;

    private ChatAdapter chatAdapter;
    private List<ChatMessage> messageList;
    private DatabaseReference messagesRef;
    private ValueEventListener messagesListener;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private String currentUserName = "User";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chat, container, false);

        rvChat = view.findViewById(R.id.rvChat);
        tvEmptyChat = view.findViewById(R.id.tvEmptyChat);
        progressBar = view.findViewById(R.id.progressBarChat);
        etMessage = view.findViewById(R.id.etMessage);
        btnSend = view.findViewById(R.id.btnSend);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        FirebaseUser user = mAuth.getCurrentUser();
        String currentUid = user != null ? user.getUid() : "";
        if (user != null && !TextUtils.isEmpty(user.getDisplayName())) {
            currentUserName = user.getDisplayName();
        }
        loadUserName(currentUid);

        messageList = new ArrayList<>();
        chatAdapter = new ChatAdapter(messageList, currentUid);

        LinearLayoutManager layoutManager = new LinearLayoutManager(getContext());
        layoutManager.setStackFromEnd(true);
        rvChat.setLayoutManager(layoutManager);
        rvChat.setAdapter(chatAdapter);

        // Connect explicitly to the Belgium (europe-west1) Realtime Database
        messagesRef = FirebaseDatabase.getInstance(RTDB_URL).getReference("messages");

        listenForMessages();
        btnSend.setOnClickListener(v -> sendMessage());

        return view;
    }

    private void loadUserName(String uid) {
        if (TextUtils.isEmpty(uid)) return;
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    String name = doc.getString("name");
                    if (!TextUtils.isEmpty(name)) {
                        currentUserName = name;
                    }
                });
    }

    private void listenForMessages() {
        progressBar.setVisibility(View.VISIBLE);

        messagesListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                messageList.clear();

                for (DataSnapshot child : snapshot.getChildren()) {
                    ChatMessage msg = child.getValue(ChatMessage.class);
                    if (msg != null) {
                        messageList.add(msg);
                    }
                }

                chatAdapter.notifyDataSetChanged();
                tvEmptyChat.setVisibility(messageList.isEmpty() ? View.VISIBLE : View.GONE);

                if (!messageList.isEmpty()) {
                    rvChat.scrollToPosition(messageList.size() - 1);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Chat error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };

        messagesRef.addValueEventListener(messagesListener);
    }

    private void sendMessage() {
        String text = etMessage.getText().toString().trim();
        if (TextUtils.isEmpty(text)) {
            etMessage.setError("Enter a message");
            return;
        }

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            Toast.makeText(getContext(), "Please log in again", Toast.LENGTH_SHORT).show();
            return;
        }

        ChatMessage msg = new ChatMessage(
                user.getUid(),
                currentUserName,
                text,
                System.currentTimeMillis()
        );

        btnSend.setEnabled(false);
        messagesRef.push().setValue(msg)
                .addOnSuccessListener(unused -> {
                    if (!isAdded()) return;
                    btnSend.setEnabled(true);
                    etMessage.setText("");
                })
                .addOnFailureListener(e -> {
                    if (!isAdded()) return;
                    btnSend.setEnabled(true);
                    Toast.makeText(getContext(), "Send failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (messagesListener != null && messagesRef != null) {
            messagesRef.removeEventListener(messagesListener);
            messagesListener = null;
        }
    }
}