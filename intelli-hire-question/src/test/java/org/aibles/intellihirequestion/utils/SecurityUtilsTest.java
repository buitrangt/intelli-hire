package org.aibles.intellihirequestion.utils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.junit.jupiter.api.Test;

class SecurityUtilsTest {

    @Test
    void isAdmin_roleContainingAdmin_caseInsensitive() {
        assertThat(SecurityUtils.isAdmin("ADMIN")).isTrue();
        assertThat(SecurityUtils.isAdmin("ROLE_admin,USER")).isTrue();
        assertThat(SecurityUtils.isAdmin("USER")).isFalse();
        assertThat(SecurityUtils.isAdmin(null)).isFalse();
    }

    @Test
    void requireAdmin_nonAdmin_throwsQue403() {
        assertThatThrownBy(() -> SecurityUtils.requireAdmin("CANDIDATE"))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_403);
        assertThatCode(() -> SecurityUtils.requireAdmin("ADMIN")).doesNotThrowAnyException();
    }
}
