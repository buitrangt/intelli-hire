package org.aibles.intellihireresume.service.github;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.config.GithubProperties;
import org.aibles.intellihireresume.dto.github.RepoSnapshot;
import org.aibles.intellihireresume.dto.github.RepoSnapshot.RepoFile;
import org.aibles.intellihireresume.service.github.GithubLinkExtractor.RepoRef;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Reads the public GitHub repos linked in a CV: 2 API calls per repo (repo info + file tree), then the chosen
 * files from raw.githubusercontent.com (not counted by the API rate limit).
 * Never throws: a private, missing or rate-limited repo is skipped and the CV is parsed without it.
 */
@Slf4j
public class GithubRepoReader {

    private static final Set<String> MANIFESTS = Set.of(
            "manifest.json", "package.json", "pom.xml", "build.gradle", "build.gradle.kts", "requirements.txt",
            "pyproject.toml", "go.mod", "cargo.toml", "composer.json", "pubspec.yaml");

    private static final Set<String> CODE_EXTENSIONS = Set.of(
            "cs", "java", "kt", "ts", "tsx", "js", "jsx", "vue", "py", "go", "rs", "c", "cc", "cpp", "h", "hpp",
            "php", "rb", "swift", "dart", "sql", "gd", "lua");

    /** Folders that hold generated, vendored or engine files rather than the candidate's own code. */
    private static final Set<String> SKIPPED_FOLDERS = Set.of(
            "library", "temp", "obj", "bin", "build", "builds", "logs", "plugins", "thirdparty", "third_party",
            "textmesh pro", "samples", "tutorialinfo", "node_modules", "dist", "out", "target", "vendor", "venv",
            ".venv", "__pycache__", "coverage", ".next", ".git", ".github", ".idea", ".vscode");

    private final RestClient api;
    private final RestClient raw;
    private final GithubProperties props;

    public GithubRepoReader(RestClient api, RestClient raw, GithubProperties props) {
        this.api = api;
        this.raw = raw;
        this.props = props;
    }

    public List<RepoSnapshot> readLinkedRepos(String cvText) {
        if (!props.enabled()) {
            return List.of();
        }
        List<RepoSnapshot> snapshots = new ArrayList<>();
        for (RepoRef ref : GithubLinkExtractor.find(cvText, props.maxRepos())) {
            try {
                snapshots.add(read(ref));
            } catch (HttpClientErrorException.Forbidden | HttpClientErrorException.TooManyRequests e) {
                log.warn("GitHub rate limit reached at {}; the remaining repos are skipped", ref.fullName());
                break;
            } catch (RestClientException | IllegalStateException e) {
                log.info("GitHub repo {} skipped: {}", ref.fullName(), e.getMessage());
            }
        }
        return snapshots;
    }

    private RepoSnapshot read(RepoRef ref) {
        JsonNode repo = api.get().uri("/repos/{o}/{r}", ref.owner(), ref.repo()).retrieve().body(JsonNode.class);
        if (repo == null || repo.path("private").asBoolean(false)) {
            throw new IllegalStateException("not a public repo");
        }
        String branch = repo.path("default_branch").asText("main");
        JsonNode tree = api.get().uri("/repos/{o}/{r}/git/trees/{b}?recursive=1", ref.owner(), ref.repo(), branch)
                .retrieve().body(JsonNode.class);
        List<TreeFile> all = new ArrayList<>();
        if (tree != null) {
            for (JsonNode node : tree.path("tree")) {
                if ("blob".equals(node.path("type").asText())) {
                    all.add(new TreeFile(node.path("path").asText(), node.path("size").asLong()));
                }
            }
        }
        List<TreeFile> chosen = choose(all, props.maxCharsPerRepo(), props.maxFileChars());
        List<RepoFile> files = new ArrayList<>();
        for (TreeFile f : chosen) {
            String content = raw.get().uri(rawUri(ref, branch, f.path())).retrieve().body(String.class);
            if (content != null && !content.isBlank()) {
                files.add(new RepoFile(f.path(), content));
            }
        }
        int codeFiles = (int) all.stream().filter(f -> kind(f.path()) == Kind.CODE).count();
        log.info("GitHub repo {}: {} files, {} own source files, sent {}", ref.fullName(), all.size(), codeFiles,
                files.size());
        return new RepoSnapshot(ref.fullName(), repo.path("fork").asBoolean(false), codeFiles, files);
    }

    private URI rawUri(RepoRef ref, String branch, String path) {
        return UriComponentsBuilder.fromUriString(props.rawUrl())
                .pathSegment(ref.owner(), ref.repo(), branch)
                .pathSegment(path.split("/"))
                .build().encode().toUri();
    }

    record TreeFile(String path, long size) {
    }

    enum Kind { MANIFEST, CODE, OTHER }

    /**
     * Manifests first, then source files by path; whole files only: a file over {@code maxFileChars}, or one
     * that would pass {@code budget}, is left out rather than cut, so the AI never judges half a file.
     */
    static List<TreeFile> choose(List<TreeFile> files, int budget, int maxFileChars) {
        List<TreeFile> candidates = files.stream()
                .filter(f -> kind(f.path()) != Kind.OTHER && f.size() > 0 && f.size() <= maxFileChars)
                .sorted(Comparator.comparing((TreeFile f) -> kind(f.path())).thenComparing(TreeFile::path))
                .toList();
        List<TreeFile> chosen = new ArrayList<>();
        long used = 0;
        for (TreeFile f : candidates) {
            if (used + f.size() <= budget) {
                chosen.add(f);
                used += f.size();
            }
        }
        return chosen;
    }

    static Kind kind(String path) {
        String lower = path.toLowerCase(Locale.ROOT);
        String[] parts = lower.split("/");
        String name = parts[parts.length - 1];
        for (int i = 0; i < parts.length - 1; i++) {
            if (SKIPPED_FOLDERS.contains(parts[i])) {
                return Kind.OTHER;
            }
        }
        if (MANIFESTS.contains(name) || name.endsWith(".csproj") && !name.startsWith("assembly-csharp")) {
            return Kind.MANIFEST;
        }
        int dot = name.lastIndexOf('.');
        if (dot < 0 || name.endsWith(".min.js") || name.endsWith(".d.ts") || name.contains(".designer.")
                || name.contains(".generated.")) {
            return Kind.OTHER;
        }
        return CODE_EXTENSIONS.contains(name.substring(dot + 1)) ? Kind.CODE : Kind.OTHER;
    }
}
