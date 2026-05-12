package com.example.myfristdemo;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.myfristdemo.api.ApiClient;
import com.example.myfristdemo.api.ApiService;
import com.example.myfristdemo.api.model.ApiResponse;
import com.example.myfristdemo.api.model.RegisterRequest;
import com.example.myfristdemo.api.model.SendCodeRequest;

import java.util.regex.Pattern;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * 注册页面 - 邮箱验证码注册
 * 流程: 填写用户名/邮箱/密码 → 点击"获取验证码" → 输入6位验证码 → 点击注册
 */
public class RegisterActivity extends AppCompatActivity {

    private EditText etUsername, etEmail, etVerificationCode, etPassword, etConfirmPassword;
    private Button btnSendCode, btnDoRegister;
    private ApiService apiService;
    private CountDownTimer countDownTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.registerRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 初始化控件
        etUsername = findViewById(R.id.etRegUsername);
        etEmail = findViewById(R.id.etRegEmail);
        etVerificationCode = findViewById(R.id.etVerificationCode);
        etPassword = findViewById(R.id.etRegPassword);
        etConfirmPassword = findViewById(R.id.etRegConfirmPassword);
        btnSendCode = findViewById(R.id.btnSendCode);
        btnDoRegister = findViewById(R.id.btnDoRegister);

        apiService = ApiClient.getApiService();

        // 获取验证码按钮
        btnSendCode.setOnClickListener(v -> doSendCode());

        // 注册按钮
        btnDoRegister.setOnClickListener(v -> doRegister());

        // 返回登录
        TextView tvBackLogin = findViewById(R.id.tvBackToLogin);
        tvBackLogin.setOnClickListener(v -> finish());
    }

    /**
     * 发送邮箱验证码 + 60秒倒计时
     */
    private void doSendCode() {
        String email = etEmail.getText().toString().trim();

        if (TextUtils.isEmpty(email)) {
            Toast.makeText(this, "请先输入邮箱地址", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!isEmail(email)) {
            Toast.makeText(this, "邮箱格式不正确", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSendCode.setEnabled(false);
        Toast.makeText(this, "正在发送验证码...", Toast.LENGTH_SHORT).show();

        apiService.sendEmailCode(new SendCodeRequest(email)).enqueue(new Callback<ApiResponse<Void>>() {
            @Override
            public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                ApiResponse<Void> body = response.body();
                if (body != null && body.isSuccess()) {
                    Toast.makeText(RegisterActivity.this,
                            "验证码已发送到 " + email, Toast.LENGTH_LONG).show();
                    startCountDown();
                } else {
                    String msg = (body != null) ? body.getMsg() : "发送失败";
                    Toast.makeText(RegisterActivity.this, msg, Toast.LENGTH_SHORT).show();
                    btnSendCode.setEnabled(true);
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                Toast.makeText(RegisterActivity.this,
                        "网络连接失败: " + t.getMessage(), Toast.LENGTH_LONG).show();
                btnSendCode.setEnabled(true);
            }
        });
    }

    /**
     * 启动60秒倒计时
     */
    private void startCountDown() {
        countDownTimer = new CountDownTimer(60 * 1000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int seconds = (int) (millisUntilFinished / 1000);
                btnSendCode.setText("重新发送(" + seconds + "s)");
                btnSendCode.setEnabled(false);
            }

            @Override
            public void onFinish() {
                btnSendCode.setText("获取验证码");
                btnSendCode.setEnabled(true);
            }
        }.start();
    }

    /**
     * 执行注册逻辑：前端校验 → 调用远程 API
     */
    private void doRegister() {
        String username = etUsername.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String code = etVerificationCode.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();

        // 前端校验
        if (TextUtils.isEmpty(username)) {
            Toast.makeText(this, "请输入用户名", Toast.LENGTH_SHORT).show();
            return;
        }
        if (username.length() < 3 || username.length() > 16) {
            Toast.makeText(this, "用户名需 3-16 个字符", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(email)) {
            Toast.makeText(this, "请输入邮箱", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!isEmail(email)) {
            Toast.makeText(this, "邮箱格式不正确", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(code)) {
            Toast.makeText(this, "请输入验证码", Toast.LENGTH_SHORT).show();
            return;
        }
        if (code.length() != 6) {
            Toast.makeText(this, "验证码应为6位数字", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(password)) {
            Toast.makeText(this, "请输入密码", Toast.LENGTH_SHORT).show();
            return;
        }
        if (password.length() < 6) {
            Toast.makeText(this, "密码至少 6 位", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!password.equals(confirmPassword)) {
            Toast.makeText(this, "两次密码不一致", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "正在注册...", Toast.LENGTH_SHORT).show();

        // 调用远程注册接口（带邮箱+验证码）
        RegisterRequest request = new RegisterRequest(username, password, email, code);
        apiService.register(request).enqueue(new Callback<ApiResponse>() {
            @Override
            public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                ApiResponse body = response.body();
                if (body != null && body.isSuccess()) {
                    Toast.makeText(RegisterActivity.this,
                            "注册成功！请登录", Toast.LENGTH_SHORT).show();
                    finish(); // 返回登录页
                } else {
                    String msg = (body != null) ? body.getMsg() : "注册失败";
                    Toast.makeText(RegisterActivity.this, msg, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse> call, Throwable t) {
                Toast.makeText(RegisterActivity.this,
                        "网络连接失败: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * 判断字符串是否是邮箱格式
     */
    private boolean isEmail(String input) {
        String emailPattern = "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$";
        return Pattern.matches(emailPattern, input);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}
