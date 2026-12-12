package com.workdesk.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Enables JPA auditing in a dedicated configuration class so slice tests
 * (such as {@code @WebMvcTest}) do not require a JPA metamodel bean.
 */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
