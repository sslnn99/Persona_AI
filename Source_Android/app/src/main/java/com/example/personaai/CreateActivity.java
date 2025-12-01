package com.example.personaai;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class CreateActivity extends AppCompatActivity {

    private static final String AI_RECOMMEND_URL = "http://10.0.2.2:8000/recommend_persona";

    private EditText etPersonaName, etPersonaDescription, etPersonaPrompt;
    private Button btnSavePersona, btnAIRecommend;
    private OkHttpClient client;
    private Persona personaToEdit;
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create);

        client = new OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .build();

        etPersonaName = findViewById(R.id.etPersonaName);
        etPersonaDescription = findViewById(R.id.etPersonaDescription);
        etPersonaPrompt = findViewById(R.id.etPersonaPrompt);
        btnSavePersona = findViewById(R.id.btnSavePersona);
        btnAIRecommend = findViewById(R.id.btnAIRecommend);

        personaToEdit = (Persona) getIntent().getSerializableExtra("persona_to_edit");

        if (personaToEdit != null) {
            setTitle("修改 Persona");
            btnSavePersona.setText("更新");
            etPersonaName.setText(personaToEdit.getName());
            etPersonaDescription.setText(personaToEdit.getDescription());
            etPersonaPrompt.setText(personaToEdit.getPrompt());
        }

        btnSavePersona.setOnClickListener(v -> saveOrUpdatePersona());
        btnAIRecommend.setOnClickListener(v -> requestAIRecommendation());
    }

    // ✅ 优化后的头像生成：结合名字 + 描述
    private String generateAvatarUrl(String name, String description) {
        try {
            // 1. 调整顺序：把“描述”放在最前面，权重更高
            // 截取前 100 个字符 (增加长度，让描述更完整)
            String shortDesc = description.length() > 100 ? description.substring(0, 100) : description;

            // 2. 构造更强的提示词 (Prompt Engineering)
            // 格式：[描述], [名字], high quality, distinct look
            String prompt = shortDesc + ", " + name + ", high quality, detailed face, distinct character design";

            String encodedPrompt = URLEncoder.encode(prompt, "UTF-8");

            // 3. ✅ 关键：添加 seed 参数
            // 使用 (名字+描述) 的哈希值作为种子，这样同一个角色的头像由于种子固定，会保持稳定；不同角色种子不同，头像就不同。
            long seed = (name + description).hashCode();

            // 拼接最终 URL (添加 nologo=true 去水印，width/height 控制尺寸)
            return "https://image.pollinations.ai/prompt/" + encodedPrompt + "?seed=" + seed + "&width=512&height=512&nologo=true";

        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
            return "";
        }
    }

    private void saveOrUpdatePersona() {
        String name = etPersonaName.getText().toString().trim();
        String description = etPersonaDescription.getText().toString().trim();
        String prompt = etPersonaPrompt.getText().toString().trim();

        if (name.isEmpty()) return;

        databaseExecutor.execute(() -> {
            AppDatabase db = AppDatabase.getDatabase(getApplicationContext());
            PersonaDao dao = db.personaDao();
            String message;

            // ✅ 传入 description 生成头像
            String avatarUrl = generateAvatarUrl(name, description);

            if (personaToEdit != null) {
                Persona updatedPersona = new Persona(
                        personaToEdit.getId(), name, description, prompt, avatarUrl, personaToEdit.isFollowed()
                );
                dao.update(updatedPersona);
                message = "更新成功!";
            } else {
                String id = UUID.randomUUID().toString();
                Persona newPersona = new Persona(id, name, description, prompt, avatarUrl, false);
                dao.insert(newPersona);
                message = "保存成功!";
            }

            runOnUiThread(() -> {
                Toast.makeText(CreateActivity.this, message, Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private void requestAIRecommendation() {
        btnAIRecommend.setEnabled(false);
        Request request = new Request.Builder().url(AI_RECOMMEND_URL).get().build();
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    Toast.makeText(CreateActivity.this, "失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    btnAIRecommend.setEnabled(true);
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (response.isSuccessful()) {
                    try {
                        String respStr = response.body().string();
                        JSONObject jsonObj = new JSONObject(respStr);
                        runOnUiThread(() -> {
                            etPersonaName.setText(jsonObj.optString("name"));
                            etPersonaDescription.setText(jsonObj.optString("description"));
                            etPersonaPrompt.setText(jsonObj.optString("prompt"));
                            btnAIRecommend.setEnabled(true);
                        });
                    } catch (Exception e) { e.printStackTrace(); }
                }
            }
        });
    }
}