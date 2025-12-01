package com.example.personaai;

import android.content.Context;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;

public class PostAdapter extends RecyclerView.Adapter<PostAdapter.ViewHolder> {

    private final List<Post> postList;
    private final Context context;
    private final OnPostClickListener listener;


    // ✅ 修改接口：增加删除方法
    public interface OnPostClickListener {
        void onPostClick(Post post);       // 点击帖子进入聊天
        void onPostDeleteClick(Post post); // ✅ 点击删除
    }

    public PostAdapter(Context context, List<Post> postList, OnPostClickListener listener) {
        this.context = context;
        this.postList = postList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_post, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Post post = postList.get(position);

        holder.postPersonaName.setText(post.getPersonaName());
        holder.postContent.setText(post.getContent());

        CharSequence timeAgo = DateUtils.getRelativeTimeSpanString(
                post.getTimestamp(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS);
        holder.postTimestamp.setText(timeAgo);

        // 加载头像
        Glide.with(context)
                .load(post.getPersonaAvatarUrl())
                .circleCrop()
                .placeholder(R.mipmap.ic_launcher_round)
                .into(holder.postAvatar);

        // ✅ 加载配图逻辑
        String imageUrl = post.getImageUrl();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            holder.postImage.setVisibility(View.VISIBLE);

            Glide.with(context)
                    .load(imageUrl)
                    .centerCrop()
                    .placeholder(android.R.drawable.ic_menu_gallery) // 加载中显示灰色山峰
                    .error(R.mipmap.ic_launcher) // ✅ 新增：加载失败显示 APP 图标 (这样你就知道是不是挂了)
                    .into(holder.postImage);

            // ✅ 新增：点击图片，弹出 URL 让你检查
            holder.postImage.setOnClickListener(v -> {
                // 打印到 Logcat，或者直接 Toast 出来
                System.out.println("DEBUG_IMAGE_URL: " + imageUrl);
                // 如果 URL 很长，Toast 可能显示不全，但这能证明 URL 存在
                android.widget.Toast.makeText(context, "正在加载: " + imageUrl, android.widget.Toast.LENGTH_LONG).show();
            });

        } else {
            holder.postImage.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> listener.onPostClick(post));
        // ✅ 点击垃圾桶 -> 删除
        holder.btnDelete.setOnClickListener(v -> listener.onPostDeleteClick(post));
    }

    @Override
    public int getItemCount() { return postList.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView postAvatar;
        TextView postPersonaName;
        TextView postContent;
        TextView postTimestamp;
        ImageView postImage; // ✅ 新增
        ImageView btnDelete; // ✅ 新增

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            postAvatar = itemView.findViewById(R.id.imgPostAvatar);
            postPersonaName = itemView.findViewById(R.id.tvPostName);
            postContent = itemView.findViewById(R.id.tvPostContent);
            postTimestamp = itemView.findViewById(R.id.tvPostTime);
            postImage = itemView.findViewById(R.id.imgPostImage); // ✅ 绑定
            btnDelete = itemView.findViewById(R.id.btnDeletePost); // ✅ 绑定
        }
    }
}