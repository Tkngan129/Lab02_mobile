package com.example.translatorapp.voicechat.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;
import com.example.translatorapp.R;
import com.example.translatorapp.voicechat.model.ChatMessage;
import java.util.ArrayList;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_USER = 101;
    private static final int TYPE_BOT  = 202;
    private List<ChatMessage> dataSet = new ArrayList<>();

    public void submitList(List<ChatMessage> incoming) {
        if (incoming == null) return;
        DiffUtil.DiffResult res = DiffUtil.calculateDiff(new ChatDiff(dataSet, incoming));
        dataSet = new ArrayList<>(incoming);
        res.dispatchUpdatesTo(this);
    }

    @Override
    public int getItemViewType(int pos) {
        return dataSet.get(pos).isUser() ? TYPE_USER : TYPE_BOT;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater f = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_USER) {
            return new UserMsgHolder(f.inflate(R.layout.item_message_user, parent, false));
        }
        return new BotMsgHolder(f.inflate(R.layout.item_message_bot, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int p) {
        ChatMessage m = dataSet.get(p);
        if (h instanceof UserMsgHolder) ((UserMsgHolder) h).fill(m);
        else if (h instanceof BotMsgHolder) ((BotMsgHolder) h).fill(m);
    }

    @Override
    public int getItemCount() {
        return dataSet.size();
    }

    static class UserMsgHolder extends RecyclerView.ViewHolder {
        TextView content, time;
        UserMsgHolder(View v) {
            super(v);
            content = v.findViewById(R.id.tvOriginalText);
            time = v.findViewById(R.id.tvTimestamp);
        }
        void fill(ChatMessage m) {
            content.setText(m.getOriginalText());
            time.setText(m.getTimestamp());
            itemView.setAlpha(m.getStatus() == ChatMessage.Status.SENDING ? 0.5f : 1.0f);
            content.setBackgroundResource(m.getStatus() == ChatMessage.Status.ERROR ? 
                R.drawable.bg_bubble_error : R.drawable.bg_bubble_user);
        }
    }

    static class BotMsgHolder extends RecyclerView.ViewHolder {
        TextView main, sub, time;
        BotMsgHolder(View v) {
            super(v);
            main = v.findViewById(R.id.tvTranslatedText);
            sub = v.findViewById(R.id.tvLangInfo);
            time = v.findViewById(R.id.tvTimestamp);
        }
        void fill(ChatMessage m) {
            main.setText(m.getTranslatedText());
            sub.setText(m.getLangLabel());
            time.setText(m.getTimestamp());
        }
    }

    private static class ChatDiff extends DiffUtil.Callback {
        private final List<ChatMessage> oldItems, newItems;
        ChatDiff(List<ChatMessage> o, List<ChatMessage> n) { oldItems = o; newItems = n; }
        @Override public int getOldListSize() { return oldItems.size(); }
        @Override public int getNewListSize() { return newItems.size(); }
        @Override public boolean areItemsTheSame(int op, int np) {
            ChatMessage a = oldItems.get(op), b = newItems.get(np);
            return a.getTimestamp().equals(b.getTimestamp()) && a.getSender() == b.getSender();
        }
        @Override public boolean areContentsTheSame(int op, int np) {
            ChatMessage a = oldItems.get(op), b = newItems.get(np);
            return a.getStatus() == b.getStatus() && 
                   (a.getTranslatedText() != null ? a.getTranslatedText().equals(b.getTranslatedText()) : b.getTranslatedText() == null);
        }
    }
}