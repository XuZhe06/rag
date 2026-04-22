package com.rag.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Slf4j
@Configuration
public class AsyncConfig implements AsyncConfigurer {

    @Value("${rag.async.thread-pool.core-size:4}")
    private int coreSize;

    @Value("${rag.async.thread-pool.max-size:8}")
    private int maxSize;

    @Value("${rag.async.thread-pool.queue-capacity:100}")
    private int queueCapacity;

    @Override
    @Bean(name = "documentProcessExecutor")
    public Executor getAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(coreSize);
        executor.setMaxPoolSize(maxSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix("doc-process-");
        executor.setRejectedExecutionHandler(new java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        log.info("Async executor initialized: core={}, max={}, queue={}", coreSize, maxSize, queueCapacity);
        return executor;
    }
}
