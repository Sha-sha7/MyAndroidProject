package com.example.myfristdemo;

import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

/**
 * 账号与安全页面 - UI占位
 */
public class SecurityActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setTitle("账号与安全");

        // TODO: 实现账号安全设置
        // 修改密码、绑定手机、第三方登录等

        android.widget.TextView tv = new android.widget.TextView(this);
        tv.setText("账号与安全 - 开发中...");
        tv.setTextSize(18);
        tv.setGravity(android.view.Gravity.CENTER);
        setContentView(tv);
    }
}
