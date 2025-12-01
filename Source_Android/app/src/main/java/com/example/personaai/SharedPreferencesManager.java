package com.example.personaai;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SharedPreferencesManager {

    private static final String PREF_NAME = "PersonaPrefs";
    private static final String KEY_PERSONAS = "personas";
    // New key for posts
    private static final String KEY_POSTS = "posts";

    private final SharedPreferences sharedPreferences;
    private final Gson gson;

    public SharedPreferencesManager(Context context) {
        sharedPreferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        gson = new Gson();
    }

    // --- Persona Methods ---
    public void savePersonas(List<Persona> personaList) {
        String json = gson.toJson(personaList);
        sharedPreferences.edit().putString(KEY_PERSONAS, json).apply();
    }

    public List<Persona> loadPersonas() {
        String json = sharedPreferences.getString(KEY_PERSONAS, null);
        if (json == null) {
            return new ArrayList<>();
        }
        Type type = new TypeToken<ArrayList<Persona>>() {}.getType();
        return gson.fromJson(json, type);
    }

    // --- Post Methods (New) ---
    public void savePosts(List<Post> postList) {
        String json = gson.toJson(postList);
        sharedPreferences.edit().putString(KEY_POSTS, json).apply();
    }

    public List<Post> loadPosts() {
        String json = sharedPreferences.getString(KEY_POSTS, null);
        if (json == null) {
            return new ArrayList<>();
        }
        Type type = new TypeToken<ArrayList<Post>>() {}.getType();
        List<Post> posts = gson.fromJson(json, type);
        // Sort posts by timestamp, newest first
        Collections.sort(posts, (p1, p2) -> Long.compare(p2.getTimestamp(), p1.getTimestamp()));
        return posts;
    }
}
