package com.example.myfristdemo;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.myfristdemo.viewmodel.SplashViewModel;
import com.example.myfristdemo.api.TokenManager;

public class MainActivity extends AppCompatActivity {

    private TextView tvCountdown;
    private TextView tvSkip;
    private SplashViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvCountdown = findViewById(R.id.tvCountdown);
        tvSkip = findViewById(R.id.tvSkip);
        
        // 初始化 ViewModel
        viewModel = new ViewModelProvider(this).get(SplashViewModel.class);

        // 监听倒计时变化
        viewModel.getRemainingTime().observe(this, remaining -> {
            if (remaining > 0) {
                tvCountdown.setText("广告 " + remaining + "s");
            }
        });

        // 监听跳转事件 -> 直接进入主页（游客模式，无需强制登录）
        viewModel.getShouldNavigateToLogin().observe(this, shouldNavigate -> {
            if (shouldNavigate) {
                goHome();
            }
        });

        tvSkip.setOnClickListener(v -> {
            viewModel.skipCountdown();
        });

        // 启动倒计时
        viewModel.startCountdown();
    }

    /**
     * 跳转到主页面（支持游客模式：未登录也可进入）
     */
    private void goHome() {
        Intent intent = new Intent(MainActivity.this, MainNavActivity.class);
        intent.putExtra("username", TokenManager.getUsername());
        startActivity(intent);
        finish();
    }
}
