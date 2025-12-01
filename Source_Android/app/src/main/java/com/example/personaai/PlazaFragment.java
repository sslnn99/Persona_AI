package com.example.personaai;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import android.widget.LinearLayout; // ✅ 引入


public class PlazaFragment extends Fragment implements PostAdapter.OnPostClickListener {

    private RecyclerView plazaRecyclerView;
    private PostAdapter adapter;
    private final List<Post> postList = new ArrayList<>();
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private OkHttpClient client;
    private LinearLayout layoutEmptyState; // ✅ 新增

    // 推荐接口地址 (模拟器 10.0.2.2)
    private static final String RECOMMEND_URL = "http://10.0.2.2:8000/smart_recommend";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_plaza, container, false);

        plazaRecyclerView = view.findViewById(R.id.plazaRecyclerView);
        ExtendedFloatingActionButton btnRecommend = view.findViewById(R.id.btnSmartRecommend);
        layoutEmptyState = view.findViewById(R.id.layoutEmptyState); // ✅ 绑定
        // 初始化网络客户端
        client = new OkHttpClient();

        setupRecyclerView();

        // ✅ 点击“猜你喜欢”
        btnRecommend.setOnClickListener(v -> performSmartRecommendation());

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadPostsFromDatabase();
    }

    // ✅✅✅ 核心功能：智能推荐算法实现
    private void performSmartRecommendation() {
        Toast.makeText(getContext(), "AI 正在分析你的兴趣偏好...", Toast.LENGTH_SHORT).show();

        databaseExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getDatabase(getContext());

            // 1. 获取特征数据
            List<Persona> liked = db.personaDao().getInteractedPersonas(); // 我关注的
            List<Persona> candidates = db.personaDao().getCandidatePersonas(); // 候选池

            if (candidates.isEmpty()) {
                getActivity().runOnUiThread(() -> Toast.makeText(getContext(), "没有更多陌生人了！", Toast.LENGTH_SHORT).show());
                return;
            }

            // 2. 构建 JSON 数据
            JSONArray likedJson = new JSONArray();
            for (Persona p : liked) likedJson.put(p.getName() + ": " + p.getDescription());

            JSONArray candidateJson = new JSONArray();
            for (Persona p : candidates) candidateJson.put(p.getName() + ": " + p.getDescription());

            JSONObject jsonBody = new JSONObject();
            try {
                jsonBody.put("liked_personas", likedJson);
                jsonBody.put("candidate_personas", candidateJson);
            } catch (Exception e) { e.printStackTrace(); }

            // 3. 发送网络请求
            RequestBody body = RequestBody.create(jsonBody.toString(), MediaType.get("application/json; charset=utf-8"));
            Request request = new Request.Builder().url(RECOMMEND_URL).post(body).build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(@NonNull Call call, @NonNull IOException e) {
                    if (getActivity() != null) {
                        getActivity().runOnUiThread(() -> Toast.makeText(getContext(), "推荐失败: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                    }
                }

                @Override
                public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                    if (response.isSuccessful()) {
                        try {
                            String respStr = response.body().string();
                            JSONObject jsonObj = new JSONObject(respStr);

                            String reason = jsonObj.optString("reason", "为您精选");
                            JSONArray recArray = jsonObj.getJSONArray("recommendations");

                            List<String> names = new ArrayList<>();
                            final List<Persona> recPersonas = new ArrayList<>();

                            for (int i = 0; i < recArray.length(); i++) {
                                // ✅ 修正：后端返回的是字符串列表
                                String recString = recArray.getString(i);

                                // 截取名字（格式 "Name: Desc" -> "Name"）
                                String pName = recString;
                                if (recString.contains(":")) {
                                    pName = recString.split(":")[0].trim();
                                }
                                names.add(pName);

                                // 模糊匹配找到对应的 Persona 对象
                                for (Persona p : candidates) {
                                    if (p.getName().contains(pName) || pName.contains(p.getName())) {
                                        if (!recPersonas.contains(p)) {
                                            recPersonas.add(p);
                                        }
                                        break;
                                    }
                                }
                            }

                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> showRecommendDialog(reason, names, recPersonas));
                            }

                        } catch (Exception e) {
                            e.printStackTrace();
                            if (getActivity() != null) {
                                getActivity().runOnUiThread(() -> Toast.makeText(getContext(), "解析错误: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                            }
                        }
                    }
                }
            });
        });
    }

    // ✅ 展示推荐结果的自定义弹窗
    private void showRecommendDialog(String reason, List<String> names, List<Persona> personas) {
        if (personas.isEmpty()) {
            Toast.makeText(getContext(), "AI 没能选出合适的推荐...", Toast.LENGTH_SHORT).show();
            return;
        }

        // 加载自定义布局
        View dialogView = LayoutInflater.from(getContext()).inflate(R.layout.dialog_recommend, null);

        TextView tvReason = dialogView.findViewById(R.id.tvRecommendReason);
        RecyclerView rvList = dialogView.findViewById(R.id.rvRecommendList);
        Button btnClose = dialogView.findViewById(R.id.btnCloseDialog);

        tvReason.setText(reason);

        // 设置列表 (复用 PersonaAdapter)
        rvList.setLayoutManager(new LinearLayoutManager(getContext()));
        PersonaAdapter recommendAdapter = new PersonaAdapter(personas, new PersonaAdapter.OnPersonaActionListener() {
            @Override
            public void onPersonaClick(Persona persona) {
                // 点击跳转聊天
                Intent intent = new Intent(getContext(), ChatActivity.class);
                intent.putExtra("persona_object", persona);
                startActivity(intent);
            }
            // 不需要的功能留空
            @Override public void onPersonaEditClick(Persona p) {}
            @Override public void onPersonaLongClick(Persona p) {}
            @Override public void onPersonaDeleteClick(Persona p) {}
        });
        rvList.setAdapter(recommendAdapter);

        // 创建并显示
        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setView(dialogView)
                .setCancelable(true)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }

        btnClose.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    // --- 基础列表逻辑 ---

    private void setupRecyclerView() {
        plazaRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new PostAdapter(getContext(), postList, this);
        plazaRecyclerView.setAdapter(adapter);
    }

    private void loadPostsFromDatabase() {
        databaseExecutor.execute(() -> {
            if (getContext() == null) return;
            AppDatabase db = AppDatabase.getDatabase(getContext());
            List<Post> dbPosts = db.postDao().getAllPosts();
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    postList.clear();
                    postList.addAll(dbPosts);
                    adapter.notifyDataSetChanged();
                    // ✅✅✅ 核心修改：控制空状态显示
                    if (postList.isEmpty()) {
                        layoutEmptyState.setVisibility(View.VISIBLE);
                        plazaRecyclerView.setVisibility(View.GONE);
                    } else {
                        layoutEmptyState.setVisibility(View.GONE);
                        plazaRecyclerView.setVisibility(View.VISIBLE);
                    }
                });
            }
        });
    }

    // --- 接口实现 ---

    @Override
    public void onPostClick(Post post) {
        loadPersonaAndStartChat(post.getPersonaId());
    }

    @Override
    public void onPostDeleteClick(Post post) {
        new AlertDialog.Builder(getContext())
                .setTitle("删除动态")
                .setMessage("确定要删除这条动态吗？")
                .setPositiveButton("删除", (dialog, which) -> deletePost(post))
                .setNegativeButton("取消", null)
                .show();
    }

    private void deletePost(Post post) {
        databaseExecutor.execute(() -> {
            if (getContext() == null) return;
            AppDatabase.getDatabase(getContext()).postDao().delete(post);
            loadPostsFromDatabase();
        });
    }

    private void loadPersonaAndStartChat(String personaId) {
        databaseExecutor.execute(() -> {
            if (getContext() == null) return;
            Persona persona = AppDatabase.getDatabase(getContext()).personaDao().getPersonaById(personaId);
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (persona != null) {
                        Intent intent = new Intent(getContext(), ChatActivity.class);
                        intent.putExtra("persona_object", persona);
                        startActivity(intent);
                    }
                });
            }
        });
    }
}