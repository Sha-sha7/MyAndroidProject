package com.example.myfristdemo.api;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Retrofit 客户端单例
 * 管理所有 HTTP 请求的基础配置
 */
public class ApiClient {

    // 服务器地址 - ngrok公网内网穿透
    public static final String BASE_URL = "https://sprint-hatless-flattery.ngrok-free.dev/api/";

    private static Retrofit retrofit = null;

    /**
     * 获取 Retrofit 实例（单例模式）
     */
    public static Retrofit getClient() {
        if (retrofit == null) {
            synchronized (ApiClient.class) {
                if (retrofit == null) {
                    OkHttpClient client = new OkHttpClient.Builder()
                            .addInterceptor(chain -> {
                                // 自动附加 JWT Token
                                String token = TokenManager.getToken();
                                if (token != null && !token.isEmpty()) {
                                    return chain.proceed(chain.request().newBuilder()
                                            .header("Authorization", "Bearer " + token)
                                            .build());
                                }
                                return chain.proceed(chain.request());
                            })
                            .build();

                    retrofit = new Retrofit.Builder()
                            .baseUrl(BASE_URL)
                            .client(client)
                            .addConverterFactory(GsonConverterFactory.create())
                            .build();
                }
            }
        }
        return retrofit;
    }

    /**
     * 获取基础URL（不含 /api/ 后缀，用于拼接静态资源路径）
     */
    public static String getBaseUrl() {
        return BASE_URL.replace("/api/", "");
    }

    /**
     * 获取 ApiService 接口实例
     */
    public static ApiService getApiService() {
        return getClient().create(ApiService.class);
    }
}
