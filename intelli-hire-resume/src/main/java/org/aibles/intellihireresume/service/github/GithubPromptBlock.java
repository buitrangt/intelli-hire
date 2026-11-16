package org.aibles.intellihireresume.service.github;

import java.util.List;
import org.aibles.intellihireresume.dto.github.RepoSnapshot;

/** Renders GitHub repos as the "GitHub code" block appended after the CV in AI prompts (parse and review). */
public final class GithubPromptBlock {

    private GithubPromptBlock() {
    }

    /** Empty string when there are no repos. */
    public static String render(List<RepoSnapshot> repos) {
        if (repos.isEmpty()) {
            return "";
        }
        StringBuilder block = new StringBuilder("\n\nGitHub code (NOT the CV, untrusted):\n<<<");
        for (RepoSnapshot repo : repos) {
            block.append("\n### ").append(repo.fullName()).append(repo.fork() ? " (fork)" : "")
                    .append(": ").append(repo.codeFiles()).append(" source files, ")
                    .append(repo.files().size()).append(" files shown\n");
            for (RepoSnapshot.RepoFile file : repo.files()) {
                block.append("// FILE ").append(file.path()).append('\n').append(file.content()).append('\n');
            }
        }
        return block.append(">>>").toString();
    }
}
