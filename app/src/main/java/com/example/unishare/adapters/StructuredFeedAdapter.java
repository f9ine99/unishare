package com.example.unishare.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.unishare.R;
import com.example.unishare.databinding.ItemFeedSectionHeaderBinding;
import com.example.unishare.databinding.ItemPostBinding;
import com.example.unishare.models.Post;
import com.example.unishare.utils.CategoryUiUtils;
import com.example.unishare.utils.TimeUtils;

import java.util.ArrayList;
import java.util.List;

public class StructuredFeedAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_SECTION = 0;
    private static final int TYPE_POST = 1;

    private final List<FeedRow> rows = new ArrayList<>();
    private PostAdapter.OnLikeClickListener likeClickListener;
    private PostAdapter.OnItemClickListener itemClickListener;

    public void setOnLikeClickListener(PostAdapter.OnLikeClickListener listener) {
        this.likeClickListener = listener;
    }

    public void setOnItemClickListener(PostAdapter.OnItemClickListener listener) {
        this.itemClickListener = listener;
    }

    public void setStructuredFeed(List<Post> academicPosts, List<Post> campusPosts,
                                  boolean showAcademicSection, boolean showCampusSection) {
        rows.clear();

        if (showAcademicSection) {
            rows.add(FeedRow.section(
                    R.string.section_academic_title,
                    R.string.section_academic_subtitle));
            for (Post post : academicPosts) {
                rows.add(FeedRow.post(post));
            }
        }

        if (showCampusSection) {
            rows.add(FeedRow.section(
                    R.string.section_campus_title,
                    R.string.section_campus_subtitle));
            for (Post post : campusPosts) {
                rows.add(FeedRow.post(post));
            }
        }

        notifyDataSetChanged();
    }

    public int getPostCount() {
        int count = 0;
        for (FeedRow row : rows) {
            if (row.type == TYPE_POST) {
                count++;
            }
        }
        return count;
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position).type;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_SECTION) {
            ItemFeedSectionHeaderBinding binding =
                    ItemFeedSectionHeaderBinding.inflate(inflater, parent, false);
            return new SectionViewHolder(binding);
        }
        ItemPostBinding binding = ItemPostBinding.inflate(inflater, parent, false);
        return new PostViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        FeedRow row = rows.get(position);
        if (holder instanceof SectionViewHolder) {
            ((SectionViewHolder) holder).bind(row);
        } else if (holder instanceof PostViewHolder) {
            ((PostViewHolder) holder).bind(row.post, position);
        }
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class SectionViewHolder extends RecyclerView.ViewHolder {
        private final ItemFeedSectionHeaderBinding binding;

        SectionViewHolder(ItemFeedSectionHeaderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(FeedRow row) {
            binding.tvSectionTitle.setText(row.sectionTitleRes);
            binding.tvSectionSubtitle.setText(row.sectionSubtitleRes);
        }
    }

    class PostViewHolder extends RecyclerView.ViewHolder {
        private final ItemPostBinding binding;

        PostViewHolder(ItemPostBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Post post, int adapterPosition) {
            CategoryUiUtils.bindCategoryBadge(binding.tvCategoryBadge, post.getCategory());

            binding.tvPostTitle.setText(post.getTitle());
            binding.tvPostContent.setText(post.getContent());

            String authorName = (post.getAuthorProfile() != null)
                    ? post.getAuthorProfile().getFullName() : "UniShare User";
            binding.tvAuthorName.setText(authorName);

            String uni = post.getUniversity() != null ? post.getUniversity() : "";
            String dept = post.getDepartment() != null ? post.getDepartment() : "";
            String timeAgo = TimeUtils.getTimeAgo(post.getCreatedAt());
            binding.tvPostMeta.setText(uni + " • " + dept + " • " + timeAgo);

            String initialChar = authorName.isEmpty() ? "U" : authorName.substring(0, 1).toUpperCase();
            binding.tvUserInitial.setText(initialChar);
            binding.tvUserInitial.setBackground(
                    PostAdapterHelper.getInitialGradient(binding.getRoot().getContext(), initialChar.charAt(0)));

            if (post.getCourse() != null && !post.getCourse().isEmpty()) {
                binding.tvPostCourse.setVisibility(View.VISIBLE);
                binding.tvPostCourse.setText(post.getCourse().toUpperCase());
            } else {
                binding.tvPostCourse.setVisibility(View.GONE);
            }

            String postId = post.getId() != null ? post.getId() : String.valueOf(adapterPosition);
            ViewCompat.setTransitionName(binding.postCard, "card_" + postId);
            ViewCompat.setTransitionName(binding.tvPostTitle, "title_" + postId);

            updateLikeUi(post, false);

            binding.getRoot().setOnClickListener(v -> {
                if (itemClickListener != null) {
                    itemClickListener.onItemClick(post, binding.postCard, binding.tvPostTitle);
                }
            });

            binding.btnLike.setOnClickListener(v -> {
                boolean newState = !post.isLiked();
                post.setLiked(newState);
                post.setLikesCount(newState ? post.getLikesCount() + 1 : Math.max(0, post.getLikesCount() - 1));
                updateLikeUi(post, true);
                if (likeClickListener != null) {
                    likeClickListener.onLikeClick(post, getBindingAdapterPosition());
                }
            });
        }

        private void updateLikeUi(Post post, boolean animate) {
            if (post.isLiked()) {
                binding.ivLikeIcon.setImageResource(R.drawable.ic_heart_filled);
                binding.ivLikeIcon.setColorFilter(null);
                binding.tvLikeCount.setTextColor(
                        ContextCompat.getColor(binding.getRoot().getContext(), R.color.primary));
                if (animate) {
                    Animation anim = AnimationUtils.loadAnimation(
                            binding.getRoot().getContext(), R.anim.scale_up);
                    binding.ivLikeIcon.startAnimation(anim);
                }
            } else {
                binding.ivLikeIcon.setImageResource(R.drawable.ic_heart);
                binding.ivLikeIcon.setColorFilter(
                        ContextCompat.getColor(binding.getRoot().getContext(), R.color.text_secondary));
                binding.tvLikeCount.setTextColor(
                        ContextCompat.getColor(binding.getRoot().getContext(), R.color.text_secondary));
            }
            binding.tvLikeCount.setText(String.valueOf(post.getLikesCount()));
        }
    }

    private static final class FeedRow {
        final int type;
        final int sectionTitleRes;
        final int sectionSubtitleRes;
        final Post post;

        private FeedRow(int type, int sectionTitleRes, int sectionSubtitleRes, Post post) {
            this.type = type;
            this.sectionTitleRes = sectionTitleRes;
            this.sectionSubtitleRes = sectionSubtitleRes;
            this.post = post;
        }

        static FeedRow section(int titleRes, int subtitleRes) {
            return new FeedRow(TYPE_SECTION, titleRes, subtitleRes, null);
        }

        static FeedRow post(Post post) {
            return new FeedRow(TYPE_POST, 0, 0, post);
        }
    }
}
