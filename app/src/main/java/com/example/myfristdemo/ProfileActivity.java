package com.example.myfristdemo;

import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

/**
 * 个人中心页面 - UI占位
 */
public class ProfileActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setTitle("个人中心");

        // TODO: 实现个人中心页面内容
        // 头像修改、昵称、性别、生日等个人信息编辑

        android.widget.TextView tv = new android.widget.TextView(this);
        tv.setText("个人中心 - 开发中...");
        tv.setTextSize(18);
        tv.setGravity(android.view.Gravity.CENTER);
        setContentView(tv);
    }
}
