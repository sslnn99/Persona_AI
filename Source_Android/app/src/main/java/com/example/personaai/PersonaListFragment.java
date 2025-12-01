package com.example.personaai;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PersonaListFragment extends Fragment implements PersonaAdapter.OnPersonaActionListener {

    private RecyclerView recyclerView;
    private PersonaAdapter adapter;
    private final List<Persona> personaList = new ArrayList<>();

    // 使用线程池执行数据库操作，避免阻塞主线程
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_persona_list, container, false);

        recyclerView = view.findViewById(R.id.personaRecyclerView);
        FloatingActionButton fab = view.findViewById(R.id.fabAddPersona);

        setupRecyclerView();

        // 点击悬浮按钮跳转到创建页面
        fab.setOnClickListener(v -> {
            startActivity(new Intent(getActivity(), CreateActivity.class));
        });

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        // 每次回到页面时，默认加载全部数据（无搜索词）
        loadPersonasFromDatabase(null);
    }

    private void setupRecyclerView() {
        // 初始化适配器，并将当前 Fragment 作为点击事件监听器传入
        adapter = new PersonaAdapter(personaList, this);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        recyclerView.setAdapter(adapter);
    }

    // ✅✅✅ 核心修改：支持搜索关键词
    // 参数 keyword: 如果为 null 或空字符串，则加载全部；否则执行模糊搜索
    public void loadPersonasFromDatabase(String keyword) {
        databaseExecutor.execute(() -> {
            if (getContext() == null) return;
            AppDatabase db = AppDatabase.getDatabase(getContext());

            List<Persona> result;
            if (keyword == null || keyword.trim().isEmpty()) {
                // 没有搜索词 -> 查询全部
                result = db.personaDao().getAllPersonas();
            } else {
                // 有搜索词 -> 调用 DAO 的搜索方法
                result = db.personaDao().searchPersonasByName(keyword);
            }

            // 切换回主线程更新 UI
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    adapter.updateData(result);
                });
            }
        });
    }

    // --- 实现 PersonaAdapter.OnPersonaActionListener 接口 ---

    @Override
    public void onPersonaClick(Persona persona) {
        // 点击列表项：跳转到聊天界面
        Intent intent = new Intent(getActivity(), ChatActivity.class);
        intent.putExtra("persona_object", persona);
        startActivity(intent);
    }

    @Override
    public void onPersonaEditClick(Persona persona) {
        // 点击编辑按钮：跳转到创建/编辑界面
        Intent intent = new Intent(getActivity(), CreateActivity.class);
        intent.putExtra("persona_to_edit", persona);
        startActivity(intent);
    }

    // ✅ 实现新增的接口方法
    @Override
    public void onPersonaDeleteClick(Persona persona) {
        // 复用之前的确认弹窗逻辑
        showDeleteDialog(persona);
    }

    @Override
    public void onPersonaLongClick(Persona persona) {
        showDeleteDialog(persona);
    }

    // 把删除逻辑抽离出来，供上面两个方法调用
    private void showDeleteDialog(Persona persona) {
        new AlertDialog.Builder(getContext())
                .setTitle("删除人设")
                .setMessage("确定要删除 \"" + persona.getName() + "\" 吗？")
                .setPositiveButton("删除", (dialog, which) -> deletePersonaFromDatabase(persona))
                .setNegativeButton("取消", null)
                .show();
    }

    private void deletePersonaFromDatabase(Persona persona) {
        databaseExecutor.execute(() -> {
            if (getContext() == null) return;

            // 1. 删除人设
            AppDatabase.getDatabase(getContext()).personaDao().delete(persona);

            // 2. 同时也删除该人设的聊天记录和动态，防止残留
//            AppDatabase.getDatabase(getContext()).msgDao().deleteByPersonaId(persona.getId());
//             AppDatabase.getDatabase(getContext()).postDao().deleteByPersonaId(persona.getId());

            // 3. 刷新列表
            loadPersonasFromDatabase(null);
        });
    }
}