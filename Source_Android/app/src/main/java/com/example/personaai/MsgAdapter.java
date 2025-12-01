package com.example.personaai;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.List;

import io.noties.markwon.Markwon; // ✅ 引入 Markdown 库

public class MsgAdapter extends RecyclerView.Adapter<MsgAdapter.ViewHolder> {
    private final List<Msg> mMsgList;
    private final Markwon markwon; // ✅ 声明 Markwon 对象
    private final OnMessageClickListener messageClickListener;

    public interface OnMessageClickListener {
        void onMessageClick(String content);
    }

    public MsgAdapter(List<Msg> msgList, Context context, OnMessageClickListener listener) {
        this.mMsgList = msgList;
        // ✅ 初始化 Markwon 实例 (一次初始化，到处使用，性能更好)
        this.markwon = Markwon.create(context);
        this.messageClickListener = listener;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView msgText;
        ImageView avatar;

        public ViewHolder(View view) {
            super(view);
            msgText = view.findViewById(R.id.tv_message);
            avatar = view.findViewById(R.id.imageView);
        }
    }

    @Override
    public int getItemViewType(int position) {
        return mMsgList.get(position).getType();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view;
        if (viewType == Msg.TYPE_RECEIVED) {
            view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_msg_left, parent, false);
        } else {
            view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_msg_right, parent, false);
        }
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Msg msg = mMsgList.get(position);

        // ✅✅✅ 核心修改：使用 setMarkdown 渲染富文本
        // 这样当流式数据更新时，Markdown 格式（如 **粗体**）会实时生效
        markwon.setMarkdown(holder.msgText, msg.getContent());

        // 头像加载逻辑
        if (msg.getType() == Msg.TYPE_RECEIVED) {
            String avatarUrl = msg.getPersonaPrompt(); // 这里存的是 URL
            if (avatarUrl != null && !avatarUrl.isEmpty()) {
                Glide.with(holder.itemView.getContext())
                        .load(avatarUrl)
                        .placeholder(R.mipmap.ic_launcher_round)
                        .error(R.mipmap.ic_launcher_round)
                        .circleCrop()
                        .into(holder.avatar);
            } else {
                holder.avatar.setImageResource(R.mipmap.ic_launcher_round);
            }
        }

        // 点击朗读事件
        holder.msgText.setOnClickListener(v -> {
            if (messageClickListener != null) {
                messageClickListener.onMessageClick(msg.getContent());
            }
        });
    }

    @Override
    public int getItemCount() {
        return mMsgList.size();
    }
}