package com.example.personaai;

import android.content.Intent;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ChatActivity extends AppCompatActivity {

    // 模拟器地址 (10.0.2.2)
    private static final String SERVER_URL = "http://10.0.2.2:8000/chat";
    private static final String GENERATE_POST_URL = "http://10.0.2.2:8000/generate_post";
    private static final String EVOLVE_URL = "http://10.0.2.2:8000/evolve_persona";

    private EditText etInput;
    private Button btnSend;
    private RecyclerView recyclerView;

    private OkHttpClient client;
    private MsgAdapter adapter;
    private final List<Msg> msgList = new ArrayList<>();

    private Persona currentPersona;
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();
    private MenuItem followMenuItem;

    // TTS 对象
    private TextToSpeech tts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        Intent intent = getIntent();
        currentPersona = (Persona) intent.getSerializableExtra("persona_object");

        if (currentPersona == null) {
            Toast.makeText(this, "加载人设失败！", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Setup Toolbar
        androidx.appcompat.widget.Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(currentPersona.getName());
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        toolbar.setNavigationOnClickListener(v -> finish());

        // 初始化 TTS
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int result = tts.setLanguage(Locale.CHINA);
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    // 某些模拟器可能不支持中文TTS
                }
            }
        });

        etInput = findViewById(R.id.etInput);
        btnSend = findViewById(R.id.btnSend);
        recyclerView = findViewById(R.id.recyclerView);

        setupRecyclerView();
        setupHttpClient();
        loadHistoryMessages();

        btnSend.setOnClickListener(v -> sendMessage());
    }

    // --- 核心流式发送逻辑 ---
    private void sendToPython(String currentMessage) {
        databaseExecutor.execute(() -> {
            // 1. 准备历史记录
            AppDatabase db = AppDatabase.getDatabase(this);
            List<Msg> allHistory = db.msgDao().getMessagesByPersona(currentPersona.getId());
            int start = Math.max(0, allHistory.size() - 10);
            List<Msg> recentHistory = allHistory.subList(start, allHistory.size());

            JSONArray historyJson = new JSONArray();
            try {
                for (Msg m : recentHistory) {
                    JSONObject item = new JSONObject();
                    item.put("role", m.getType() == Msg.TYPE_SENT ? "user" : "assistant");
                    item.put("content", m.getContent());
                    historyJson.put(item);
                }

                JSONObject jsonBody = new JSONObject();
                jsonBody.put("message", currentMessage);
                jsonBody.put("persona_prompt", currentPersona.getPrompt());
                jsonBody.put("history", historyJson);

                Request request = new Request.Builder()
                        .url(SERVER_URL)
                        .post(RequestBody.create(jsonBody.toString(), MediaType.get("application/json")))
                        .build();

                // 2. 创建占位消息
                long timestamp = System.currentTimeMillis();
                Msg streamingMsg = new Msg("", Msg.TYPE_RECEIVED, currentPersona.getAvatarUrl(), currentPersona.getId(), timestamp);
                runOnUiThread(() -> {
                    msgList.add(streamingMsg);
                    adapter.notifyItemInserted(msgList.size() - 1);
                    recyclerView.scrollToPosition(msgList.size() - 1);
                });

                // 3. 处理流式响应
                try (Response response = client.newCall(request).execute()) {
                    if (!response.isSuccessful()) throw new IOException("Code " + response.code());

                    InputStream inputStream = response.body().byteStream();
                    BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                    StringBuilder fullResponseBuilder = new StringBuilder();
                    char[] buffer = new char[1024];
                    int bytesRead;

                    while ((bytesRead = reader.read(buffer)) != -1) {
                        String chunk = new String(buffer, 0, bytesRead);
                        fullResponseBuilder.append(chunk);

                        runOnUiThread(() -> {
                            streamingMsg.setContent(fullResponseBuilder.toString());
                            adapter.notifyItemChanged(msgList.size() - 1);
                            recyclerView.scrollToPosition(msgList.size() - 1);
                        });
                    }

                    // 保存到数据库
                    String finalContent = fullResponseBuilder.toString();
                    streamingMsg.setContent(finalContent);
                    saveMessageToDB(streamingMsg);

                } catch (Exception e) {
                    runOnUiThread(() -> Toast.makeText(ChatActivity.this, "流式接收失败: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                }

            } catch (Exception e) { e.printStackTrace(); }
        });
    }

    // --- 业务逻辑方法 ---

    private void sendMessage() {
        String msg = etInput.getText().toString().trim();
        if (!msg.isEmpty()) {
            appendMessage(msg, Msg.TYPE_SENT, "user");
            sendToPython(msg);
            etInput.setText("");
        }
    }

    private void appendMessage(String content, int type, String avatarUrl) {
        long timestamp = System.currentTimeMillis();
        Msg msg = new Msg(content, type, avatarUrl, currentPersona.getId(), timestamp);
        msgList.add(msg);
        adapter.notifyItemInserted(msgList.size() - 1);
        recyclerView.scrollToPosition(msgList.size() - 1);
        saveMessageToDB(msg);
    }

    private void saveMessageToDB(Msg msg) {
        databaseExecutor.execute(() -> {
            AppDatabase.getDatabase(this).msgDao().insert(msg);
        });
    }

    private void speakOut(String text) {
        if (tts != null) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, null);
            Toast.makeText(this, "正在朗读...", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadHistoryMessages() {
        databaseExecutor.execute(() -> {
            List<Msg> history = AppDatabase.getDatabase(this).msgDao().getMessagesByPersona(currentPersona.getId());
            runOnUiThread(() -> {
                msgList.clear();
                if (history != null) msgList.addAll(history);
                adapter.notifyDataSetChanged();
                if (!msgList.isEmpty()) recyclerView.scrollToPosition(msgList.size() - 1);
            });
        });
    }

    // --- 图文动态逻辑 ---
    private void requestAIPost() {
        Toast.makeText(this, "正在构思图文动态...", Toast.LENGTH_SHORT).show();
        JSONObject jsonBody = new JSONObject();
        try {
            jsonBody.put("persona_prompt", currentPersona.getPrompt());
        } catch (Exception e) { e.printStackTrace(); }

        RequestBody body = RequestBody.create(jsonBody.toString(), MediaType.get("application/json; charset=utf-8"));
        Request request = new Request.Builder().url(GENERATE_POST_URL).post(body).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                runOnUiThread(() -> Toast.makeText(ChatActivity.this, "生成失败: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                if (response.isSuccessful()) {
                    try {
                        String respStr = response.body().string();
                        JSONObject jsonObj = new JSONObject(respStr);

                        String postContent = jsonObj.optString("post_content", "");
                        String imagePrompt = jsonObj.optString("image_prompt", "");

                        String finalImageUrl = "";
                        if (!imagePrompt.isEmpty()) {
                            // 清洗 prompt，防止换行符导致 URL 断裂
                            String fullPrompt = "concept art, " + imagePrompt.replace("\n", " ").trim();
                            finalImageUrl = "https://image.pollinations.ai/prompt/" + URLEncoder.encode(fullPrompt, "UTF-8");
                        }

                        createAndSavePost(postContent, finalImageUrl);
                        runOnUiThread(() -> Toast.makeText(ChatActivity.this, "图文动态发布成功！", Toast.LENGTH_SHORT).show());
                    } catch (Exception e) { e.printStackTrace(); }
                }
            }
        });
    }

    private void createAndSavePost(String content, String imageUrl) {
        String postId = UUID.randomUUID().toString();
        long timestamp = System.currentTimeMillis();
        String finalImageUrl = (imageUrl == null) ? "" : imageUrl;

        Post newPost = new Post(
                postId,
                currentPersona.getId(),
                currentPersona.getName(),
                currentPersona.getAvatarUrl(),
                content,
                finalImageUrl,
                timestamp
        );

        databaseExecutor.execute(() -> AppDatabase.getDatabase(this).postDao().insert(newPost));
    }

    // --- 进化逻辑 ---
    private void performEvolution() {
        Toast.makeText(this, "正在根据记忆重塑灵魂...", Toast.LENGTH_LONG).show();
        databaseExecutor.execute(() -> {
            try {
                AppDatabase db = AppDatabase.getDatabase(this);
                List<Msg> history = db.msgDao().getMessagesByPersona(currentPersona.getId());
                int start = Math.max(0, history.size() - 20);
                List<Msg> recentHistory = history.subList(start, history.size());

                JSONArray historyJson = new JSONArray();
                for (Msg m : recentHistory) {
                    JSONObject item = new JSONObject();
                    item.put("role", m.getType() == Msg.TYPE_SENT ? "user" : "assistant");
                    item.put("content", m.getContent());
                    historyJson.put(item);
                }

                JSONObject jsonBody = new JSONObject();
                jsonBody.put("old_prompt", currentPersona.getPrompt());
                jsonBody.put("history", historyJson);

                RequestBody body = RequestBody.create(jsonBody.toString(), MediaType.get("application/json; charset=utf-8"));
                Request request = new Request.Builder().url(EVOLVE_URL).post(body).build();

                client.newCall(request).enqueue(new Callback() {
                    @Override
                    public void onFailure(@NonNull Call call, @NonNull IOException e) {
                        runOnUiThread(() -> Toast.makeText(ChatActivity.this, "进化失败", Toast.LENGTH_SHORT).show());
                    }

                    @Override
                    public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                        if (response.isSuccessful()) {
                            try {
                                String respStr = response.body().string();
                                JSONObject jsonObj = new JSONObject(respStr);
                                String newPrompt = jsonObj.getString("new_prompt");

                                currentPersona.setPrompt(newPrompt);
                                db.personaDao().update(currentPersona);

                                runOnUiThread(() -> Toast.makeText(ChatActivity.this, "进化成功！TA 已变得更懂你了。", Toast.LENGTH_LONG).show());
                            } catch (Exception e) { e.printStackTrace(); }
                        }
                    }
                });
            } catch (Exception e) { e.printStackTrace(); }
        });
    }

    // --- 关注逻辑 ---
    private void toggleFollowStatus() {
        boolean newState = !currentPersona.isFollowed();
        currentPersona.setFollowed(newState);
        updateFollowIcon();
        databaseExecutor.execute(() -> AppDatabase.getDatabase(this).personaDao().update(currentPersona));

        String msg = newState ? "已关注" : "已取消关注";
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void updateFollowIcon() {
        if (followMenuItem == null) return;
        if (currentPersona.isFollowed()) {
            followMenuItem.setIcon(android.R.drawable.btn_star_big_on);
            followMenuItem.setTitle("已关注");
        } else {
            followMenuItem.setIcon(android.R.drawable.btn_star_big_off);
            followMenuItem.setTitle("关注");
        }
    }

    // --- 搜索逻辑 ---
    private void performSearch(String keyword) {
        databaseExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getDatabase(this);
            List<Msg> results;
            if (keyword == null || keyword.trim().isEmpty()) {
                results = db.msgDao().getMessagesByPersona(currentPersona.getId());
            } else {
                results = db.msgDao().searchMessages(currentPersona.getId(), keyword.trim());
            }

            runOnUiThread(() -> {
                msgList.clear();
                msgList.addAll(results);
                adapter.notifyDataSetChanged();
                // 搜索时不需要滚到底部，方便查看结果
                if (keyword != null && keyword.trim().isEmpty()) {
                    recyclerView.scrollToPosition(msgList.size() - 1);
                }
            });
        });
    }

    // --- 菜单与生命周期 ---
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_chat, menu);
        followMenuItem = menu.findItem(R.id.action_follow);
        updateFollowIcon();

        MenuItem searchItem = menu.findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchItem.getActionView();
        searchView.setQueryHint("搜索聊天记录...");

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                performSearch(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                performSearch(newText);
                return true;
            }
        });

        searchItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
            @Override
            public boolean onMenuItemActionExpand(MenuItem item) { return true; }
            @Override
            public boolean onMenuItemActionCollapse(MenuItem item) {
                loadHistoryMessages();
                return true;
            }
        });

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_trigger_post) {
            requestAIPost();
            return true;
        } else if (item.getItemId() == R.id.action_follow) {
            toggleFollowStatus();
            return true;
        } else if (item.getItemId() == R.id.action_evolve) {
            performEvolution();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        super.onDestroy();
    }

    // --- 基础配置 ---
    private void setupRecyclerView() {
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        // layoutManager.setStackFromEnd(true); // 可选：从底部开始堆叠
        recyclerView.setLayoutManager(layoutManager);
        adapter = new MsgAdapter(msgList, this, content -> speakOut(content));
        recyclerView.setAdapter(adapter);
        // ✅✅✅ 新增：关闭 "更新动画" (防闪烁关键代码)
        // 这样流式输出时，文字不会抖动，体验极佳
        if (recyclerView.getItemAnimator() != null) {
            ((androidx.recyclerview.widget.SimpleItemAnimator) recyclerView.getItemAnimator()).setSupportsChangeAnimations(false);
        }
    }

    private void setupHttpClient() {
        // 降低读取超时，因为流式响应是即时的
        client = new OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build();
    }
}