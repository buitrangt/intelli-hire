package org.aibles.intellihire.authservice.oauth.usecase;

import org.aibles.intellihire.authservice.oauth.adapter.repository.OAuthProviderRepository;
import org.aibles.intellihire.authservice.oauth.domain.OAuthProviderEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetOAuthProvidersUseCaseImplTest {

    @Mock
    private OAuthProviderRepository repository;

    @InjectMocks
    private GetOAuthProvidersUseCaseImpl useCase;

    @Test
    @DisplayName("Should return active OAuth providers")
    void shouldReturnActiveProviders() {
        OAuthProviderEntity p1 = new OAuthProviderEntity();
        p1.setCode("google");
        OAuthProviderEntity p2 = new OAuthProviderEntity();
        p2.setCode("github");

        when(repository.findByIsActiveTrue()).thenReturn(List.of(p1, p2));

        List<OAuthProviderEntity> result = useCase.execute();

        assertThat(result).hasSize(2);
        assertThat(result).extracting(OAuthProviderEntity::getCode).containsExactly("google", "github");
    }
}
