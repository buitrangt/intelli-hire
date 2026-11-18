package org.aibles.intellihireresume.service.github;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;
import org.aibles.intellihireresume.config.GithubProperties;
import org.aibles.intellihireresume.dto.github.RepoSnapshot;
import org.aibles.intellihireresume.service.github.GithubRepoReader.Kind;
import org.aibles.intellihireresume.service.github.GithubRepoReader.TreeFile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GithubRepoReaderTest {

    private static final String API = "https://api.github.test";
    private static final String RAW = "https://raw.github.test";
    private static final GithubProperties PROPS = new GithubProperties(true, null, API, RAW, 5, 30, 20, 5);

    private MockRestServiceServer server;
    private RestClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(API);
        server = MockRestServiceServer.bindTo(builder).build();
        client = builder.build();
    }

    private GithubRepoReader reader(GithubProperties props) {
        return new GithubRepoReader(client, client, props);
    }

    private void repo(String name, boolean isPrivate) {
        server.expect(requestTo(API + "/repos/u/" + name)).andRespond(withSuccess(
                "{\"default_branch\":\"main\",\"private\":" + isPrivate + ",\"fork\":false}", MediaType.APPLICATION_JSON));
    }

    @Test
    void kind_skipsEngineAndVendorFolders() {
        assertThat(GithubRepoReader.kind("Assets/Scripts/Player.cs")).isEqualTo(Kind.CODE);
        assertThat(GithubRepoReader.kind("Packages/manifest.json")).isEqualTo(Kind.MANIFEST);
        assertThat(GithubRepoReader.kind("web/package.json")).isEqualTo(Kind.MANIFEST);
        assertThat(GithubRepoReader.kind("Assets/Plugins/Demigiant/DOTween/DOTween.cs")).isEqualTo(Kind.OTHER);
        assertThat(GithubRepoReader.kind("Assets/TextMesh Pro/Scripts/TMP.cs")).isEqualTo(Kind.OTHER);
        assertThat(GithubRepoReader.kind("Library/PackageCache/x.cs")).isEqualTo(Kind.OTHER);
        assertThat(GithubRepoReader.kind("web/node_modules/react/index.js")).isEqualTo(Kind.OTHER);
        assertThat(GithubRepoReader.kind("web/app.min.js")).isEqualTo(Kind.OTHER);
        assertThat(GithubRepoReader.kind("Assembly-CSharp.csproj")).isEqualTo(Kind.OTHER);
        assertThat(GithubRepoReader.kind("Assets/Art/hero.png")).isEqualTo(Kind.OTHER);
    }

    @Test
    void choose_manifestsFirst_wholeFilesOnly_withinBudget() {
        List<TreeFile> chosen = GithubRepoReader.choose(List.of(
                new TreeFile("Assets/Scripts/B.cs", 10),
                new TreeFile("Assets/Scripts/Huge.cs", 21),     // over maxFileChars: left out, never cut
                new TreeFile("Assets/Scripts/A.cs", 12),
                new TreeFile("Assets/Scripts/C.cs", 9),         // would pass the budget of 30: left out
                new TreeFile("Packages/manifest.json", 8),
                new TreeFile("README.md", 5)), 30, 20);

        assertThat(chosen).extracting(TreeFile::path)
                .containsExactly("Packages/manifest.json", "Assets/Scripts/A.cs", "Assets/Scripts/B.cs");
    }

    @Test
    void readsChosenFiles_skipsMissingRepo_andKeepsGoing() {
        server.expect(requestTo(API + "/repos/u/gone")).andRespond(withResourceNotFound());
        repo("game", false);
        server.expect(requestTo(API + "/repos/u/game/git/trees/main?recursive=1")).andRespond(withSuccess("""
                {"tree":[{"path":"Assets/My Scripts/Player.cs","type":"blob","size":12},
                         {"path":"Assets/Plugins/Lib.cs","type":"blob","size":5},
                         {"path":"Assets","type":"tree"}]}""", MediaType.APPLICATION_JSON));
        server.expect(requestTo(RAW + "/u/game/main/Assets/My%20Scripts/Player.cs"))
                .andRespond(withSuccess("class Player {}", MediaType.TEXT_PLAIN));

        List<RepoSnapshot> repos = reader(PROPS).readLinkedRepos("github.com/u/gone and github.com/u/game");

        server.verify();
        assertThat(repos).singleElement().satisfies(r -> {
            assertThat(r.fullName()).isEqualTo("u/game");
            assertThat(r.codeFiles()).isEqualTo(1);
            assertThat(r.files()).singleElement().satisfies(f -> {
                assertThat(f.path()).isEqualTo("Assets/My Scripts/Player.cs");
                assertThat(f.content()).isEqualTo("class Player {}");
            });
        });
    }

    @Test
    void privateRepoSkipped_rateLimitStopsTheRest() {
        repo("secret", true);
        server.expect(requestTo(API + "/repos/u/limited")).andRespond(withStatus(HttpStatus.FORBIDDEN));

        List<RepoSnapshot> repos = reader(PROPS)
                .readLinkedRepos("github.com/u/secret github.com/u/limited github.com/u/never-called");

        server.verify();                       // u/never-called was not requested
        assertThat(repos).isEmpty();
    }

    @Test
    void disabled_callsNothing() {
        GithubProperties off = new GithubProperties(false, null, API, RAW, 5, 30, 20, 5);

        assertThat(reader(off).readLinkedRepos("github.com/u/game")).isEmpty();
        server.verify();
    }
}
