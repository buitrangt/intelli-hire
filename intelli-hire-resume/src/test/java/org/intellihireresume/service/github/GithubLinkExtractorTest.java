package org.aibles.intellihireresume.service.github;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.aibles.intellihireresume.service.github.GithubLinkExtractor.RepoRef;
import org.junit.jupiter.api.Test;

class GithubLinkExtractorTest {

    @Test
    void findsRepos_stripsGitSuffix_dedupesIgnoringCase() {
        String cv = """
                • Link Git: https://github.com/phamvanso/GameJam2026.git
                • Link Git: github.com/phamvanso/2D
                • again: https://www.github.com/PhamVanSo/gamejam2026/tree/main
                Profile only: https://github.com/phamvanso
                """;

        assertThat(GithubLinkExtractor.find(cv, 5)).extracting(RepoRef::fullName)
                .containsExactly("phamvanso/GameJam2026", "phamvanso/2D");
    }

    @Test
    void onlyGithubDotCom_isAccepted() {
        String cv = "https://gitlab.com/a/b https://evilgithub.com/a/b http://github.com.evil.io/a/b "
                + "https://github.com/settings/tokens https://192.168.1.10/a/b https://github.com/ok/repo.";

        assertThat(GithubLinkExtractor.find(cv, 5)).extracting(RepoRef::fullName).containsExactly("ok/repo");
    }

    @Test
    void stopsAtMax() {
        String cv = "github.com/a/1 github.com/a/2 github.com/a/3";

        List<RepoRef> found = GithubLinkExtractor.find(cv, 2);

        assertThat(found).extracting(RepoRef::repo).containsExactly("1", "2");
    }
}
