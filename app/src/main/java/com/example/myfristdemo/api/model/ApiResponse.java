package com.example.myfristdemo.api.model;

/**
 * 通用 API 响应包装体
 * 服务端所有接口统一返回格式: { code, msg, data }
 *
 * @param <T> data 字段的实际类型
 */
public class ApiResponse<T> {
    private int code;
    private String msg;
    private T data;

    public int getCode() { return code; }
    public void setCode(int code) { this.code = code; }

    public String getMsg() { return msg; }
    public void setMsg(String msg) { this.msg = msg; }

    public T getData() { return data; }
    public void setData(T data) { this.data = data; }

    /** 判断请求是否成功 */
    public boolean isSuccess() {
        return code == 200;
    }
}
