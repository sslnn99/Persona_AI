package com.example.personaai;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EditUserActivity extends AppCompatActivity {

    private EditText etName, etDesc;
    private UserProfileManager profileManager;
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create);

        profileManager = new UserProfileManager(this);
        setTitle("编辑个人资料");

        etName = findViewById(R.id.etPersonaName);
        etDesc = findViewById(R.id.etPersonaDescription);
        findViewById(R.id.etPersonaPrompt).setVisibility(android.view.View.GONE);
        findViewById(R.id.btnAIRecommend).setVisibility(android.view.View.GONE);

        etName.setText(profileManager.getName().contains("点击") ? "" : profileManager.getName());
        etDesc.setText(profileManager.getDescription().contains("点击") ? "" : profileManager.getDescription());

        Button btnSave = findViewById(R.id.btnSavePersona);
        btnSave.setText("保存并生成 AI 替身");
        btnSave.setOnClickListener(v -> saveProfile());
    }

    private void saveProfile() {
        String name = etName.getText().toString().trim();
        String desc = etDesc.getText().toString().trim();

        if (name.isEmpty()) return;

        String avatarUrl = "";
        try {
            // 1. 构造提示词
            String shortDesc = desc.length() > 100 ? desc.substring(0, 100) : desc;
            String prompt = shortDesc + ", " + name + ", digital avatar, cool style, high resolution";

            String encodedPrompt = URLEncoder.encode(prompt, "UTF-8");

            // 2. 生成随机种子
            long seed = (name + desc).hashCode();

            // 3. 拼接 URL
            avatarUrl = "https://image.pollinations.ai/prompt/" + encodedPrompt + "?seed=" + seed + "&width=512&height=512&nologo=true";

        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
        }

        profileManager.saveProfile(name, desc, avatarUrl);
        syncToDatabase(name, desc, avatarUrl);
    }

    private void syncToDatabase(String name, String desc, String avatarUrl) {
        String selfPrompt = "You are a digital replica of " + name + ". Description: " + desc;
        Persona selfPersona = new Persona("USER_SELF", name + " (AI替身)", desc, selfPrompt, avatarUrl, true);

        databaseExecutor.execute(() -> {
            AppDatabase.getDatabase(this).personaDao().insert(selfPersona);
            runOnUiThread(() -> {
                Toast.makeText(this, "保存成功", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }
}
