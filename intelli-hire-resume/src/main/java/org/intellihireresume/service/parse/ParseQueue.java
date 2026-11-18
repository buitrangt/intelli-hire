package org.aibles.intellihireresume.service.parse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * The Redis list that holds ids of jobs waiting to run. Push on the left, pop on the right,
 * so the oldest job runs first. Only job ids go in here; the job state lives in Postgres.
 */
@Component
public class ParseQueue {

    private final StringRedisTemplate redis;
    private final String key;

    public ParseQueue(StringRedisTemplate redis, @Value("${application.parse.queue-key}") String key) {
        this.redis = redis;
        this.key = key;
    }

    public void push(String jobId) {
        redis.opsForList().leftPush(key, jobId);
    }

    /** Next job id, or null when the queue is empty. */
    public String pop() {
        return redis.opsForList().rightPop(key);
    }
}
