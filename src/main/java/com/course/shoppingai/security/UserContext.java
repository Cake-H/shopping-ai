package com.course.shoppingai.security;

import com.course.shoppingai.entity.SysUser;

public class UserContext {
    private static final ThreadLocal<SysUser> HOLDER = new ThreadLocal<>();

    private UserContext() {}

    public static void set(SysUser user) {
        HOLDER.set(user);
    }

    public static SysUser get() {
        return HOLDER.get();
    }

    public static void clear() {
        HOLDER.remove();
    }

    public static boolean isAdmin() {
        SysUser user = get();
        return user != null && user.isAdmin();
    }
}
