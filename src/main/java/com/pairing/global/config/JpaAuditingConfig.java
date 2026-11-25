package com.pairing.global.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * @CreatedDate / @LastModifiedDate 자동 입력 활성화
 * modifyOnCreate = false : 처음 저장할 때는 updated_at 을 비워 둠 (수정했을 때만 채워짐 → "수정됨" 표시 가능)
 */
@Configuration
@EnableJpaAuditing(modifyOnCreate = false)
public class JpaAuditingConfig {
}
