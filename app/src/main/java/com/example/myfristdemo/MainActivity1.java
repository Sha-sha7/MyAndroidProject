package com.example.myfristdemo;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.myfristdemo.R;
import com.example.myfristdemo.api.ApiClient;
import com.example.myfristdemo.api.ApiService;
import com.example.myfristdemo.api.TokenManager;
import com.example.myfristdemo.api.model.ApiResponse;
import com.example.myfristdemo.api.model.LoginRequest;
import com.example.myfristdemo.api.model.LoginResponse;
import com.example.myfristdemo.api.model.ResetPasswordRequest;
import com.example.myfristdemo.api.model.SendCodeRequest;

import java.util.regex.Pattern;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity1 extends AppCompatActivity {

    private EditText etUsername;
    private EditText etPassword;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main1);

        // 如果已经登录（Token 存在），直接跳转主页
        if (TokenManager.isLoggedIn()) {
            goHome(TokenManager.getUsername());
            return;
        }

        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        apiService = ApiClient.getApiService();

        // 登录按钮 — 远程 API 验证
        findViewById(R.id.btnLogin).setOnClickListener(v -> doLogin());

        // 注册按钮 — 跳转注册页
        findViewById(R.id.btnRegister).setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity1.this, RegisterActivity.class);
            startActivity(intent);
        });

        // 没有账号？去注册
        findViewById(R.id.tvGoRegister).setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity1.this, RegisterActivity.class);
            startActivity(intent);
        });

        // 忘记密码？
        findViewById(R.id.tvForgotPassword).setOnClickListener(v -> showForgotPasswordDialog());
    }

    /**
     * 显示忘记密码弹窗：邮箱 + 验证码 + 新密码 → 重置
     */
    private void showForgotPasswordDialog() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int dp16 = (int) (16 * getResources().getDisplayMetrics().density);
        int dp12 = (int) (12 * getResources().getDisplayMetrics().density);
        layout.setPadding(dp16, dp12, dp16, 0);

        int etHeight = (int)(48 * getResources().getDisplayMetrics().density);

        EditText etEmail = new EditText(this);
        etEmail.setHint("请输入注册邮箱");
        etEmail.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        etEmail.setTextSize(15);
        LinearLayout.LayoutParams emailParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, etHeight);
        emailParams.setMargins(0, 0, 0, 0);
        etEmail.setLayoutParams(emailParams);
        layout.addView(etEmail);

        // 验证码行：输入框 + 获取按钮
        LinearLayout codeRow = new LinearLayout(this);
        codeRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams codeRowParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        codeRowParams.topMargin = (int)(10 * getResources().getDisplayMetrics().density);
        codeRow.setLayoutParams(codeRowParams);

        EditText etCode = new EditText(this);
        etCode.setHint("6位验证码");
        etCode.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        etCode.setTextSize(14);
        LinearLayout.LayoutParams codeParams = new LinearLayout.LayoutParams(0, etHeight, 1f);
        etCode.setLayoutParams(codeParams);

        Button btnSendResetCode = new Button(this);
        btnSendResetCode.setText("获取验证码");
        btnSendResetCode.setTextSize(12);
        btnSendResetCode.setAllCaps(false);
        btnSendResetCode.setBackgroundColor(getResources().getColor(android.R.color.holo_blue_light));
        btnSendResetCode.setTextColor(getResources().getColorStateList(android.R.color.white));
        int btnWidth = (int)(110 * getResources().getDisplayMetrics().density);
        LinearLayout.LayoutParams sendParams = new LinearLayout.LayoutParams(btnWidth, etHeight);
        sendParams.setMarginStart((int)(8 * getResources().getDisplayMetrics().density));
        btnSendResetCode.setLayoutParams(sendParams);
        codeRow.addView(etCode);
        codeRow.addView(btnSendResetCode);
        layout.addView(codeRow);

        EditText etNewPwd = new EditText(this);
        etNewPwd.setHint("新密码（≥6位）");
        etNewPwd.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        etNewPwd.setTextSize(15);
        LinearLayout.LayoutParams pwdParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, etHeight);
        pwdParams.topMargin = (int)(10 * getResources().getDisplayMetrics().density);
        etNewPwd.setLayoutParams(pwdParams);
        layout.addView(etNewPwd);

        EditText etConfirmPwd = new EditText(this);
        etConfirmPwd.setHint("确认新密码");
        etConfirmPwd.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        etConfirmPwd.setTextSize(15);
        LinearLayout.LayoutParams confirmParams = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, etHeight);
        confirmParams.topMargin = (int)(10 * getResources().getDisplayMetrics().density);
        etConfirmPwd.setLayoutParams(confirmParams);
        layout.addView(etConfirmPwd);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("重置密码")
                .setView(layout)
                .setPositiveButton("确认重置", null)
                .setNegativeButton("取消", null)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            Button positiveBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            CountDownTimer[] timerHolder = {null};

            positiveBtn.setOnClickListener(btn -> {
                String email = etEmail.getText().toString().trim();
                String code = etCode.getText().toString().trim();
                String newPwd = etNewPwd.getText().toString().trim();
                String confirmPwd = etConfirmPwd.getText().toString().trim();

                if (TextUtils.isEmpty(email)) { Toast.makeText(this, "请输入邮箱", Toast.LENGTH_SHORT).show(); return; }
                if (!isEmail(email)) { Toast.makeText(this, "邮箱格式不正确", Toast.LENGTH_SHORT).show(); return; }
                if (TextUtils.isEmpty(code) || code.length() != 6) { Toast.makeText(this, "请输入6位验证码", Toast.LENGTH_SHORT).show(); return; }
                if (TextUtils.isEmpty(newPwd) || newPwd.length() < 6) { Toast.makeText(this, "新密码至少6位", Toast.LENGTH_SHORT).show(); return; }
                if (!newPwd.equals(confirmPwd)) { Toast.makeText(this, "两次密码不一致", Toast.LENGTH_SHORT).show(); return; }

                Toast.makeText(this, "正在重置密码...", Toast.LENGTH_SHORT).show();
                apiService.resetPassword(new ResetPasswordRequest(email, code, newPwd))
                        .enqueue(new Callback<ApiResponse>() {
                            @Override
                            public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                                ApiResponse body = response.body();
                                if (body != null && body.isSuccess()) {
                                    Toast.makeText(MainActivity1.this, "重置成功，请登录", Toast.LENGTH_SHORT).show();
                                    dialog.dismiss();
                                } else {
                                    String msg = body != null ? body.getMsg() : "重置失败";
                                    Toast.makeText(MainActivity1.this, msg, Toast.LENGTH_SHORT).show();
                                }
                            }
                            @Override
                            public void onFailure(Call<ApiResponse> call, Throwable t) {
                                Toast.makeText(MainActivity1.this, "网络错误: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        });
            });

            // 获取验证码按钮
            btnSendResetCode.setOnClickListener(v -> {
                String email = etEmail.getText().toString().trim();
                if (TextUtils.isEmpty(email)) { Toast.makeText(this, "请先输入邮箱", Toast.LENGTH_SHORT).show(); return; }
                if (!isEmail(email)) { Toast.makeText(this, "邮箱格式不正确", Toast.LENGTH_SHORT).show(); return; }

                apiService.sendEmailCode(new SendCodeRequest(email)).enqueue(new Callback<ApiResponse<Void>>() {
                    @Override
                    public void onResponse(Call<ApiResponse<Void>> call, Response<ApiResponse<Void>> response) {
                        ApiResponse<Void> body = response.body();
                        if (body != null && body.isSuccess()) {
                            Toast.makeText(MainActivity1.this, "验证码已发送到 " + email, Toast.LENGTH_LONG).show();
                            startCountDownForButton(btnSendResetCode, timerHolder);
                        } else {
                            String msg = body != null ? body.getMsg() : "发送失败";
                            Toast.makeText(MainActivity1.this, msg, Toast.LENGTH_SHORT).show();
                        }
                    }
                    @Override
                    public void onFailure(Call<ApiResponse<Void>> call, Throwable t) {
                        Toast.makeText(MainActivity1.this, "网络错误: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            });
        });

        dialog.show();
    }

    /** 倒计时辅助方法 */
    private void startCountDownForButton(Button btn, CountDownTimer[] holder) {
        if (holder[0] != null) holder[0].cancel();
        holder[0] = new CountDownTimer(60 * 1000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                int sec = (int)(millisUntilFinished / 1000);
                btn.setText(sec + "s");
                btn.setEnabled(false);
            }
            @Override
            public void onFinish() {
                btn.setText("获取验证码");
                btn.setEnabled(true);
            }
        }.start();
    }

    /**
     * 执行登录逻辑：调用远程 POST /api/auth/login
     */
    private void doLogin() {
        String account = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(account)) {
            Toast.makeText(this, "请输入用户名或邮箱", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(password)) {
            Toast.makeText(this, "请输入密码", Toast.LENGTH_SHORT).show();
            return;
        }

        // 显示加载提示
        Toast.makeText(this, "正在登录...", Toast.LENGTH_SHORT).show();

        // 调用远程登录接口
        LoginRequest request = new LoginRequest(account, password);
        apiService.login(request).enqueue(new Callback<ApiResponse<LoginResponse>>() {
            @Override
            public void onResponse(Call<ApiResponse<LoginResponse>> call,
                                   Response<ApiResponse<LoginResponse>> response) {
                ApiResponse<LoginResponse> body = response.body();
                if (body != null && body.isSuccess()) {
                    // 登录成功 — 保存 Token + 用户信息
                    LoginResponse data = body.getData();
                    LoginResponse.User user = data.getUser();
                    TokenManager.saveToken(
                            data.getToken(),
                            user.getUsername() != null ? user.getUsername() : account,
                            user.getId()
                    );
                    Toast.makeText(MainActivity1.this,
                            "登录成功，欢迎 " + user.getUsername(), Toast.LENGTH_SHORT).show();
                    goHome(user.getUsername());
                } else {
                    // 服务端返回的业务错误
                    String msg = (body != null) ? body.getMsg() : "登录失败";
                    Toast.makeText(MainActivity1.this, msg, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse<LoginResponse>> call, Throwable t) {
                // 网络错误 / 无法连接服务器
                Toast.makeText(MainActivity1.this,
                        "网络连接失败: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    /**
     * 跳转到主页
     */

    /** 判断是否为邮箱格式 */
    private boolean isEmail(String input) {
        return Pattern.matches("^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,7}$", input);
    }
    private void goHome(String username) {
        Intent intent = new Intent(this, MainNavActivity.class);
        intent.putExtra("username", username != null ? username : "");
        startActivity(intent);
        finish();
    }
}
