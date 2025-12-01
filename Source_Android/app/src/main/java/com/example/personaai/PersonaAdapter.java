//package com.example.personaai;
//
//import android.view.LayoutInflater;
//import android.view.View;
//import android.view.ViewGroup;
//import android.widget.ImageView;
//import android.widget.TextView;
//import androidx.annotation.NonNull;
//import androidx.recyclerview.widget.RecyclerView;
//
//import com.bumptech.glide.Glide;
//
//import java.io.UnsupportedEncodingException;
//import java.net.URLEncoder;
//import java.util.List;
//
//public class PersonaAdapter extends RecyclerView.Adapter<PersonaAdapter.ViewHolder> {
//
//    private final List<Persona> personaList;
//    private final OnPersonaActionListener listener;
//
//    public interface OnPersonaActionListener {
//        void onPersonaClick(Persona persona);
//        void onPersonaLongClick(Persona persona);
//        void onPersonaEditClick(Persona persona);
//    }
//
//    public PersonaAdapter(List<Persona> personaList, OnPersonaActionListener listener) {
//        this.personaList = personaList;
//        this.listener = listener;
//    }
//
//    @NonNull
//    @Override
//    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
//        View view = LayoutInflater.from(parent.getContext())
//                .inflate(R.layout.item_persona, parent, false);
//        return new ViewHolder(view);
//    }
//
//    @Override
//    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
//        Persona persona = personaList.get(position);
//        holder.bind(persona, listener);
//    }
//
//    @Override
//    public int getItemCount() {
//        return personaList.size();
//    }
//
//    static class ViewHolder extends RecyclerView.ViewHolder {
//        ImageView personaAvatar;
//        TextView personaName;
//        TextView personaDescription;
//        ImageView btnEditPersona;
//
//        public ViewHolder(@NonNull View itemView) {
//            super(itemView);
//            personaAvatar = itemView.findViewById(R.id.personaAvatar);
//            personaName = itemView.findViewById(R.id.personaName);
//            personaDescription = itemView.findViewById(R.id.personaDescription);
//            btnEditPersona = itemView.findViewById(R.id.btnEditPersona);
//        }
//
//        public void bind(final Persona persona, final OnPersonaActionListener listener) {
//            personaName.setText(persona.getName());
//            personaDescription.setText(persona.getDescription());
//
//            // --- THE FINAL, CORRECT FIX: URL Encode the text ---
//            String textForAvatar = persona.getName();
//            String encodedText = "";
//            try {
//                // Encode the text to be URL-safe (handles Chinese, spaces, etc.)
//                encodedText = URLEncoder.encode(textForAvatar, "UTF-8");
//            } catch (UnsupportedEncodingException e) {
//                e.printStackTrace();
//                // Fallback to a simple text if encoding fails
//                encodedText = "character";
//            }
//
//            String avatarUrl = "https://image.pollinations.ai/prompt/avatar%20" + encodedText;
//
//            Glide.with(itemView.getContext())
//                    .load(avatarUrl)
//                    .placeholder(R.mipmap.ic_launcher_round)
//                    .error(R.mipmap.ic_launcher_round)
//                    .circleCrop()
//                    .into(personaAvatar);
//
//            itemView.setOnClickListener(v -> listener.onPersonaClick(persona));
//            itemView.setOnLongClickListener(v -> {
//                listener.onPersonaLongClick(persona);
//                return true;
//            });
//            btnEditPersona.setOnClickListener(v -> listener.onPersonaEditClick(persona));
//        }
//
//        // 在 PersonaAdapter.java 中添加这个方法
//
//        public void updateData(List<Persona> newPersonas) {
//            this.personaList.clear();
//            this.personaList.addAll(newPersonas);
//            notifyDataSetChanged(); // 通知RecyclerView刷新
//        }
//    }
//}



package com.example.personaai;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button; // 假设你有编辑按钮
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.List;

public class PersonaAdapter extends RecyclerView.Adapter<PersonaAdapter.PersonaViewHolder> {

    // 动作监听接口，让 Fragment 来处理具体的点击逻辑
    public interface OnPersonaActionListener {
        void onPersonaClick(Persona persona);
        void onPersonaEditClick(Persona persona);
        // 如果需要长按删除，可以在这里添加
        void onPersonaLongClick(Persona persona);
        void onPersonaDeleteClick(Persona persona);
    }

    private List<Persona> personaList;
    private final OnPersonaActionListener listener;

    // --- 统一使用这个构造函数 ---
    public PersonaAdapter(List<Persona> personaList, OnPersonaActionListener listener) {
        this.personaList = personaList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public PersonaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_persona, parent, false); // 确保你的布局文件名是 item_persona.xml
        return new PersonaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PersonaViewHolder holder, int position) {
        Persona persona = personaList.get(position);
        holder.bind(persona, listener);
    }

    @Override
    public int getItemCount() {
        return personaList.size();
    }

    // 更新数据的方法，Fragment 会调用这个
    public void updateData(List<Persona> newPersonas) {
        this.personaList.clear();
        this.personaList.addAll(newPersonas);
        notifyDataSetChanged();
    }


    // ViewHolder 内部类
    static class PersonaViewHolder extends RecyclerView.ViewHolder {
        TextView personaName;
        TextView personaDescription;
        ImageView personaAvatar;
        ImageView btnEdit; // 假设你的 item 布局里有一个编辑按钮
        ImageView btnDelete; // ✅ 新增

        @SuppressLint("WrongViewCast")
        public PersonaViewHolder(@NonNull View itemView) {
            super(itemView);
            personaName = itemView.findViewById(R.id.personaName); // 确保ID匹配
            personaDescription = itemView.findViewById(R.id.personaDescription); // 确保ID匹配
            personaAvatar = itemView.findViewById(R.id.personaAvatar); // 确保ID匹配
            btnEdit = itemView.findViewById(R.id.btnEditPersona); // 确保ID匹配
            btnDelete = itemView.findViewById(R.id.btnDeletePersona);
        }

        public void bind(final Persona persona, final OnPersonaActionListener listener) {
            personaName.setText(persona.getName());
            personaDescription.setText(persona.getDescription());

            // 直接使用 Persona 对象中保存的 avatarUrl
            String savedAvatarUrl = persona.getAvatarUrl();

            Glide.with(itemView.getContext())
                    .load(savedAvatarUrl)
                    .placeholder(R.mipmap.ic_launcher_round) // 默认占位图
                    .error(R.mipmap.ic_launcher_round) // 加载失败时显示的图
                    .circleCrop()
                    .into(personaAvatar);

            // 设置整个 item 的点击事件
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onPersonaClick(persona);
                }
            });

            // 设置编辑按钮的点击事件
            if (btnEdit != null) {
                btnEdit.setOnClickListener(v -> {
                    if (listener != null) {
                        listener.onPersonaEditClick(persona);
                    }
                });
            }

            // ✅ 点击删除按钮
            if (btnDelete != null) {
                btnDelete.setOnClickListener(v -> listener.onPersonaDeleteClick(persona));
            }
        }
    }
}