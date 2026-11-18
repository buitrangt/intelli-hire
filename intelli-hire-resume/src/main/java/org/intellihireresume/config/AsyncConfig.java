package org.aibles.intellihireresume.config;

import java.util.concurrent.ThreadPoolExecutor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/** Threads that read CV files in the background, away from HTTP request threads. */
@Configuration
@EnableAsync
public class AsyncConfig {

    public static final String WORKER_POOL = "workerPool";

    @Bean(name = WORKER_POOL)
    public ThreadPoolTaskExecutor workerPool(@Value("${application.worker.pool-size:10}") int poolSize) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(poolSize);
        executor.setMaxPoolSize(poolSize);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("resume-worker-");
        // When all threads and the queue are busy, the scheduler thread runs the job itself:
        // that slows the next poll down instead of throwing the job away.
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }
}
