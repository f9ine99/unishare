package com.example.unishare.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.unishare.databinding.ItemCommentBinding;
import com.example.unishare.models.Comment;
import com.example.unishare.utils.TimeUtils;

import java.util.ArrayList;
import java.util.List;

public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.CommentViewHolder> {

    private final List<Comment> comments = new ArrayList<>();

    public void setComments(List<Comment> newComments) {
        comments.clear();
        if (newComments != null) {
            comments.addAll(newComments);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCommentBinding binding = ItemCommentBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new CommentViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
        Comment comment = comments.get(position);
        String name = comment.getProfile() != null && comment.getProfile().getFullName() != null
                && !comment.getProfile().getFullName().isEmpty()
                ? comment.getProfile().getFullName()
                : "UniShare User";
        String username = (comment.getProfile() != null) ? comment.getProfile().getUsername() : null;
        holder.binding.tvCommentAuthor.setText(
                (username != null && !username.trim().isEmpty()) ? name + " @" + username : name
        );
        holder.binding.tvCommentMeta.setText(TimeUtils.getTimeAgo(comment.getCreatedAt()));
        holder.binding.tvCommentContent.setText(comment.getContent());
        String initial = name.substring(0, 1).toUpperCase();
        holder.binding.tvCommentInitial.setText(initial);
    }

    @Override
    public int getItemCount() {
        return comments.size();
    }

    static class CommentViewHolder extends RecyclerView.ViewHolder {
        final ItemCommentBinding binding;
        CommentViewHolder(ItemCommentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
