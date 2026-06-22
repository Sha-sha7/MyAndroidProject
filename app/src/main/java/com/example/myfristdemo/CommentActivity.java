package com.example.myfristdemo;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.CircleCrop;
import com.example.myfristdemo.api.ApiClient;
import com.example.myfristdemo.api.TokenManager;
import com.example.myfristdemo.api.model.CommentItem;
import com.example.myfristdemo.api.model.CommentListData;
import com.example.myfristdemo.api.model.CommentRequest;
import com.example.myfristdemo.api.model.ApiResponse;
import com.example.myfristdemo.api.model.CommentUser;
import com.google.gson.Gson;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import io.socket.client.IO;
import io.socket.client.Socket;
import io.socket.emitter.Emitter;
import okhttp3.ResponseBody;

public class CommentActivity extends AppCompatActivity {

    private static final int PAGE_SIZE = 20;
    private String poemTitle;
    private String coverResName;

    // UI
    private TextView tvTitle, tvPoemName, tvCommentCount;
    private ImageView ivPoemCover;
    private RecyclerView rvComments;
    private ImageButton btnBack;
    private EditText etInput;
    private TextView btnSend;
    private SwipeRefreshLayout swipeRefresh;

    // 数据
    private List<CommentItem> commentList = new ArrayList<>();
    private CommentAdapter adapter;
    private int currentPage = 1;
    private boolean isLoadingMore = false;
    private boolean hasMore = true;

    // WebSocket
    private Socket mSocket;
    private boolean socketConnected = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_comment);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        poemTitle = getIntent().getStringExtra("poem_title");
        coverResName = getIntent().getStringExtra("cover_res_name");
        if (poemTitle == null) poemTitle = "";

        initViews();
        loadComments(true);
        initWebSocket();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        tvTitle = findViewById(R.id.tvTitle);
        tvPoemName = findViewById(R.id.tvPoemName);
        ivPoemCover = findViewById(R.id.ivPoemCover);
        tvCommentCount = findViewById(R.id.tvCommentCount);
        rvComments = findViewById(R.id.rvComments);
        swipeRefresh = findViewById(R.id.swipeRefresh);

        // 输入栏（已在XML中，直接查找）
        etInput = findViewById(R.id.etCommentInput);
        btnSend = findViewById(R.id.btnSendComment);

        btnBack.setOnClickListener(v -> finish());

        tvPoemName.setText(poemTitle);

        // 加载诗词封面
        if (coverResName != null && !coverResName.isEmpty()) {
            try {
                int resId = getResources().getIdentifier(coverResName, "drawable", getPackageName());
                Glide.with(this)
                        .load(resId > 0 ? resId : R.drawable.book_chinese_placeholder)
                        .transform(new CircleCrop())
                        .placeholder(R.drawable.book_chinese_placeholder)
                        .into(ivPoemCover);
            } catch (Exception ignored) {}
        }

        // 下拉刷新
        swipeRefresh.setColorSchemeColors(0x4CAF50);
        swipeRefresh.setOnRefreshListener(() -> loadComments(true));

        // 评论列表
        rvComments.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CommentAdapter(commentList, this::onLikeClick);
        rvComments.setAdapter(adapter);

        // 滚动到底部加载更多
        rvComments.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                if (dy > 0 && hasMore && !isLoadingMore) {
                    LinearLayoutManager lm = (LinearLayoutManager) recyclerView.getLayoutManager();
                    if (lm != null && lm.findLastVisibleItemPosition() >= adapter.getItemCount() - 3) {
                        loadComments(false);
                    }
                }
            }
        });

        // 输入栏事件绑定
        btnSend.setOnClickListener(v -> attemptSendComment());
        etInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                attemptSendComment();
                return true;
            }
            return false;
        });
        // 未登录时禁用输入
        if (!TokenManager.isLoggedIn()) {
            etInput.setEnabled(false);
            etInput.setHint("请先登录后评论...");
            btnSend.setEnabled(false);
            btnSend.setOnClickListener(v -> promptLogin());
        }
    }

    private void attemptSendComment() {
        String content = etInput.getText().toString().trim();
        if (content.isEmpty()) return;
        if (!TokenManager.isLoggedIn()) { promptLogin(); return; }

        sendComment(content);
    }

    private void sendComment(String content) {
        etInput.setText("");
        hideKeyboard();

        // 构建乐观更新的评论对象，立即显示
        CommentUser currentUser = new CommentUser();
        currentUser.setId(TokenManager.getUserId());
        currentUser.setUsername(TokenManager.getUsername());
        currentUser.setNickname(TokenManager.getUsername());
        currentUser.setAvatar("");

        CommentItem optimisticItem = new CommentItem();
        optimisticItem.setId(-1); // 临时ID
        optimisticItem.setUser(currentUser);
        optimisticItem.setContent(content);
        optimisticItem.setLikeCount(0);
        optimisticItem.setLiked(false);
        optimisticItem.setCreatedAt(new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US).format(new java.util.Date()));

        // 立即显示在列表顶部
        commentList.add(0, optimisticItem);
        adapter.notifyItemInserted(0);
        rvComments.scrollToPosition(0);
        updateCount();

        // 通过 REST API 持久化保存（可靠）
        CommentRequest request = new CommentRequest(poemTitle, content);
        ApiClient.getApiService().createComment(request).enqueue(new Callback<ApiResponse<CommentItem>>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse<CommentItem>> call, retrofit2.Response<ApiResponse<CommentItem>> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    // 用服务端返回的真实数据替换临时数据
                    CommentItem realComment = response.body().getData();
                    if (!commentList.isEmpty() && commentList.get(0).getId() == -1) {
                        commentList.set(0, realComment);
                        adapter.notifyItemChanged(0);
                    }
                } else {
                    // 失败时移除乐观插入的评论
                    if (!commentList.isEmpty() && commentList.get(0).getId() == -1) {
                        commentList.remove(0);
                        adapter.notifyItemRemoved(0);
                        updateCount();
                    }
                    showError("发送失败，请重试");
                }
            }
            @Override
            public void onFailure(retrofit2.Call<ApiResponse<CommentItem>> call, Throwable t) {
                // 网络错误，移除乐观插入的评论
                if (!commentList.isEmpty() && commentList.get(0).getId() == -1) {
                    commentList.remove(0);
                    adapter.notifyItemRemoved(0);
                    updateCount();
                }
                showError("网络错误：" + t.getMessage());
            }
        });

        // 同时通过 WebSocket 广播给房间内其他用户
        if (socketConnected && mSocket != null) {
            Map<String, Object> commentData = new HashMap<>();
            commentData.put("poem_title", poemTitle);
            commentData.put("content", content);
            commentData.put("user_id", TokenManager.getUserId());
            commentData.put("username", TokenManager.getUsername());
            commentData.put("nickname", TokenManager.getUsername());
            commentData.put("avatar", "");
            mSocket.emit("sendComment", commentData);
        }
    }

    private void loadComments(boolean isRefresh) {
        if (isLoadingMore) return;
        isLoadingMore = true;
        if (isRefresh) currentPage = 1;

        Map<String, String> params = new HashMap<>();
        params.put("poem_title", poemTitle);
        params.put("page", String.valueOf(currentPage));
        params.put("limit", String.valueOf(PAGE_SIZE));

        ApiClient.getApiService().getCommentList(params).enqueue(new Callback<ApiResponse<CommentListData>>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse<CommentListData>> call, retrofit2.Response<ApiResponse<CommentListData>> response) {
                isLoadingMore = false;
                swipeRefresh.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    CommentListData data = response.body().getData();
                    if (isRefresh) commentList.clear();
                    if (data.getList() != null) commentList.addAll(data.getList());
                    hasMore = commentList.size() < data.getTotal();
                    currentPage++;
                    adapter.notifyDataSetChanged();
                    updateCount();
                } else {
                    if (isRefresh) hasMore = false;
                }
            }
            @Override
            public void onFailure(retrofit2.Call<ApiResponse<CommentListData>> call, Throwable t) {
                isLoadingMore = false;
                swipeRefresh.setRefreshing(false);
                showError("加载评论失败");
            }
        });
    }

    private void onLikeClick(int position) {
        if (!TokenManager.isLoggedIn()) { promptLogin(); return; }

        CommentItem item = commentList.get(position);
        ApiClient.getApiService().toggleLikeComment(item.getId()).enqueue(new Callback<ApiResponse>() {
            @Override
            public void onResponse(retrofit2.Call<ApiResponse> call, retrofit2.Response<ApiResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    item.setLiked(!item.isLiked());
                    item.setLikeCount(item.isLiked() ? item.getLikeCount() + 1 : Math.max(0, item.getLikeCount() - 1));
                    adapter.notifyItemChanged(position);
                }
            }
            @Override
            public void onFailure(retrofit2.Call<ApiResponse> call, Throwable t) {
                showError("操作失败");
            }
        });
    }

    private void updateCount() {
        tvCommentCount.setText("评论(" + commentList.size() + ")");
        tvTitle.setText("评论 (" + commentList.size() + ")");
    }

    // ====== WebSocket ======
    private void initWebSocket() {
        try {
            String wsUrl = ApiClient.getBaseUrl().replace("https://", "wss://").replace("http://", "ws://");
            IO.Options opts = new IO.Options();
            opts.reconnection = true;
            opts.reconnectionAttempts = 3;
            opts.reconnectionDelay = 3000;
            opts.transports = new String[]{"websocket"};

            mSocket = IO.socket(wsUrl, opts);

            mSocket.on(Socket.EVENT_CONNECT, args -> {
                socketConnected = true;
                runOnUiThread(() -> {
                    mSocket.emit("joinPoemRoom", poemTitle);
                });
            });

            mSocket.on(Socket.EVENT_DISCONNECT, args -> socketConnected = false);

            // 收到新评论广播
            mSocket.on("newComment", args -> {
                if (args.length > 0) {
                    runOnUiThread(() -> {
                        try {
                            CommentItem newComment;
                            if (args[0] instanceof String) {
                                newComment = new Gson().fromJson((String) args[0], CommentItem.class);
                            } else {
                                String json = new Gson().toJson(args[0]);
                                newComment = new Gson().fromJson(json, CommentItem.class);
                            }
                            commentList.add(0, newComment);
                            adapter.notifyItemInserted(0);
                            rvComments.scrollToPosition(0);
                            updateCount();
                        } catch (Exception ignored) {}
                    });
                }
            });

            mSocket.connect();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void promptLogin() {
        new AlertDialog.Builder(this)
                .setTitle("需要登录")
                .setMessage("登录后即可参与评论交流~")
                .setPositiveButton("去登录", (dialog, which) -> {
                    Intent intent = new Intent(this, MainActivity1.class);
                    startActivityForResult(intent, 1001);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void showError(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private void hideKeyboard() {
        android.view.inputmethod.InputMethodManager imm =
                (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        View focus = getCurrentFocus();
        if (imm != null && focus != null) {
            imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 1001 && TokenManager.isLoggedIn()) {
            // 登录回来，恢复输入状态
            if (etInput != null) {
                etInput.setEnabled(true);
                etInput.setHint("说点什么吧...");
            }
            if (btnSend != null) {
                btnSend.setEnabled(true);
                btnSend.setOnClickListener(v -> attemptSendComment());
            }
            loadComments(true); // 刷新以显示点赞状态
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mSocket != null && !mSocket.connected()) {
            mSocket.connect();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mSocket != null) {
            mSocket.emit("leavePoemRoom", poemTitle);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mSocket != null) {
            mSocket.disconnect();
            mSocket.off();
            mSocket = null;
        }
    }

    // ====== Adapter ======
    private static class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.ViewHolder> {
        private final List<CommentItem> items;
        private final OnLikeClickListener likeListener;

        interface OnLikeClickListener { void onClick(int position); }

        CommentAdapter(List<CommentItem> items, OnLikeClickListener listener) {
            this.items = items;
            this.likeListener = listener;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = android.view.LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_comment, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int position) {
            CommentItem item = items.get(position);
            holder.tvNickname.setText(item.getUser().getDisplayName());
            holder.tvTime.setText(formatTime(item.getCreatedAt()));
            holder.tvContent.setText(item.getContent());

            // 点赞
            holder.tvLikeIcon.setText(item.isLiked() ? "❤️" : "👍");
            holder.tvLikeIcon.setTextColor(item.isLiked() ? Color.parseColor("#FF5555") : Color.WHITE);
            holder.tvLikeCount.setText(String.valueOf(item.getLikeCount()));

            holder.btnLikeRoot.setOnClickListener(v -> likeListener.onClick(position));

            // 头像
            if (item.getUser().getAvatar() != null && !item.getUser().getAvatar().isEmpty()) {
                Glide.with(holder.itemView.getContext())
                        .load(ApiClient.getBaseUrl() + "/" + item.getUser().getAvatar())
                        .transform(new CircleCrop())
                        .placeholder(R.drawable.book_chinese_placeholder)
                        .error(R.drawable.book_chinese_placeholder)
                        .into(holder.ivAvatar);
            }
        }

        private String formatTime(String isoTime) {
            try {
                long ts = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US)
                        .parse(isoTime).getTime();
                long now = System.currentTimeMillis();
                long diff = now - ts;
                if (diff < 60000L) return "刚刚";
                if (diff < 3600000L) return diff / 60000L + "分钟前";
                if (diff < 86400000L) return diff / 3600000L + "小时前";
                return diff / 86400000L + "天前";
            } catch (Exception e) {
                return isoTime.substring(0, 10);
            }
        }

        @Override
        public int getItemCount() { return items.size(); }

        static class ViewHolder extends RecyclerView.ViewHolder {
            ImageView ivAvatar;
            TextView tvNickname, tvUserTag, tvTime, tvContent, tvLikeIcon, tvLikeCount;
            LinearLayout btnLikeRoot;

            ViewHolder(View itemView) {
                super(itemView);
                ivAvatar = itemView.findViewById(R.id.ivUserAvatar);
                tvNickname = itemView.findViewById(R.id.tvNickname);
                tvUserTag = itemView.findViewById(R.id.tvUserTag);
                tvTime = itemView.findViewById(R.id.tvTime);
                tvContent = itemView.findViewById(R.id.tvCommentContent);
                tvLikeIcon = itemView.findViewById(R.id.tvLikeIcon);
                tvLikeCount = itemView.findViewById(R.id.tvLikeCount);
                btnLikeRoot = itemView.findViewById(R.id.btnLike);
            }
        }
    }
}
