package com.studenteval.security;

import com.studenteval.common.enums.RoleCode;

public record AuthenticatedUser(
        Long userId,
        String username,
        String nickname,
        RoleCode role,
        Long studentId
) {
    public boolean isAdmin() {
        return role == RoleCode.ADMIN;
    }

    public boolean isTeacher() {
        return role == RoleCode.TEACHER;
    }

    public boolean isCommittee() {
        return role == RoleCode.COMMITTEE;
    }

    public boolean isStudent() {
        return role == RoleCode.STUDENT;
    }
}
