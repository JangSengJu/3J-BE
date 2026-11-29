package com.jjj.jjj.domain.auth.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
// Redis를 이용해 Refresh Token의 식별자와 회원 정보를 관리하는 레포지토리
public class RefreshTokenRepository {

    private static final String KEY_PREFIX = "auth:refresh:";

    private final StringRedisTemplate redisTemplate;

    // Refresh Token 식별자와 회원 정보를 만료 시간과 함께 저장
    public void save(String jti, Long memberId, Duration ttl) {
        redisTemplate.opsForValue().set(key(jti), String.valueOf(memberId), ttl);
    }

    // Refresh Token 식별자로 저장 정보를 조회하고 사용 처리
    public Optional<Long> consumeByJti(String jti) {
        String memberId = redisTemplate.opsForValue().getAndDelete(key(jti));
        if (memberId == null) {
            return Optional.empty();
        }
        return Optional.of(Long.valueOf(memberId));
    }

    // Refresh Token 식별자에 해당하는 저장 정보를 삭제
    public void deleteByJti(String jti) {
        redisTemplate.delete(key(jti));
    }

    // Refresh Token 저장에 사용할 Redis 키를 생성
    private String key(String jti) {
        return KEY_PREFIX + jti;
    }
}
