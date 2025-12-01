package com.example.personaai;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ProfileFragment extends Fragment implements PersonaAdapter.OnPersonaActionListener {

    // UI 控件
    private RecyclerView recyclerView;
    private PersonaAdapter adapter;
    private TextView tvUserName, tvUserDesc;
    private ImageView imgUserAvatar;
    private LinearLayout headerContainer;
    private Button btnChatWithSelf;
    private LinearLayout layoutEmptyState;
    // ✅ 新增：退出按钮引用
    private Button btnLogout;

    // 数据与逻辑
    private final List<Persona> followedList = new ArrayList<>();
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private UserProfileManager profileManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        // 1. 初始化控件
        recyclerView = view.findViewById(R.id.rvFollowedPersonas);
        tvUserName = view.findViewById(R.id.tvUserName);
        tvUserDesc = view.findViewById(R.id.tvUserDesc);
        imgUserAvatar = view.findViewById(R.id.imgUserAvatar);
        headerContainer = view.findViewById(R.id.headerContainer);
        btnChatWithSelf = view.findViewById(R.id.btnChatWithSelf);
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState);

        // ✅✅✅ 绑定退出按钮 (必须确保 XML 里有这个 ID)
        btnLogout = view.findViewById(R.id.btnLogout);

        profileManager = new UserProfileManager(getContext());

        // 2. 设置头部点击事件 (编辑资料)
        headerContainer.setOnClickListener(v -> {
            startActivity(new Intent(getActivity(), EditUserActivity.class));
        });

        // 3. 设置 AI 替身聊天点击事件
        btnChatWithSelf.setOnClickListener(v -> startChatWithSelf());

        // 4. ✅✅✅ 设置退出登录点击事件 (核心逻辑)
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> {
                // 1. 清除登录状态 Session
                new SessionManager(getContext()).logout();

                // 2. 断开数据库连接 (模拟切换环境)
                AppDatabase.logout(getContext());

                // 3. 跳转回登录页，并清空任务栈 (防止按返回键回到主页)
                Intent intent = new Intent(getActivity(), LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);

                // 4. 结束当前 Activity
                if (getActivity() != null) {
                    getActivity().finish();
                }
            });
        }

        // 5. 初始化列表
        setupRecyclerView();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadFollowedPersonas();
        refreshUserProfile();
    }

    // --- 核心功能逻辑 ---

    private void refreshUserProfile() {
        tvUserName.setText(profileManager.getName());
        tvUserDesc.setText(profileManager.getDescription());

        String avatarUrl = profileManager.getAvatarUrl();
        if (!avatarUrl.isEmpty()) {
            Glide.with(this)
                    .load(avatarUrl)
                    .circleCrop()
                    .placeholder(R.mipmap.ic_launcher_round)
                    .skipMemoryCache(true)
                    .diskCacheStrategy(DiskCacheStrategy.NONE)
                    .into(imgUserAvatar);
        }
    }

    private void startChatWithSelf() {
        databaseExecutor.execute(() -> {
            if (getContext() == null) return;
            Persona selfPersona = AppDatabase.getDatabase(getContext()).personaDao().getPersonaById("USER_SELF");

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (selfPersona != null) {
                        Intent intent = new Intent(getActivity(), ChatActivity.class);
                        intent.putExtra("persona_object", selfPersona);
                        startActivity(intent);
                    } else {
                        Toast.makeText(getContext(), "请先点击上方区域，完善你的个人资料！", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }

    private void loadFollowedPersonas() {
        databaseExecutor.execute(() -> {
            if (getContext() == null) return;
            List<Persona> result = AppDatabase.getDatabase(getContext()).personaDao().getFollowedPersonas();

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    adapter.updateData(result);

                    // 控制空状态显示
                    if (result.isEmpty()) {
                        layoutEmptyState.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    } else {
                        layoutEmptyState.setVisibility(View.GONE);
                        recyclerView.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new PersonaAdapter(followedList, this);
        recyclerView.setAdapter(adapter);
    }

    // --- 实现接口方法 ---

    @Override
    public void onPersonaClick(Persona persona) {
        Intent intent = new Intent(getActivity(), ChatActivity.class);
        intent.putExtra("persona_object", persona);
        startActivity(intent);
    }

    @Override
    public void onPersonaEditClick(Persona persona) {
        Intent intent = new Intent(getActivity(), CreateActivity.class);
        intent.putExtra("persona_to_edit", persona);
        startActivity(intent);
    }

    @Override
    public void onPersonaDeleteClick(Persona persona) {
        showUnfollowDialog(persona);
    }

    @Override
    public void onPersonaLongClick(Persona persona) {
        showUnfollowDialog(persona);
    }

    private void showUnfollowDialog(Persona persona) {
        new AlertDialog.Builder(getContext())
                .setTitle("取消关注")
                .setMessage("确定要取消关注 " + persona.getName() + " 吗？")
                .setPositiveButton("取消关注", (dialog, which) -> unfollowPersona(persona))
                .setNegativeButton("取消", null)
                .show();
    }

    private void unfollowPersona(Persona persona) {
        persona.setFollowed(false);
        databaseExecutor.execute(() -> {
            if (getContext() == null) return;
            AppDatabase.getDatabase(getContext()).personaDao().update(persona);
            loadFollowedPersonas();
        });
    }
}