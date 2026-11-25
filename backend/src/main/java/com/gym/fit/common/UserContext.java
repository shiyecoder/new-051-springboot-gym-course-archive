package com.gym.fit.common;

/**
 * 当前请求的登录用户上下文（ThreadLocal）。
 *
 * 角色口径与需求文档 1.3 一致：
 * manager 店长 / coach 私教 / member 会员
 */
public class UserContext {
    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    public static void set(LoginUser u) { HOLDER.set(u); }
    public static LoginUser get() { return HOLDER.get(); }
    public static Long id() { LoginUser u = HOLDER.get(); return u == null ? null : u.getId(); }
    public static String role() { LoginUser u = HOLDER.get(); return u == null ? null : u.getRoleCode(); }
    public static String name() { LoginUser u = HOLDER.get(); return u == null ? "" : u.getRealName(); }
    public static void clear() { HOLDER.remove(); }

    /** 角色校验，不匹配抛 403 */
    public static void requireRole(String... roles) {
        String r = role();
        for (String x : roles) {
            if (x.equals(r)) return;
        }
        throw new BizException(403, "无权访问该资源");
    }

    public static boolean isManager() { return "manager".equals(role()); }
    public static boolean isCoach() { return "coach".equals(role()); }
    public static boolean isMember() { return "member".equals(role()); }

    /** 后台两种角色（店长 / 私教）走管理端布局 */
    public static boolean isBackOffice() { return isManager() || isCoach(); }
}
