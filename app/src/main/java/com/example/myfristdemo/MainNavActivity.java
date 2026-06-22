package com.example.myfristdemo;

import android.os.Bundle;
import android.view.MenuItem;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.myfristdemo.fragment.BookshelfFragment;
import com.example.myfristdemo.fragment.MineFragment;
import com.example.myfristdemo.fragment.QuizFragment;
import com.example.myfristdemo.fragment.NovelFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * 主页面 Activity - 底部导航 + Fragment 切换
 */
public class MainNavActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main_nav);

        // 接收登录传递的用户名（游客模式可能为 null）
        String username = getIntent().getStringExtra("username");

        initToolbar();
        initBottomNavigation(username);

        // 默认显示书架 Tab
        if (savedInstanceState == null) {
            replaceFragment(new BookshelfFragment(), username);
        }
    }

    /**
     * 初始化 Toolbar
     */
    private void initToolbar() {
        setSupportActionBar(findViewById(R.id.toolbar));
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(false);
        }
    }

    /**
     * 初始化底部导航
     */
    private void initBottomNavigation(String username) {
        bottomNavigation = findViewById(R.id.bottomNavigation);

        bottomNavigation.setOnItemSelectedListener(item -> {
            Fragment targetFragment = null;
            int itemId = item.getItemId();
            if (itemId == R.id.nav_bookshelf) {
                targetFragment = new BookshelfFragment();
            } else if (itemId == R.id.nav_news) {
                // 「刷题」Tab → 显示刷题 Fragment（导航栏保持不变）
                targetFragment = new QuizFragment();
            } else if (itemId == R.id.nav_novel) {
                targetFragment = new NovelFragment();
            } else if (itemId == R.id.nav_mine) {
                targetFragment = new MineFragment();
            }

            if (targetFragment != null) {
                replaceFragment(targetFragment, username);
                return true;
            }
            return false;
        });
    }

    /**
     * 替换当前 Fragment
     */
    private void replaceFragment(Fragment fragment, String username) {
        Bundle args = new Bundle();
        args.putString("username", username);
        fragment.setArguments(args);

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}
