package com.hermes.chat;

import android.graphics.BitmapFactory;
import android.net.Uri;
import android.text.Html;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.ViewHolder> {

    public static final int STATUS_SENT = 0;
    public static final int STATUS_DELIVERED = 1;
    public static final int STATUS_READ = 2;

    private final List<ChatMessage> messages;

    public MessageAdapter(List<ChatMessage> messages) {
        this.messages = messages;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_chat_message, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ChatMessage msg = messages.get(position);

        if (msg.isUser()) {
            holder.userLayout.setVisibility(View.VISIBLE);
            holder.botLayout.setVisibility(View.GONE);
            bindMessage(holder.userText, holder.userTimestamp, holder.userCheckmark,
                       holder.userFileCard, holder.userFileIcon, holder.userFileName,
                       holder.userFileSize, holder.userFileImage, msg);
            // Checkmark
            switch (msg.getStatus()) {
                case STATUS_SENT:
                    holder.userCheckmark.setImageResource(R.drawable.ic_check_single);
                    break;
                case STATUS_DELIVERED:
                    holder.userCheckmark.setImageResource(R.drawable.ic_check_double);
                    break;
                case STATUS_READ:
                    holder.userCheckmark.setImageResource(R.drawable.ic_check_double_blue);
                    break;
            }
            holder.userCheckmark.setVisibility(View.VISIBLE);
        } else {
            holder.userLayout.setVisibility(View.GONE);
            holder.botLayout.setVisibility(View.VISIBLE);
            bindMessage(holder.botText, holder.botTimestamp, null,
                       holder.botFileCard, holder.botFileIcon, holder.botFileName,
                       holder.botFileSize, holder.botFileImage, msg);
        }
    }

    private void bindMessage(TextView textView, TextView timestamp, ImageView checkmark,
                             LinearLayout fileCard, ImageView fileIcon, TextView fileName,
                             TextView fileSize, ImageView fileImage, ChatMessage msg) {
        timestamp.setText(msg.getTimestamp());

        if (msg.hasFile()) {
            boolean isImage = msg.getFileMime() != null && msg.getFileMime().startsWith("image/");
            fileCard.setVisibility(isImage ? View.GONE : View.VISIBLE);
            fileImage.setVisibility(isImage ? View.VISIBLE : View.GONE);
            textView.setVisibility(View.GONE);

            if (isImage) {
                // Load image from URL (simplified - just set placeholder since we'd need Glide/Picasso)
                fileImage.setImageResource(android.R.drawable.ic_menu_gallery);
                fileImage.setVisibility(View.VISIBLE);
                // Hide text since image speaks for itself
                textView.setVisibility(View.GONE);
            } else {
                fileName.setText(msg.getFileName());
                fileSize.setText(msg.getFileSize() > 0 ? formatFileSize(msg.getFileSize()) : "");
                // Set file icon based on MIME type
                int iconRes = getFileIcon(msg.getFileMime());
                fileIcon.setImageResource(iconRes);
                fileCard.setVisibility(View.VISIBLE);
            }
        } else {
            fileCard.setVisibility(View.GONE);
            fileImage.setVisibility(View.GONE);
            textView.setVisibility(View.VISIBLE);
            textView.setText(Html.fromHtml(msg.getText(), Html.FROM_HTML_MODE_LEGACY));
        }
    }

    private int getFileIcon(String mime) {
        if (mime == null) return android.R.drawable.ic_menu_help;
        if (mime.contains("pdf")) return android.R.drawable.ic_menu_edit;
        if (mime.contains("text") || mime.contains("document")) return android.R.drawable.ic_menu_sort_by_size;
        if (mime.contains("audio")) return android.R.drawable.ic_media_play;
        if (mime.contains("video")) return android.R.drawable.ic_media_play;
        if (mime.contains("zip") || mime.contains("rar") || mime.contains("tar"))
            return android.R.drawable.ic_menu_compass;
        return android.R.drawable.ic_menu_help;
    }

    private String formatFileSize(long bytes) {
        String[] units = {"o", "Ko", "Mo", "Go"};
        int u = 0;
        double size = bytes;
        while (size >= 1024 && u < units.length - 1) {
            size /= 1024;
            u++;
        }
        return String.format("%.1f %s", size, units[u]);
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        LinearLayout userLayout, botLayout;
        LinearLayout userFileCard, botFileCard;
        ImageView userFileIcon, botFileIcon, userFileImage, botFileImage, userCheckmark;
        TextView userText, userTimestamp, userFileName, userFileSize;
        TextView botText, botTimestamp, botFileName, botFileSize;

        ViewHolder(View itemView) {
            super(itemView);
            userLayout = itemView.findViewById(R.id.userLayout);
            botLayout = itemView.findViewById(R.id.botLayout);
            userText = itemView.findViewById(R.id.userMessageText);
            botText = itemView.findViewById(R.id.messageText);
            userTimestamp = itemView.findViewById(R.id.userTimestamp);
            botTimestamp = itemView.findViewById(R.id.timestamp);
            userCheckmark = itemView.findViewById(R.id.userCheckmark);
            userFileCard = itemView.findViewById(R.id.userFileCard);
            botFileCard = itemView.findViewById(R.id.botFileCard);
            userFileIcon = itemView.findViewById(R.id.userFileIcon);
            botFileIcon = itemView.findViewById(R.id.botFileIcon);
            userFileName = itemView.findViewById(R.id.userFileName);
            botFileName = itemView.findViewById(R.id.botFileName);
            userFileSize = itemView.findViewById(R.id.userFileSize);
            botFileSize = itemView.findViewById(R.id.botFileSize);
            userFileImage = itemView.findViewById(R.id.userFileImage);
            botFileImage = itemView.findViewById(R.id.botFileImage);
        }
    }
}
