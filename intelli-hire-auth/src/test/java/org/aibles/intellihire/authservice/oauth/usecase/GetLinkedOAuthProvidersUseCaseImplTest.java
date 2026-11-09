package org.aibles.intellihire.authservice.oauth.usecase;

import org.aibles.intellihire.authservice.oauth.adapter.repository.AccountOAuthLinkRepository;
import org.aibles.intellihire.authservice.oauth.domain.AccountOAuthLinkEntity;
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
class GetLinkedOAuthProvidersUseCaseImplTest {

    @Mock
    private AccountOAuthLinkRepository linkRepository;

    @InjectMocks
    private GetLinkedOAuthProvidersUseCaseImpl useCase;

    @Test
    @DisplayName("Should return linked providers for account")
    void shouldReturnLinkedProviders() {
        AccountOAuthLinkEntity link = new AccountOAuthLinkEntity();
        link.setAccountId(123L);

        when(linkRepository.findByAccountIdWithProvider(123L)).thenReturn(List.of(link));

        List<AccountOAuthLinkEntity> result = useCase.execute(123L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getAccountId()).isEqualTo(123L);
    }
}
