package com.example.personaai;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar; // ✅ 引入 Toolbar
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private final PersonaListFragment personaListFragment = new PersonaListFragment();
    private final Fragment plazaFragment = new PlazaFragment();
    private final Fragment profileFragment = new ProfileFragment();

    private final FragmentManager fm = getSupportFragmentManager();
    private Fragment active = personaListFragment;

    private boolean isHomeTab = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // ✅✅✅ 核心修改：设置 Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar); // 激活标题栏！

        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setOnItemSelectedListener(navListener);

        fm.beginTransaction().add(R.id.fragment_container, profileFragment, "3").hide(profileFragment).commit();
        fm.beginTransaction().add(R.id.fragment_container, plazaFragment, "2").hide(plazaFragment).commit();
        fm.beginTransaction().add(R.id.fragment_container, personaListFragment, "1").commit();

        // 这里不用 setTitle 了，Toolbar 会自动处理
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("对话");
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);

        MenuItem searchItem = menu.findItem(R.id.action_search_persona);
        searchItem.setVisible(isHomeTab);

        SearchView searchView = (SearchView) searchItem.getActionView();
        searchView.setQueryHint("搜索角色名字...");

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                personaListFragment.loadPersonasFromDatabase(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                personaListFragment.loadPersonasFromDatabase(newText);
                return true;
            }
        });

        searchItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
            @Override
            public boolean onMenuItemActionExpand(MenuItem item) { return true; }
            @Override
            public boolean onMenuItemActionCollapse(MenuItem item) {
                personaListFragment.loadPersonasFromDatabase(null);
                return true;
            }
        });

        return true;
    }

    private final BottomNavigationView.OnItemSelectedListener navListener =
            item -> {
                Fragment selectedFragment = null;
                String title = "";
                int itemId = item.getItemId();

                if (itemId == R.id.navigation_personas) {
                    selectedFragment = personaListFragment;
                    title = "对话";
                    isHomeTab = true;
                } else if (itemId == R.id.navigation_plaza) {
                    selectedFragment = plazaFragment;
                    title = "广场";
                    isHomeTab = false;
                } else if (itemId == R.id.navigation_profile) {
                    selectedFragment = profileFragment;
                    title = "我的";
                    isHomeTab = false;
                }

                if (selectedFragment != null) {
                    fm.beginTransaction().hide(active).show(selectedFragment).commit();
                    active = selectedFragment;

                    // ✅ 切换 Tab 时更新 Toolbar 标题
                    if (getSupportActionBar() != null) {
                        getSupportActionBar().setTitle(title);
                    }

                    invalidateOptionsMenu();
                    return true;
                }
                return false;
            };
}