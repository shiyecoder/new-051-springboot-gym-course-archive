package com.gym.fit.common;

import java.io.Serializable;

/**
 * 登录态（从 JWT 解析）。
 *
 * 令牌只放身份必要的 id / 账号 / 姓名 / 角色，业务数据每次从库里取，
 * 避免令牌有效期内数据陈旧。
 */
public class LoginUser implements Serializable {
    private Long id;
    private String username;
    private String realName;
    /** manager 店长 / coach 私教 / member 会员 */
    private String roleCode;

    public LoginUser() {}

    public LoginUser(Long id, String username, String realName, String roleCode) {
        this.id = id;
        this.username = username;
        this.realName = realName;
        this.roleCode = roleCode;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getRealName() { return realName; }
    public String getRoleCode() { return roleCode; }
}
