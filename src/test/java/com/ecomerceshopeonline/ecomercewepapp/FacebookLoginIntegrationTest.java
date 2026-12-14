package com.ecomerceshopeonline.ecomercewepapp;

import com.ecomerceshopeonline.ecomercewepapp.security.OAuth2AccountProvisioner;
import com.ecomerceshopeonline.ecomercewepapp.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Facebook sign-in: the shop needs the account's email, so the sign-in must ask for it again
 * when the shopper declined it once, and explain what to do when Facebook still sends none.
 * <p>
 * Test-only Facebook credentials; nothing here calls Facebook.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:facebook_login_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.security.oauth2.client.registration.facebook.client-id=test-facebook-id",
        "spring.security.oauth2.client.registration.facebook.client-secret=test-facebook-secret",
        "spring.security.oauth2.client.registration.facebook.scope=public_profile,email"
})
class FacebookLoginIntegrationTest {

    @Autowired private WebApplicationContext context;
    @Autowired private OAuth2AccountProvisioner provisioner;

    @MockitoBean private EmailService emailService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void facebookSignInAsksAgainForADeclinedEmailPermission() throws Exception {
        String location = mockMvc.perform(get("/oauth2/authorization/facebook"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();

        assertThat(location)
                .startsWith("https://www.facebook.com/")
                .contains("auth_type=rerequest")
                .contains("email");
    }

    @Test
    void googleSignInIsNotChanged() throws Exception {
        String location = mockMvc.perform(get("/oauth2/authorization/google"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();

        assertThat(location).startsWith("https://accounts.google.com/").doesNotContain("auth_type");
    }

    @Test
    void aFacebookAccountWithoutAnEmailIsToldWhatToDo() {
        assertThatThrownBy(() -> provisioner.provision("facebook", Map.of("id", "1234", "name", "Dara"), "id"))
                .isInstanceOf(OAuth2AuthenticationException.class)
                .hasMessageContaining("Facebook didn't share an email address")
                .hasMessageContaining("allow access to your email");
    }
}
