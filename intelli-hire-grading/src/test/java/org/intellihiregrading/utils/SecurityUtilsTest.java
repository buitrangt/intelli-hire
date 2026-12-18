package org.intellihiregrading.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityUtilsTest {

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "SUPER_ADMIN", "ROLE_ADMIN", "admin", "Super_Admin",
            "USER,ADMIN", "ADMIN,USER", "USER, SUPER_ADMIN", " USER , ADMIN "})
    void isAdmin_trueWhenAnyRoleIsAnAdministratorRole(String header) {
        assertTrue(SecurityUtils.isAdmin(header), header);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "USER", "ROLE_USER", "NOT_ADMIN", "ADMINISTRATOR", "SUPER_ADMINS", "USER,MODERATOR", ",", "ADMIN_USER"})
    void isAdmin_falseOtherwise(String header) {
        assertFalse(SecurityUtils.isAdmin(header), String.valueOf(header));
    }

    @Test
    void isAdmin_doesNotMatchPartOfARoleName() {
        assertFalse(SecurityUtils.isAdmin("PRE_ADMIN,USER"));
    }
}
