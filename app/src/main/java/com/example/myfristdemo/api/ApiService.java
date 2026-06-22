package com.example.myfristdemo.api;

import com.example.myfristdemo.api.model.ApiResponse;
import com.example.myfristdemo.api.model.ChapterContentData;
import com.example.myfristdemo.api.model.CommentItem;
import com.example.myfristdemo.api.model.CommentListData;
import com.example.myfristdemo.api.model.CommentRequest;
import com.example.myfristdemo.api.model.FavoriteToggleData;
import com.example.myfristdemo.api.model.LoginRequest;
import com.example.myfristdemo.api.model.LoginResponse;
import com.example.myfristdemo.api.model.NovelListData;
import com.example.myfristdemo.api.model.NovelDetailData;
import com.example.myfristdemo.api.model.RegisterRequest;
import com.example.myfristdemo.api.model.SendCodeRequest;
import com.example.myfristdemo.api.model.ResetPasswordRequest;
import com.example.myfristdemo.api.model.UserInfo;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.QueryMap;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;

/**
 * RESTful API 接口定义
 * 与服务端 novel-server 的接口一一对应
 */
public interface ApiService {

    // ==================== 认证接口 ====================

    /** 发送邮箱验证码 POST /api/auth/send-email-code */
    @POST("auth/send-email-code")
    Call<ApiResponse<Void>> sendEmailCode(@Body SendCodeRequest request);

    /** 用户注册 POST /api/auth/register（需验证码） */
    @POST("auth/register")
    Call<ApiResponse> register(@Body RegisterRequest request);

    /** 用户登录 POST /api/auth/login */
    @POST("auth/login")
    Call<ApiResponse<LoginResponse>> login(@Body LoginRequest request);

    /** 获取当前用户信息 GET /api/auth/me（需token） */
    @GET("auth/me")
    Call<ApiResponse<UserInfo>> getCurrentUser();

    /** 上传头像 PUT /api/auth/avatar（需token, multipart） */
    @Multipart
    @PUT("auth/avatar")
    Call<ApiResponse> uploadAvatar(@Part MultipartBody.Part avatar);

    /** 重置密码 POST /api/auth/reset-password */
    @POST("auth/reset-password")
    Call<ApiResponse> resetPassword(@Body ResetPasswordRequest request);

    // ==================== 小说接口 ====================

    /** 小说列表 GET /api/novels?category=&keyword=&page=&limit= */
    @GET("novels")
    Call<ApiResponse<NovelListData>> getNovelList(@QueryMap Map<String, String> params);

    /** 小说详情 GET /api/novels/:id（含章节列表、收藏状态） */
    @GET("novels/{id}")
    Call<ApiResponse<NovelDetailData>> getNovelDetail(@Path("id") int novelId);

    /** 章节内容 GET /api/novels/:novelId/chapters/:chapterId */
    @GET("novels/{novelId}/chapters/{chapterId}")
    Call<ApiResponse<ChapterContentData>> getChapterContent(
            @Path("novelId") int novelId,
            @Path("chapterId") int chapterId);

    /** 收藏/取消收藏 POST /api/novels/:id/favorite（需token） */
    @POST("novels/{id}/favorite")
    Call<ApiResponse<FavoriteToggleData>> toggleFavorite(@Path("id") int novelId);

    /** 用户收藏列表 GET /api/user/favorites（需token） */
    @GET("user/favorites")
    Call<ApiResponse<List<UserInfo>>> getUserFavorites();

    // ==================== 评论接口 ====================

    /** 获取评论列表 GET /api/comments?poem_title=xxx&page=&limit=（无需token） */
    @GET("comments")
    Call<ApiResponse<CommentListData>> getCommentList(@QueryMap Map<String, String> params);

    /** 发表评论 POST /api/comments（需token） */
    @POST("comments")
    Call<ApiResponse<CommentItem>> createComment(@Body CommentRequest request);

    /** 点赞/取消点赞评论 POST /api/comments/:id/like（需token） */
    @POST("comments/{id}/like")
    Call<ApiResponse> toggleLikeComment(@Path("id") int commentId);

    // ==================== 健康检查 ====================

    /** 健康检查 GET /api/health */
    @GET("health")
    Call<ApiResponse<Map<String, Object>>> healthCheck();
}
