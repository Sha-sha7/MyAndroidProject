package com.example.myfristdemo.fragment;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;

import com.example.myfristdemo.ProfileActivity;
import com.example.myfristdemo.SecurityActivity;
import com.example.myfristdemo.SettingsActivity;
import com.example.myfristdemo.R;
import com.example.myfristdemo.FavoritesActivity;
import com.example.myfristdemo.MainActivity1;
import com.example.myfristdemo.api.ApiClient;
import com.example.myfristdemo.api.ApiService;
import com.example.myfristdemo.api.TokenManager;
import com.example.myfristdemo.api.model.ApiResponse;
import com.example.myfristdemo.api.model.UserInfo;
import com.example.myfristdemo.data.AppDatabase;
import com.example.myfristdemo.model.User;
import com.google.android.material.navigation.NavigationView;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;import com.yalantis.ucrop.UCrop;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * 我的 Tab - 个人中心页面
 * 从服务器加载用户信息，展示收藏/阅读统计，支持头像更换
 */
public class MineFragment extends Fragment implements NavigationView.OnNavigationItemSelectedListener {

    private static final int REQUEST_CODE_CAMERA = 100;
    private static final int REQUEST_CODE_GALLERY = 101;

    /** 拍照临时文件 */
    private File cameraTempFile;
    /** 裁剪输出文件 */
    private File cropOutputFile;
    /** 当前登录用户名 */
    private String currentUsername;
    /** API 服务 */
    private ApiService apiService;
    /** 抽屉布局 */
    private DrawerLayout drawerLayout;
    /** 抽屉导航视图 */
    private NavigationView navView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_mine, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        apiService = ApiClient.getApiService();

        // 接收用户信息（兜底显示，优先用API数据）
        if (getArguments() != null) {
            currentUsername = getArguments().getString("username", "用户");
        } else {
            currentUsername = TokenManager.getUsername();
            if (currentUsername == null || currentUsername.isEmpty()) {
                currentUsername = "用户";
            }
        }

        // 加载用户信息和统计数据（从服务器）
        loadUserInfoFromServer();

        // 加载本地头像
        loadAvatar(view);

        // 退出登录按钮
        view.findViewById(R.id.btnLogout).setOnClickListener(v -> showLogoutConfirm());

        // 收藏管理入口
        view.findViewById(R.id.itemManageFavorites).setOnClickListener(v -> {
            if (getActivity() != null) {
                Intent intent = new Intent(getActivity(), FavoritesActivity.class);
                startActivity(intent);
            }
        });

        // 阅读历史入口 → 跳转到小说列表页（后续可做独立页面）
        view.findViewById(R.id.itemReadingHistory).setOnClickListener(v -> {
            Toast.makeText(getContext(), "阅读历史功能开发中...", Toast.LENGTH_SHORT).show();
        });

        // 设置入口
        view.findViewById(R.id.itemSettings).setOnClickListener(v -> {
            showSettingsDialog();
        });

        // 头像点击 → 弹出选择框
        view.findViewById(R.id.ivUserAvatar).setOnClickListener(v -> showAvatarPicker());

        // 汉堡菜单按钮 → 打开抽屉
        view.findViewById(R.id.ivDrawerMenu).setOnClickListener(v -> {
            if (drawerLayout != null) {
                drawerLayout.openDrawer(GravityCompat.START);
            }
        });

        // 初始化侧边抽屉（仅在我的页面显示）
        initDrawer(view);
    }

    // ==================== 服务器数据加载 ====================

    /**
     * 从服务器获取当前用户信息和统计数据
     */
    private void loadUserInfoFromServer() {
        // 1. 获取用户基本信息
        apiService.getCurrentUser().enqueue(new retrofit2.Callback<ApiResponse<UserInfo>>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse<UserInfo>> call,
                                   retrofit2.Response<ApiResponse<UserInfo>> response) {
                ApiResponse<UserInfo> body = response.body();
                if (body != null && body.isSuccess() && body.getData() != null) {
                    renderUserInfo(body.getData());
                }
            }

            @Override
            public void onFailure(retrofit2.Call<ApiResponse<UserInfo>> call, Throwable t) {
                // 网络错误时使用本地缓存的用户名
                View view = getView();
                if (view != null) {
                    TextView tvUsername = view.findViewById(R.id.tvMineUsername);
                    tvUsername.setText(currentUsername);
                    TextView tvGreeting = view.findViewById(R.id.tvMineGreeting);
                    tvGreeting.setText("你好, " + currentUsername);
                }
            }
        });

        // 2. 获取收藏数量（用于菜单角标和统计卡片）
        apiService.getUserFavorites().enqueue(new retrofit2.Callback<ApiResponse<List<UserInfo>>>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse<List<UserInfo>>> call,
                                   retrofit2.Response<ApiResponse<List<UserInfo>>> response) {
                ApiResponse<List<UserInfo>> body = response.body();
                if (body != null && body.isSuccess() && body.getData() != null) {
                    int favCount = body.getData().size();
                    updateFavoriteCount(favCount);
                }
            }

            @Override
            public void onFailure(retrofit2.Call<ApiResponse<List<UserInfo>>> call, Throwable t) {
                // 静默失败
            }
        });

        // 3. 获取小说总数
        java.util.Map<String, String> params = new java.util.HashMap<>();
        params.put("limit", "1");
        apiService.getNovelList(params).enqueue(new retrofit2.Callback<ApiResponse<com.example.myfristdemo.api.model.NovelListData>>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse<com.example.myfristdemo.api.model.NovelListData>> call,
                                   retrofit2.Response<ApiResponse<com.example.myfristdemo.api.model.NovelListData>> response) {
                ApiResponse<com.example.myfristdemo.api.model.NovelListData> body = response.body();
                if (body != null && body.isSuccess() && body.getData() != null
                        && body.getData().getPagination() != null) {
                    int total = body.getData().getPagination().getTotal();
                    View view = getView();
                    if (view != null) {
                        TextView tvTotalCount = view.findViewById(R.id.tvTotalCount);
                        tvTotalCount.setText(total + "");
                    }
                }
            }

            @Override
            public void onFailure(retrofit2.Call<ApiResponse<com.example.myfristdemo.api.model.NovelListData>> call, Throwable t) {
                // 静默失败
            }
        });
    }

    /**
     * 渲染用户信息到UI
     */
    private void renderUserInfo(UserInfo info) {
        View view = getView();
        if (view == null) return;

        // 用户名 / 昵称
        String displayName = info.getNickname() != null && !info.getNickname().isEmpty()
                ? info.getNickname() : info.getUsername();
        currentUsername = info.getUsername();

        TextView tvUsername = view.findViewById(R.id.tvMineUsername);
        tvUsername.setText(displayName);

        TextView tvGreeting = view.findViewById(R.id.tvMineGreeting);
        tvGreeting.setText("你好, " + displayName);

        // 头像：优先从服务器返回的URL加载
        String avatarUrl = info.getAvatar();
        if (avatarUrl != null && !avatarUrl.isEmpty()) {
            loadAvatarFromUrl(avatarUrl);
        }

        // 邮箱
        TextView tvEmail = view.findViewById(R.id.tvMineEmail);
        String email = info.getEmail(); // UserInfo 可能有 email 字段，后端返回时检查
        if (email != null && !email.isEmpty()) {
            tvEmail.setText(email);
        } else {
            tvEmail.setText("未绑定");
        }

        // 注册时间
        TextView tvJoinDate = view.findViewById(R.id.tvMineJoinDate);
        String createdAt = info.getCreated_at();
        if (createdAt != null && !createdAt.isEmpty()) {
            try {
                // 格式化日期：2025-01-15 12:30:00 → 2025年01月15日
                String formatted = formatDate(createdAt);
                tvJoinDate.setText(formatted);

                // 计算阅读天数（注册至今的天数）
                long days = calculateDaysSince(createdAt);
                TextView tvReadingDays = view.findViewById(R.id.tvReadingDays);
                tvReadingDays.setText(days + "");
            } catch (Exception e) {
                tvJoinDate.setText(createdAt);
            }
        }
    }

    /**
     * 更新收藏数量显示
     */
    private void updateFavoriteCount(int count) {
        View view = getView();
        if (view == null) return;

        // 统计卡片中的数字
        TextView tvFavoriteCount = view.findViewById(R.id.tvFavoriteCount);
        tvFavoriteCount.setText(count + "");

        // 菜单项右侧角标
        TextView tvBadge = view.findViewById(R.id.tvFavoriteBadge);
        if (count > 0) {
            tvBadge.setText(count + "本");
            tvBadge.setVisibility(View.VISIBLE);
        } else {
            tvBadge.setVisibility(View.GONE);
        }
    }

    // ==================== 头像相关方法 ====================

    /**
     * 显示底部弹窗：拍照 / 从相册选择
     */
    private void showAvatarPicker() {
        String[] items = {"拍照", "从相册选择"};
        new android.app.AlertDialog.Builder(requireContext())
                .setTitle("更换头像")
                .setItems(items, (dialog, which) -> {
                    if (which == 0) {
                        openCamera();
                    } else {
                        openGallery();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /**
     * 打开相机拍照
     */
    private void openCamera() {
        if (ContextCompat.checkSelfPermission(requireContext(), android.Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            cameraPermission.launch(android.Manifest.permission.CAMERA);
            return;
        }
        doOpenCamera();
    }

    /** 相机权限请求回调 */
    private final ActivityResultLauncher<String> cameraPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    doOpenCamera();
                } else {
                    Toast.makeText(getContext(), "需要相机权限才能拍照", Toast.LENGTH_SHORT).show();
                }
            });

    /**
     * 实际执行打开相机
     */
    private void doOpenCamera() {
        try {
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            String imageFileName = "JPEG_" + timeStamp + "_";
            File storageDir = requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            cameraTempFile = File.createTempFile(imageFileName, ".jpg", storageDir);

            Uri photoUri = FileProvider.getUriForFile(
                    requireContext(),
                    requireContext().getPackageName() + ".fileprovider",
                    cameraTempFile
            );

            Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(intent, REQUEST_CODE_CAMERA);
        } catch (IOException e) {
            Toast.makeText(getContext(), "无法创建图片文件", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 打开相册选图
     */
    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivityForResult(intent, REQUEST_CODE_GALLERY);
    }

    /**
     * 启动 ucrop 裁剪（1:1 正方形）
     */
    private void startCrop(Uri sourceUri) {
        try {
            File avatarDir = new File(requireContext().getFilesDir(), "avatar");
            if (!avatarDir.exists()) avatarDir.mkdirs();

            String fileName = currentUsername + "_avatar_" + System.currentTimeMillis() + ".jpg";
            cropOutputFile = new File(avatarDir, fileName);
            Uri destinationUri = Uri.fromFile(cropOutputFile);

            Uri cropSourceUri = sourceUri;
            if ("content".equals(sourceUri.getScheme())) {
                cropSourceUri = copyContentUriToLocalFile(sourceUri);
                if (cropSourceUri == null) {
                    Toast.makeText(getContext(), "无法读取所选图片", Toast.LENGTH_SHORT).show();
                    return;
                }
            }

            UCrop.Options options = new UCrop.Options();
            options.setCircleDimmedLayer(false);
            options.setShowCropGrid(true);
            options.setMaxBitmapSize(512);

            UCrop.of(cropSourceUri, destinationUri)
                    .withAspectRatio(1, 1)
                    .withMaxResultSize(512, 512)
                    .withOptions(options)
                    .start(requireContext(), this);
        } catch (Exception e) {
            Toast.makeText(getContext(), "启动裁剪失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 将 content:// URI 复制到本地临时文件
     */
    private Uri copyContentUriToLocalFile(Uri contentUri) {
        try {
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
            File tempDir = new File(requireContext().getCacheDir(), "gallery_temp");
            if (!tempDir.exists()) tempDir.mkdirs();

            File tempFile = new File(tempDir, "gallery_" + timeStamp + ".jpg");

            java.io.InputStream is = requireContext().getContentResolver().openInputStream(contentUri);
            java.io.FileOutputStream fos = new java.io.FileOutputStream(tempFile);
            byte[] buffer = new byte[4096];
            int len;
            while ((len = is.read(buffer)) != -1) {
                fos.write(buffer, 0, len);
            }
            fos.flush();
            fos.close();
            is.close();

            return Uri.fromFile(tempFile);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Activity 结果回调（相机/相册/裁剪）
     */
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode != Activity.RESULT_OK) return;

        if (requestCode == REQUEST_CODE_CAMERA && cameraTempFile != null && cameraTempFile.exists()) {
            startCrop(Uri.fromFile(cameraTempFile));

        } else if (requestCode == REQUEST_CODE_GALLERY && data != null) {
            Uri selectedUri = data.getData();
            if (selectedUri != null) {
                startCrop(selectedUri);
            }
        } else if (requestCode == UCrop.REQUEST_CROP && cropOutputFile != null && cropOutputFile.exists()) {
            uploadAvatarToServer(cropOutputFile);
        }

        if (resultCode == UCrop.RESULT_ERROR && data != null) {
            Throwable error = UCrop.getError(data);
            if (error != null) {
                Toast.makeText(getContext(), "裁剪失败: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    /**
     * 压缩图片并上传到后端
     */
    private void uploadAvatarToServer(File sourceFile) {
        try {
            // 1. 先压缩到合适大小
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 2;
            Bitmap bitmap = BitmapFactory.decodeStream(new FileInputStream(sourceFile), null, options);

            if (bitmap == null) {
                Toast.makeText(getContext(), "图片解码失败", Toast.LENGTH_SHORT).show();
                return;
            }

            Bitmap resized = bitmap;
            if (bitmap.getWidth() > 512 || bitmap.getHeight() > 512) {
                resized = Bitmap.createScaledBitmap(bitmap, 512, 512, true);
            }

            File tempDir = new File(requireContext().getCacheDir(), "avatar_upload");
            if (!tempDir.exists()) tempDir.mkdirs();

            File uploadFile = new File(tempDir, "upload_avatar.jpg");
            FileOutputStream fos = new FileOutputStream(uploadFile);
            resized.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            fos.flush();
            fos.close();

            if (resized != bitmap) bitmap.recycle();
            resized.recycle();

            // 2. 构建 multipart 上传请求
            java.io.InputStream fis = new FileInputStream(uploadFile);
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int len;
            while ((len = fis.read(buffer)) != -1) {
                baos.write(buffer, 0, len);
            }
            baos.flush();
            fis.close();
            byte[] fileBytes = baos.toByteArray();
            RequestBody requestFile = RequestBody.create(MediaType.get("image/jpeg"), fileBytes);
            MultipartBody.Part body = MultipartBody.Part.createFormData("avatar", uploadFile.getName(), requestFile);

            apiService.uploadAvatar(body).enqueue(new retrofit2.Callback<ApiResponse>() {
                @Override
                public void onResponse(retrofit2.Call<ApiResponse> call,
                                       retrofit2.Response<ApiResponse> response) {
                    if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                        Toast.makeText(getContext(), "头像已更新", Toast.LENGTH_SHORT).show();
                        // 上传成功后，重新获取用户信息以获取新头像URL
                        loadUserInfoFromServer();
                    } else {
                        String msg = "上传失败";
                        if (response.body() != null) msg = response.body().getMsg();
                        Toast.makeText(getContext(), msg, Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(retrofit2.Call<ApiResponse> call, Throwable t) {
                    Toast.makeText(getContext(), "网络错误: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });

        } catch (IOException e) {
            Toast.makeText(getContext(), "处理头像失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * 从数据库/本地缓存加载头像（作为兜底）
     */
    private void loadAvatar(View rootView) {
        if (rootView == null || getContext() == null || currentUsername == null) return;

        ImageView ivAvatar = rootView.findViewById(R.id.ivUserAvatar);
        if (ivAvatar == null) return;

        // 优先尝试从服务器用户信息获取头像URL
        AppDatabase db = AppDatabase.getInstance(getContext());
        User user = db.userDao().findByUsername(currentUsername);

        if (user != null && user.getAvatarPath() != null) {
            String path = user.getAvatarPath();
            if (path.startsWith("http") || path.startsWith("/")) {
                loadAvatarFromUrl(path);
            } else {
                loadAvatarByPath(path);
            }
        }
    }

    /**
     * 从URL加载头像（使用 OkHttp 下载，支持相对路径和完整URL）
     */
    private void loadAvatarFromUrl(String urlOrPath) {
        View rootView = getView();
        if (rootView == null || urlOrPath == null || urlOrPath.isEmpty()) return;

        ImageView ivAvatar = rootView.findViewById(R.id.ivUserAvatar);
        if (ivAvatar == null) return;

        ivAvatar.setImageDrawable(null);
        ivAvatar.setImageBitmap(null);

        String fullUrl;
        if (urlOrPath.startsWith("/uploads/") || (!urlOrPath.startsWith("http") && !urlOrPath.startsWith("/"))) {
            fullUrl = ApiClient.getBaseUrl() + urlOrPath;
        } else if (urlOrPath.startsWith("/") && !urlOrPath.startsWith("//")) {
            // 绝对路径如 /uploads/avatars/...
            fullUrl = ApiClient.getBaseUrl() + urlOrPath;
        } else {
            fullUrl = urlOrPath;
        }

        new Thread(() -> {
            try {
                OkHttpClient client = new OkHttpClient.Builder()
                        .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
                        .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
                        .build();

                Request request = new Request.Builder().url(fullUrl).build();
                Response response = client.newCall(request).execute();

                if (response.isSuccessful() && response.body() != null) {
                    byte[] bytes = response.body().bytes();
                    BitmapFactory.Options opts = new BitmapFactory.Options();
                    opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
                    Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, opts);

                    if (bitmap != null && getActivity() != null && !getActivity().isFinishing()) {
                        final Bitmap finalBmp = bitmap;
                        getActivity().runOnUiThread(() -> {
                            View v = getView();
                            if (v != null) {
                                ImageView iv = v.findViewById(R.id.ivUserAvatar);
                                iv.setImageBitmap(finalBmp);
                                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                                iv.setPadding(0, 0, 0, 0);
                            }
                        });
                    }
                }
            } catch (Exception e) {
                // 加载失败时使用默认图标
                if (getActivity() != null && !getActivity().isFinishing()) {
                    getActivity().runOnUiThread(() -> {
                        View v = getView();
                        if (v != null) {
                            ImageView iv = v.findViewById(R.id.ivUserAvatar);
                            iv.setImageResource(android.R.drawable.ic_menu_myplaces);
                        }
                    });
                }
            }
        }).start();
    }

    /**
     * 根据直接路径加载并显示头像（不查DB，用于换头像后立即刷新）
     */
    private void loadAvatarByPath(String filePath) {
        View rootView = getView();
        if (rootView == null || getContext() == null || filePath == null) return;

        ImageView ivAvatar = rootView.findViewById(R.id.ivUserAvatar);
        if (ivAvatar == null) return;

        File avatarFile = new File(filePath);
        if (!avatarFile.exists()) return;

        // 强制清除旧图 + 刷新
        ivAvatar.setImageDrawable(null);
        ivAvatar.setImageBitmap(null);

        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap bitmap = BitmapFactory.decodeFile(avatarFile.getAbsolutePath(), opts);
        if (bitmap != null) {
            ivAvatar.setImageBitmap(bitmap);
            ivAvatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
            ivAvatar.setPadding(0, 0, 0, 0);
        }
    }

    // ==================== 对话框 & 工具方法 ====================

    /**
     * 显示退出确认对话框
     */
    private void showLogoutConfirm() {
        new android.app.AlertDialog.Builder(requireContext())
                .setTitle("确认退出")
                .setMessage("确定要退出登录吗？")
                .setPositiveButton("退出", (dialog, which) -> {
                    TokenManager.clearToken();

                    if (getActivity() != null) {
                        Intent intent = new Intent(getActivity(), MainActivity1.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        getActivity().finish();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    /**
     * 显示设置对话框
     */
    private void showSettingsDialog() {
        new android.app.AlertDialog.Builder(requireContext())
                .setTitle("设置")
                .setMessage("服务器地址: " + ApiClient.BASE_URL.replace("/api/", ""))
                .setPositiveButton("确定", null)
                .show();
    }

    /**
     * 格式化日期字符串
     */
    private String formatDate(String dateStr) {
        try {
            // 尝试解析多种格式
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            Date date = inputFormat.parse(dateStr);
            SimpleDateFormat outputFormat = new SimpleDateFormat("yyyy年MM月dd日", Locale.getDefault());
            return outputFormat.format(date);
        } catch (Exception e) {
            return dateStr;
        }
    }

    /**
     * 计算从注册日期到今天的天数
     */
    private long calculateDaysSince(String dateStr) {
        try {
            SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            Date regDate = format.parse(dateStr);
            long diffMs = System.currentTimeMillis() - regDate.getTime();
            return TimeUnit.MILLISECONDS.toDays(diffMs) + 1; // +1 包含当天
        } catch (Exception e) {
            return 0;
        }
    }

    // ==================== 侧边抽屉相关 ====================

    /**
     * 初始化侧边抽屉
     */
    private void initDrawer(View rootView) {
        drawerLayout = rootView.findViewById(R.id.drawerLayoutMine);
        navView = rootView.findViewById(R.id.navViewMine);

        if (drawerLayout == null || navView == null) return;

        // 禁用右滑手势，只能通过点击汉堡按钮打开
        drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED, GravityCompat.START);

        // 菜单点击事件
        navView.setNavigationItemSelectedListener(this);

        // 设置抽屉头部用户信息（已移除header，无需更新）
    }

    /**
     * 抽屉菜单项点击事件
     */
    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.nav_profile) {
            startActivity(new Intent(getActivity(), ProfileActivity.class));
        } else if (id == R.id.nav_security) {
            startActivity(new Intent(getActivity(), SecurityActivity.class));
        } else if (id == R.id.nav_settings) {
            startActivity(new Intent(getActivity(), SettingsActivity.class));
        } else if (id == R.id.nav_teen_mode) {
            showComingSoonDialog("青少年模式");
        } else if (id == R.id.nav_agreement) {
            showComingSoonDialog("用户服务协议");
        } else if (id == R.id.nav_privacy) {
            showComingSoonDialog("隐私政策");
        } else if (id == R.id.nav_check_update) {
            checkUpdate();
        } else if (id == R.id.nav_about) {
            showAboutDialog();
        }

        if (drawerLayout != null) {
            drawerLayout.closeDrawer(GravityCompat.START);
        }
        return true;
    }

    /**
     * "即将推出"提示弹窗
     */
    private void showComingSoonDialog(String featureName) {
        if (getContext() == null) return;
        new AlertDialog.Builder(getContext())
                .setTitle(featureName)
                .setMessage(featureName + "功能正在开发中，敬请期待！")
                .setPositiveButton("好的", null)
                .show();
    }

    /**
     * 检查更新
     */
    private void checkUpdate() {
        if (getContext() == null) return;
        new AlertDialog.Builder(getContext())
                .setTitle("检查更新")
                .setMessage("当前版本：1.0.0\n已是最新版本。")
                .setPositiveButton("确定", null)
                .show();
    }

    /**
     * 关于我们弹窗
     */
    private void showAboutDialog() {
        if (getContext() == null) return;
        new AlertDialog.Builder(getContext())
                .setTitle("关于我们")
                .setMessage("有趣阁 v1.0.0\n\n作者：莎莎\n联系邮箱：kaiku4118@qq.com\n\n一个轻小说阅读App，为您提供优质阅读体验。")
                .setPositiveButton("知道了", null)
                .show();
    }
}
