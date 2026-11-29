package com.jjj.jjj.domain.auth.repository;

import com.jjj.jjj.domain.auth.entity.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

// 회원 엔티티의 데이터베이스 접근 기능을 제공하는 레포지토리
public interface MemberRepository extends JpaRepository<Member, Long> {

    Optional<Member> findByUsername(String username);

    boolean existsByUsername(String username);
}
