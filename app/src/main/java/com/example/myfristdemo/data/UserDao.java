package com.example.myfristdemo.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.myfristdemo.model.User;

/**
 * 用户数据访问对象 - 操作 users 表
 */
@Dao
public interface UserDao {

    /**
     * 插入新用户
     */
    @Insert
    long insert(User user);

    /**
     * 根据用户名查询用户
     */
    @Query("SELECT * FROM users WHERE username = :username LIMIT 1")
    User findByUsername(String username);

    /**
     * 根据用户名和密码验证登录
     */
    @Query("SELECT * FROM users WHERE username = :username AND password = :password LIMIT 1")
    User checkLogin(String username, String password);

    /**
     * 根据邮箱查询用户
     */
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    User findByEmail(String email);

    /**
     * 根据邮箱和密码验证登录
     */
    @Query("SELECT * FROM users WHERE email = :email AND password = :password LIMIT 1")
    User checkLoginByEmail(String email, String password);

    /**
     * 检查邮箱是否已存在
     */
    @Query("SELECT COUNT(*) FROM users WHERE email = :email")
    int isEmailExists(String email);

    /**
     * 检查用户名是否已存在
     */
    @Query("SELECT COUNT(*) FROM users WHERE username = :username")
    int isUsernameExists(String username);

    /**
     * 获取用户总数
     */
    @Query("SELECT COUNT(*) FROM users")
    int getCount();

    /**
     * 更新用户头像路径
     */
    @Query("UPDATE users SET avatarPath = :avatarPath WHERE username = :username")
    void updateAvatarPath(String username, String avatarPath);
}
