package com.example.unishare.adapters;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.unishare.R;
import com.example.unishare.activities.CreatePostActivity;
import com.example.unishare.databinding.ItemCategoryHeaderBinding;
import com.example.unishare.utils.PostCategory;

public class CategoryHeaderAdapter extends RecyclerView.Adapter<CategoryHeaderAdapter.HeaderViewHolder> {

    private final String category;

    public CategoryHeaderAdapter(String category) {
        this.category = PostCategory.normalize(category);
    }

    @NonNull
    @Override
    public HeaderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCategoryHeaderBinding binding = ItemCategoryHeaderBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new HeaderViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull HeaderViewHolder holder, int position) {
        holder.bind(category);
    }

    @Override
    public int getItemCount() {
        return 1;
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        private final ItemCategoryHeaderBinding binding;

        HeaderViewHolder(ItemCategoryHeaderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(String category) {
            boolean academic = PostCategory.isAcademic(category);
            int uploadVisibility = academic ? View.VISIBLE : View.GONE;
            binding.tvAcademicUploadHint.setVisibility(uploadVisibility);
            binding.btnShareAcademicResource.setVisibility(uploadVisibility);

            if (academic) {
                binding.categoryBannerContent.setBackgroundResource(R.drawable.bg_category_banner_academic);
                binding.ivCategoryIcon.setImageResource(R.drawable.ic_academic);
                binding.tvCategoryBannerTitle.setText(R.string.section_academic_title);
                binding.tvCategoryBannerSubtitle.setText(R.string.section_academic_subtitle);
                binding.btnShareAcademicResource.setOnClickListener(v -> {
                    Intent intent = new Intent(v.getContext(), CreatePostActivity.class);
                    intent.putExtra("preset_category", PostCategory.ACADEMIC);
                    v.getContext().startActivity(intent);
                });
            } else {
                binding.categoryBannerContent.setBackgroundResource(R.drawable.bg_category_banner_campus);
                binding.ivCategoryIcon.setImageResource(R.drawable.ic_campus);
                binding.tvCategoryBannerTitle.setText(R.string.section_campus_title);
                binding.tvCategoryBannerSubtitle.setText(R.string.section_campus_subtitle);
                binding.btnShareAcademicResource.setOnClickListener(null);
            }
        }
    }
}
