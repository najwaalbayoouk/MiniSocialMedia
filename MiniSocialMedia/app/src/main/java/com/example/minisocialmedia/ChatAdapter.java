package com.example.minisocialmedia;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_SENT = 1;
    private static final int TYPE_RECEIVED = 2;

    private final List<ChatMessage> messages;
    private final String currentUserId;
    private final SimpleDateFormat timeFormat =
            new SimpleDateFormat("hh:mm a", Locale.getDefault());

    public ChatAdapter(List<ChatMessage> messages, String currentUserId) {
        this.messages = messages;
        this.currentUserId = currentUserId;
    }

    @Override
    public int getItemViewType(int position) {
        ChatMessage msg = messages.get(position);
        if (msg.getSenderId() != null && msg.getSenderId().equals(currentUserId)) {
            return TYPE_SENT;
        }
        return TYPE_RECEIVED;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_SENT) {
            return new SentViewHolder(inflater.inflate(R.layout.item_message_sent, parent, false));
        } else {
            return new ReceivedViewHolder(inflater.inflate(R.layout.item_message_received, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ChatMessage msg = messages.get(position);
        String time = timeFormat.format(new Date(msg.getTimestamp()));

        if (holder instanceof SentViewHolder) {
            ((SentViewHolder) holder).tvMsgText.setText(msg.getText());
            ((SentViewHolder) holder).tvMsgTime.setText(time);
        } else if (holder instanceof ReceivedViewHolder) {
            ReceivedViewHolder r = (ReceivedViewHolder) holder;
            r.tvSenderName.setText(msg.getSenderName() != null ? msg.getSenderName() : "User");
            r.tvMsgText.setText(msg.getText());
            r.tvMsgTime.setText(time);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class SentViewHolder extends RecyclerView.ViewHolder {
        TextView tvMsgText, tvMsgTime;

        SentViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMsgText = itemView.findViewById(R.id.tvMsgText);
            tvMsgTime = itemView.findViewById(R.id.tvMsgTime);
        }
    }

    static class ReceivedViewHolder extends RecyclerView.ViewHolder {
        TextView tvSenderName, tvMsgText, tvMsgTime;

        ReceivedViewHolder(@NonNull View itemView) {
            super(itemView);
            tvSenderName = itemView.findViewById(R.id.tvSenderName);
            tvMsgText = itemView.findViewById(R.id.tvMsgText);
            tvMsgTime = itemView.findViewById(R.id.tvMsgTime);
        }
    }
}