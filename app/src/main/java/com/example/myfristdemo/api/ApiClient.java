package com.example.myfristdemo.api;

import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.concurrent.TimeUnit;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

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
                    try {
                        // 信任所有证书（用于ngrok内网穿透的HTTPS）
                        TrustManager[] trustAllCerts = new TrustManager[]{
                            new X509TrustManager() {
                                @Override
                                public void checkClientTrusted(X509Certificate[] chain, String authType) throws CertificateException {}
                                @Override
                                public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {}
                                @Override
                                public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
                            }
                        };
                        SSLContext sslContext = SSLContext.getInstance("TLS");
                        sslContext.init(null, trustAllCerts, new java.security.SecureRandom());

                        OkHttpClient client = new OkHttpClient.Builder()
                                .sslSocketFactory(sslContext.getSocketFactory(), (X509TrustManager) trustAllCerts[0])
                                .hostnameVerifier((hostname, session) -> true)
                                .connectTimeout(15, TimeUnit.SECONDS)
                                .readTimeout(30, TimeUnit.SECONDS)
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
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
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
