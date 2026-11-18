package org.aibles.intellihirequestion.config;

/** Redis cache names; with the ":" prefix in RedisCacheConfig the keys read e.g. "topics:tree". */
public final class CacheNames {

    public static final String DIFFICULTIES = "difficulties";
    public static final String TAGS = "tags";
    public static final String TOPICS = "topics";
    public static final String RANDOM_QUESTIONS = "questions:random";

    private CacheNames() {
    }
}
