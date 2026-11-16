package org.aibles.intellihireresume.service.github;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds {@code github.com/<owner>/<repo>} links in CV text. Only github.com is accepted, so the server never
 * calls an address a user typed into a CV (no SSRF).
 */
public final class GithubLinkExtractor {

    private static final Pattern REPO_LINK = Pattern.compile(
            "(?i)(?<![\\w.-])(?:https?://)?(?:www\\.)?github\\.com/([a-z0-9](?:[a-z0-9-]{0,38}))/([\\w.-]{1,100})");

    /** First path parts of github.com pages that are not a user or organisation. */
    private static final Set<String> NOT_OWNERS = Set.of(
            "orgs", "settings", "features", "topics", "collections", "marketplace", "sponsors", "about", "login",
            "explore", "search", "apps", "pricing", "enterprise");

    public record RepoRef(String owner, String repo) {

        public String fullName() {
            return owner + "/" + repo;
        }
    }

    private GithubLinkExtractor() {
    }

    /** Distinct repos in the order they appear, at most {@code max}. */
    public static List<RepoRef> find(String text, int max) {
        Map<String, RepoRef> found = new LinkedHashMap<>();
        Matcher m = REPO_LINK.matcher(text);
        while (m.find() && found.size() < max) {
            String owner = m.group(1);
            String repo = m.group(2).replaceAll("(?i)\\.git$", "").replaceAll("\\.+$", "");
            if (repo.isEmpty() || NOT_OWNERS.contains(owner.toLowerCase(Locale.ROOT))) {
                continue;
            }
            RepoRef ref = new RepoRef(owner, repo);
            found.putIfAbsent(ref.fullName().toLowerCase(Locale.ROOT), ref);
        }
        return new ArrayList<>(found.values());
    }
}
