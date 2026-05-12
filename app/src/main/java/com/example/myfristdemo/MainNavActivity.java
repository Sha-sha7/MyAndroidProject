package com.example.myfristdemo;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.myfristdemo.fragment.BookshelfFragment;
import com.example.myfristdemo.fragment.MineFragment;
import com.example.myfristdemo.fragment.NewsFragment;
import com.example.myfristdemo.fragment.NovelFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * 主页面 Activity - 包含底部导航栏 + Fragment 切换
 * 登录成功后跳转到此页面
 */
public class MainNavActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main_nav);

        // 接收登录传递的用户名
        String username = getIntent().getStringExtra("username");

        bottomNavigation = findViewById(R.id.bottomNavigation);

        // 默认显示书架 Tab
        if (savedInstanceState == null) {
            replaceFragment(new BookshelfFragment(), username);
        }

        // 底部导航切换事件
        bottomNavigation.setOnItemSelectedListener(item -> {
            Fragment targetFragment = null;

            int itemId = item.getItemId();
            if (itemId == R.id.nav_bookshelf) {
                targetFragment = new BookshelfFragment();
            } else if (itemId == R.id.nav_news) {
                targetFragment = new NewsFragment();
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
     * 替换当前 Fragment 并传递用户信息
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
