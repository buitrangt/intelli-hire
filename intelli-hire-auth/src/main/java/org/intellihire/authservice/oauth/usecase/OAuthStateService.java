package org.intellihire.authservice.oauth.usecase;

import lombok.RequiredArgsConstructor;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.intellihire.authservice.shared.util.SecureTokenGenerator;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class OAuthStateService {
    private static final Duration STATE_TTL = Duration.ofMinutes(10);
    private static final Pattern HEX_TOKEN = Pattern.compile("[a-f0-9]{64}");
    private static final Pattern PROVIDER_FORMAT = Pattern.compile("[a-zA-Z0-9_-]{1,32}");
    private static final Pattern STATE_FORMAT = Pattern.compile("[a-f0-9-]{36}");

    private final StringRedisTemplate redis;

    public String issue(String provider, Long accountId, String challenge) {
        if (!PROVIDER_FORMAT.matcher(provider).matches() || challenge == null || !HEX_TOKEN.matcher(challenge).matches()) {
            throw new BaseException(ErrorCode.OAUTH_INVALID_STATE);
        }
        String state = UUID.randomUUID().toString();
        redis.opsForValue().set(key(provider, accountId, state, challenge), "issued", STATE_TTL);
        return state;
    }

    public void consume(String provider, Long accountId, String state, String verifier) {
        if (!PROVIDER_FORMAT.matcher(provider).matches() || state == null || !STATE_FORMAT.matcher(state).matches() ||
                verifier == null || !HEX_TOKEN.matcher(verifier).matches()) {
            throw new BaseException(ErrorCode.OAUTH_INVALID_STATE);
        }

        String challenge = SecureTokenGenerator.hashToken(verifier);
        if (redis.opsForValue().getAndDelete(key(provider, accountId, state, challenge)) == null) {
            throw new BaseException(ErrorCode.OAUTH_INVALID_STATE);
        }
    }

    private String key(String provider, Long accountId, String state, String challenge) {
        String flow = accountId == null ? "login" : "link:" + accountId;
        return "oauth:state:" + provider.toLowerCase(Locale.ROOT) + ":" + flow + ":" + state + ":" + challenge;
    }
}
