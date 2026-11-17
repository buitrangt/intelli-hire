package org.aibles.intellihirequestion.config;

import java.util.Optional;
import org.aibles.intellihirequestion.filter.MdcLoggingFilter;
import org.slf4j.MDC;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
public class JpaAuditingConfig {

    static final String SYSTEM_AUDITOR = "SYSTEM";

    @Bean
    public AuditorAware<String> auditorAware() {
        return () -> Optional.of(Optional.ofNullable(MDC.get(MdcLoggingFilter.MDC_USER_NAME)).orElse(SYSTEM_AUDITOR));
    }
}
