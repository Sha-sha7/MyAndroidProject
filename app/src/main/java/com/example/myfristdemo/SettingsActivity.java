package com.example.myfristdemo;

import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

/**
 * 常用功能配置页面 - UI占位
 */
public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setTitle("常用功能配置");

        // TODO: 实现功能配置
        // 字体大小、阅读背景色、自动夜间模式等

        android.widget.TextView tv = new android.widget.TextView(this);
        tv.setText("常用功能配置 - 开发中...");
        tv.setTextSize(18);
        tv.setGravity(android.view.Gravity.CENTER);
        setContentView(tv);
    }
}
