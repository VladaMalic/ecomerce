package com.example.ecomerce.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UserAuthorityTest {

    @Test
    void adminRoleBecomesSpringSecurityRoleAuthorityForDesignatedEmail() {
        User admin = new User();
        admin.setEmail("admin@impact.md");
        admin.setRole("ADMIN");

        assertEquals("ROLE_ADMIN", admin.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void adminRoleDoesNotGrantAdminAuthorityToAnotherEmail() {
        User user = new User();
        user.setEmail("someone@example.com");
        user.setRole("ADMIN");

        assertEquals("ROLE_USER", user.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void prefixedAdminRoleIsRestrictedByTheSameEmailRule() {
        User admin = new User();
        admin.setEmail("admin@impact.md");
        admin.setRole("ROLE_ADMIN");
        User other = new User();
        other.setEmail("other@example.com");
        other.setRole("ROLE_ADMIN");

        assertEquals("ROLE_ADMIN", admin.getAuthorities().iterator().next().getAuthority());
        assertEquals("ROLE_USER", other.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void ordinaryUserRoleIsNormalizedForHasRoleChecks() {
        User user = new User();
        user.setEmail("alice@example.com");
        user.setRole("user");

        assertEquals("ROLE_USER", user.getAuthorities().iterator().next().getAuthority());
    }
}
