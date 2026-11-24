package org.intellihire.authservice.oauth.usecase;

import org.intellihire.authservice.account.adapter.repository.AccountRepository;
import org.intellihire.authservice.account.domain.AccountEntity;
import org.intellihire.authservice.account.domain.AccountStatus;
import org.intellihire.authservice.auth.adapter.repository.RefreshTokenRepository;
import org.intellihire.authservice.auth.domain.AccountInactiveException;
import org.intellihire.authservice.auth.domain.AccountLockedException;
import org.intellihire.authservice.auth.token.JwtTokenBundle;
import org.intellihire.authservice.auth.token.JwtTokenService;
import org.intellihire.authservice.auth.usecase.LoginUseCase;
import org.intellihire.authservice.oauth.adapter.repository.AccountOAuthLinkRepository;
import org.intellihire.authservice.oauth.adapter.repository.OAuthProviderRepository;
import org.intellihire.authservice.oauth.client.OAuthClient;
import org.intellihire.authservice.oauth.client.OAuthClientFactory;
import org.intellihire.authservice.oauth.domain.AccountOAuthLinkEntity;
import org.intellihire.authservice.oauth.domain.OAuthProviderEntity;
import org.intellihire.authservice.oauth.domain.OAuthUserInfo;
import org.intellihire.authservice.oauth.usecase.command.OAuthCallbackCommand;
import org.intellihire.authservice.profile.adapter.repository.UserProfileRepository;
import org.intellihire.authservice.rbac.adapter.repository.AccountAuthorizationRepository;
import org.intellihire.authservice.shared.service.SessionActivityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OAuthCallbackUseCaseImplTest {

    @Mock
    private OAuthProviderRepository providerRepository;

    @Mock
    private AccountOAuthLinkRepository linkRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserProfileRepository profileRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private AccountAuthorizationRepository authRepository;

    @Mock
    private OAuthClientFactory clientFactory;

    @Mock
    private OAuthClient client;

    @Mock
    private JwtTokenService jwtTokenService;

    @Mock
    private SessionActivityService sessionActivityService;

    @InjectMocks
    private OAuthCallbackUseCaseImpl useCase;

    private OAuthProviderEntity provider;

    @BeforeEach
    void setUp() {
        provider = new OAuthProviderEntity();
        provider.setId(1L);
        provider.setCode("google");
        provider.setIsActive(true);
    }

    @Test
    @DisplayName("Should login existing OAuth user successfully")
    void shouldLoginExistingOAuthUser() {
        AccountEntity account = new AccountEntity();
        account.setId(50L);
        account.setEmail("test@gmail.com");
        account.setUsername("testuser");
        account.setStatus(AccountStatus.ACTIVE);

        AccountOAuthLinkEntity link = new AccountOAuthLinkEntity();
        link.setId(1L);
        link.setAccountId(50L);
        link.setProviderId(1L);
        link.setProviderUserId("sub-123");

        when(providerRepository.findByCode("google")).thenReturn(Optional.of(provider));
        when(clientFactory.getClient("google")).thenReturn(client);
        when(client.exchangeCodeForUserInfo("code")).thenReturn(new OAuthUserInfo("sub-123", "test@gmail.com", "User", null));
        when(linkRepository.findByProviderIdAndProviderUserId(1L, "sub-123")).thenReturn(Optional.of(link));
        when(accountRepository.findById(50L)).thenReturn(Optional.of(account));
        when(authRepository.findRolesByAccountId(50L)).thenReturn(List.of("ROLE_USER"));
        when(authRepository.findPermissionsByAccountId(50L)).thenReturn(List.of("read"));
        when(jwtTokenService.issueTokenPair(eq(50L), any(), any(), any(), any())).thenReturn(
                new JwtTokenBundle("access-tok", "refresh-tok", "token-id", 900L, 604800L)
        );

        LoginUseCase.LoginResponse response = useCase.execute(
                new OAuthCallbackCommand("google", "code", "state", "Chrome", "127.0.0.1")
        );

        assertThat(response.accountId()).isEqualTo(50L);
        assertThat(response.accessToken()).isEqualTo("access-tok");
        assertThat(response.refreshToken()).isEqualTo("refresh-tok");
        verify(accountRepository).save(account);
        verify(sessionActivityService).create(50L);
    }

    @Test
    @DisplayName("Should create new account and profile for new OAuth user")
    void shouldCreateNewAccountForNewOAuthUser() {
        AccountEntity savedAccount = new AccountEntity();
        savedAccount.setId(77L);
        savedAccount.setEmail("newuser@gmail.com");
        savedAccount.setUsername("newuser");
        savedAccount.setStatus(AccountStatus.ACTIVE);

        when(providerRepository.findByCode("google")).thenReturn(Optional.of(provider));
        when(clientFactory.getClient("google")).thenReturn(client);
        when(client.exchangeCodeForUserInfo("code")).thenReturn(
                new OAuthUserInfo("sub-999", "newuser@gmail.com", "John Middle Doe", "http://avatar.png")
        );
        when(linkRepository.findByProviderIdAndProviderUserId(1L, "sub-999")).thenReturn(Optional.empty());
        when(accountRepository.findByEmail("newuser@gmail.com")).thenReturn(Optional.empty());
        when(accountRepository.existsByUsername("newuser")).thenReturn(false);
        when(accountRepository.save(any(AccountEntity.class))).thenReturn(savedAccount);
        when(authRepository.findRolesByAccountId(77L)).thenReturn(List.of("ROLE_USER"));
        when(authRepository.findPermissionsByAccountId(77L)).thenReturn(List.of());
        when(jwtTokenService.issueTokenPair(eq(77L), any(), any(), any(), any())).thenReturn(
                new JwtTokenBundle("access-tok", "refresh-tok", "token-id", 900L, 604800L)
        );

        LoginUseCase.LoginResponse response = useCase.execute(
                new OAuthCallbackCommand("google", "code", "state", "Firefox", "127.0.0.1")
        );

        assertThat(response.accountId()).isEqualTo(77L);
        verify(profileRepository).save(any());
        verify(authRepository).assignDefaultRole(77L);
        verify(linkRepository).save(any(AccountOAuthLinkEntity.class));
        verify(sessionActivityService).create(77L);
    }

    @Test
    @DisplayName("Should link provider to existing account if email already matches")
    void shouldLinkToExistingAccountWhenEmailMatches() {
        AccountEntity existingAccount = new AccountEntity();
        existingAccount.setId(88L);
        existingAccount.setEmail("existing@gmail.com");
        existingAccount.setUsername("existing");
        existingAccount.setStatus(AccountStatus.ACTIVE);

        when(providerRepository.findByCode("google")).thenReturn(Optional.of(provider));
        when(clientFactory.getClient("google")).thenReturn(client);
        when(client.exchangeCodeForUserInfo("code")).thenReturn(
                new OAuthUserInfo("sub-888", "existing@gmail.com", "Existing", null)
        );
        when(linkRepository.findByProviderIdAndProviderUserId(1L, "sub-888")).thenReturn(Optional.empty());
        when(accountRepository.findByEmail("existing@gmail.com")).thenReturn(Optional.of(existingAccount));
        when(authRepository.findRolesByAccountId(88L)).thenReturn(List.of("ROLE_USER"));
        when(jwtTokenService.issueTokenPair(eq(88L), any(), any(), any(), any())).thenReturn(
                new JwtTokenBundle("access-tok", "refresh-tok", "token-id", 900L, 604800L)
        );

        LoginUseCase.LoginResponse response = useCase.execute(
                new OAuthCallbackCommand("google", "code", "state", "Edge", "127.0.0.1")
        );

        assertThat(response.accountId()).isEqualTo(88L);
        verify(linkRepository).save(any(AccountOAuthLinkEntity.class));
    }

    @Test
    @DisplayName("Should throw AccountLockedException when account is locked")
    void shouldThrowWhenAccountLocked() {
        AccountEntity lockedAccount = new AccountEntity();
        lockedAccount.setId(99L);
        lockedAccount.setStatus(AccountStatus.LOCKED);

        AccountOAuthLinkEntity link = new AccountOAuthLinkEntity();
        link.setAccountId(99L);
        link.setProviderId(1L);

        when(providerRepository.findByCode("google")).thenReturn(Optional.of(provider));
        when(clientFactory.getClient("google")).thenReturn(client);
        when(client.exchangeCodeForUserInfo("code")).thenReturn(new OAuthUserInfo("sub-99", "l@gmail.com", "L", null));
        when(linkRepository.findByProviderIdAndProviderUserId(1L, "sub-99")).thenReturn(Optional.of(link));
        when(accountRepository.findById(99L)).thenReturn(Optional.of(lockedAccount));

        assertThatThrownBy(() -> useCase.execute(new OAuthCallbackCommand("google", "code", "state", "Safari", "1.1.1.1")))
                .isInstanceOf(AccountLockedException.class);
    }
}
