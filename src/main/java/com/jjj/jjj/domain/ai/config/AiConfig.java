package com.jjj.jjj.domain.ai.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Configuration
@EnableAsync
// AI 관련 비동기 작업에 사용할 스레드 풀을 설정하는 클래스
public class AiConfig {

    @Bean(name = "aiExecutor")
    // AI 비동기 작업을 실행할 스레드 풀을 생성해 Bean으로 등록
    public ExecutorService aiExecutor(
            @Value("${ai.executor.core-size:4}") int coreSize,
            @Value("${ai.executor.max-size:16}") int maxSize,
            @Value("${ai.executor.queue-size:32}") int queueSize
    ) {
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                coreSize,
                maxSize,
                60L,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(queueSize),
                runnable -> {
                    Thread thread = new Thread(runnable, "ai-sse");
                    thread.setDaemon(true);
                    return thread;
                },
                new ThreadPoolExecutor.AbortPolicy()
        );
        executor.allowCoreThreadTimeOut(true);
        return executor;
    }
}
