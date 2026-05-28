package com.example.unishare.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;
import com.example.unishare.R;
import com.example.unishare.databinding.ItemPostBinding;
import com.example.unishare.models.Post;
import com.example.unishare.utils.CategoryUiUtils;
import com.example.unishare.utils.TimeUtils;
import java.util.ArrayList;
import java.util.List;

public class PostAdapter extends RecyclerView.Adapter<PostAdapter.PostViewHolder> {

    private List<Post> posts = new ArrayList<>();
    private OnLikeClickListener likeClickListener;
    private OnCommentClickListener commentClickListener;
    private OnShareClickListener shareClickListener;
    private OnSaveClickListener saveClickListener;
    private OnOptionsClickListener optionsClickListener;
    private OnItemClickListener itemClickListener;
    private String currentUserId;

    public interface OnLikeClickListener {
        void onLikeClick(Post post, int position);
    }

    public interface OnSaveClickListener {
        void onSaveClick(Post post, int position);
    }
    public interface OnCommentClickListener {
        void onCommentClick(Post post, int position);
    }
    public interface OnShareClickListener {
        void onShareClick(Post post, int position);
    }

    public interface OnOptionsClickListener {
        void onOptionsClick(Post post, View anchor);
    }

    public interface OnItemClickListener {
        void onItemClick(Post post, View cardView, View titleView);
    }

    public void setOnLikeClickListener(OnLikeClickListener listener) {
        this.likeClickListener = listener;
    }

    public void setOnSaveClickListener(OnSaveClickListener listener) {
        this.saveClickListener = listener;
    }
    public void setOnCommentClickListener(OnCommentClickListener listener) {
        this.commentClickListener = listener;
    }
    public void setOnShareClickListener(OnShareClickListener listener) {
        this.shareClickListener = listener;
    }

    public void setOnOptionsClickListener(OnOptionsClickListener listener) {
        this.optionsClickListener = listener;
    }

    public void setCurrentUserId(String userId) {
        this.currentUserId = userId;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.itemClickListener = listener;
    }

    public void setPosts(List<Post> newPosts) {
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new PostDiffCallback(this.posts, newPosts));
        this.posts.clear();
        this.posts.addAll(newPosts);
        diffResult.dispatchUpdatesTo(this);
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPostBinding binding = ItemPostBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new PostViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        Post post = posts.get(position);

        CategoryUiUtils.bindCategoryBadge(holder.binding.tvCategoryBadge, post.getCategory());
        holder.binding.tvPostTitle.setText(post.getTitle());
        holder.binding.tvPostContent.setText(post.getContent());
        
        String authorName = "UniShare User";
        String username = null;
        if (post.getAuthorProfile() != null) {
            if (post.getAuthorProfile().getFullName() != null
                    && !post.getAuthorProfile().getFullName().trim().isEmpty()) {
                authorName = post.getAuthorProfile().getFullName();
            }
            username = post.getAuthorProfile().getUsername();
        }
        String authorDisplay = (username != null && !username.trim().isEmpty())
                ? authorName + " @" + username
                : authorName;
        holder.binding.tvAuthorName.setText(authorDisplay);
        
        String timeAgo = TimeUtils.getTimeAgo(post.getCreatedAt());
        String uni = post.getUniversity() != null ? post.getUniversity() : "";
        String dept = post.getDepartment() != null ? post.getDepartment() : "";
        holder.binding.tvPostMeta.setText(uni + " • " + dept + " • " + timeAgo);

        String initialChar = authorName.isEmpty() ? "U" : authorName.substring(0, 1).toUpperCase();
        holder.binding.tvUserInitial.setText(initialChar);
        holder.binding.tvUserInitial.setBackground(
                PostAdapterHelper.getInitialGradient(holder.itemView.getContext(), initialChar.charAt(0)));

        if (post.getCourse() != null && !post.getCourse().isEmpty()) {
            holder.binding.tvPostCourse.setVisibility(View.VISIBLE);
            holder.binding.tvPostCourse.setText(post.getCourse().toUpperCase());
        } else {
            holder.binding.tvPostCourse.setVisibility(View.GONE);
        }

        if (post.hasResource()) {
            holder.binding.layoutResourceAttachment.setVisibility(View.VISIBLE);
            holder.binding.tvResourceName.setText(post.getResourceName());
        } else {
            holder.binding.layoutResourceAttachment.setVisibility(View.GONE);
        }

        // Set unique transition names for shared element transition
        ViewCompat.setTransitionName(holder.binding.postCard, "card_" + post.getId());
        ViewCompat.setTransitionName(holder.binding.tvPostTitle, "title_" + post.getId());

        updateLikeUI(holder, post, false);
        updateSaveUI(holder, post, false);
        holder.binding.tvCommentCount.setText(String.valueOf(post.getCommentsCount()));

        boolean isOwner = currentUserId != null
                && post.getUserId() != null
                && currentUserId.equals(post.getUserId());
        holder.binding.btnOptions.setVisibility(isOwner ? View.VISIBLE : View.GONE);
        holder.binding.btnOptions.setOnClickListener(v -> {
            if (optionsClickListener != null) {
                optionsClickListener.onOptionsClick(post, holder.binding.btnOptions);
            }
        });

        // Item Click (Open Detail)
        holder.itemView.setOnClickListener(v -> {
            if (itemClickListener != null) {
                itemClickListener.onItemClick(post, holder.binding.postCard, holder.binding.tvPostTitle);
            }
        });

        // Like Click
        holder.binding.btnLike.setOnClickListener(v -> {
            if (likeClickListener != null) {
                boolean newState = !post.isLiked();
                post.setLiked(newState);
                post.setLikesCount(newState ? post.getLikesCount() + 1 : Math.max(0, post.getLikesCount() - 1));
                
                updateLikeUI(holder, post, true);
                
                likeClickListener.onLikeClick(post, holder.getAdapterPosition());
            }
        });

        holder.binding.btnBookmark.setOnClickListener(v -> {
            if (saveClickListener != null) {
                boolean newState = !post.isSaved();
                post.setSaved(newState);
                updateSaveUI(holder, post, true);
                saveClickListener.onSaveClick(post, holder.getAdapterPosition());
            }
        });

        holder.binding.btnComment.setOnClickListener(v -> {
            if (commentClickListener != null) {
                commentClickListener.onCommentClick(post, holder.getAdapterPosition());
            }
        });
        holder.binding.btnShare.setOnClickListener(v -> {
            if (shareClickListener != null) {
                shareClickListener.onShareClick(post, holder.getAdapterPosition());
            }
        });
    }

    private void updateLikeUI(PostViewHolder holder, Post post, boolean animate) {
        if (post.isLiked()) {
            holder.binding.ivLikeIcon.setImageResource(R.drawable.ic_heart_filled);
            holder.binding.ivLikeIcon.setColorFilter(null);
            holder.binding.tvLikeCount.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.primary));
            
            if (animate) {
                Animation anim = AnimationUtils.loadAnimation(holder.itemView.getContext(), R.anim.scale_up);
                holder.binding.ivLikeIcon.startAnimation(anim);
            }
        } else {
            holder.binding.ivLikeIcon.setImageResource(R.drawable.ic_heart);
            holder.binding.ivLikeIcon.setColorFilter(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));
            holder.binding.tvLikeCount.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));
        }
        holder.binding.tvLikeCount.setText(String.valueOf(post.getLikesCount()));
    }

    private void updateSaveUI(PostViewHolder holder, Post post, boolean animate) {
        if (post.isSaved()) {
            holder.binding.btnBookmark.setImageResource(R.drawable.ic_bookmark_filled);
            holder.binding.btnBookmark.setColorFilter(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.primary));
            if (animate) {
                Animation anim = AnimationUtils.loadAnimation(holder.itemView.getContext(), R.anim.scale_up);
                holder.binding.btnBookmark.startAnimation(anim);
            }
        } else {
            holder.binding.btnBookmark.setImageResource(R.drawable.ic_bookmark);
            holder.binding.btnBookmark.setColorFilter(
                    ContextCompat.getColor(holder.itemView.getContext(), R.color.text_tertiary));
        }
    }

    @Override
    public int getItemCount() {
        return posts.size();
    }

    static class PostViewHolder extends RecyclerView.ViewHolder {
        ItemPostBinding binding;
        PostViewHolder(ItemPostBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    private static class PostDiffCallback extends DiffUtil.Callback {
        private final List<Post> oldList;
        private final List<Post> newList;

        PostDiffCallback(List<Post> oldList, List<Post> newList) {
            this.oldList = oldList;
            this.newList = newList;
        }

        @Override
        public int getOldListSize() { return oldList.size(); }
        @Override
        public int getNewListSize() { return newList.size(); }
        @Override
        public boolean areItemsTheSame(int oldPos, int newPos) {
            String oldId = oldList.get(oldPos).getId();
            String newId = newList.get(newPos).getId();
            if (oldId == null || newId == null) {
                return oldPos == newPos;
            }
            return oldId.equals(newId);
        }
        @Override
        public boolean areContentsTheSame(int oldPos, int newPos) {
            Post oldPost = oldList.get(oldPos);
            Post newPost = newList.get(newPos);
            String oldTitle = oldPost.getTitle() != null ? oldPost.getTitle() : "";
            String newTitle = newPost.getTitle() != null ? newPost.getTitle() : "";
            return oldTitle.equals(newTitle) &&
                    oldPost.isLiked() == newPost.isLiked() &&
                    oldPost.isSaved() == newPost.isSaved() &&
                    oldPost.getCommentsCount() == newPost.getCommentsCount() &&
                    oldPost.getLikesCount() == newPost.getLikesCount();
        }
    }

}
