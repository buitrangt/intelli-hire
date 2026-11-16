package org.aibles.intellihireresume.dto.github;

import java.util.List;

/**
 * The part of one public GitHub repo that is sent to the AI: dependency manifests and the candidate's own
 * source files, whole files only, within a size budget.
 *
 * @param codeFiles number of the candidate's own source files in the repo (sent or not)
 */
public record RepoSnapshot(String fullName, boolean fork, int codeFiles, List<RepoFile> files) {

    public record RepoFile(String path, String content) {
    }
}
