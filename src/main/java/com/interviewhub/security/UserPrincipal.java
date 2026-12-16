package com.interviewhub.security;

import com.interviewhub.entity.Role;
import com.interviewhub.entity.User;

public record UserPrincipal(long id, String name, Role role, boolean admin) {
    public UserPrincipal(long id, String name, Role role) {
        this(id, name, role, false);
    }

    public static UserPrincipal from(User user) {
        return new UserPrincipal(user.getId(), user.getName(), user.getRole(), user.isAdmin());
    }
}
