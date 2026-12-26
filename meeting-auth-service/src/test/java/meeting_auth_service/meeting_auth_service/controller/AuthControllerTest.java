package meeting_auth_service.meeting_auth_service.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import meeting_auth_service.meeting_auth_service.dto.ApiMessageResponse;
import meeting_auth_service.meeting_auth_service.dto.AuthResponse;
import meeting_auth_service.meeting_auth_service.dto.LoginRequest;
import meeting_auth_service.meeting_auth_service.dto.RefreshTokenRequest;
import meeting_auth_service.meeting_auth_service.dto.RegisterRequest;
import meeting_auth_service.meeting_auth_service.security.JwtFilter;
import meeting_auth_service.meeting_auth_service.security.JwtUtil;
import meeting_auth_service.meeting_auth_service.service.UserService;

@WebMvcTest(controllers = AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private JwtFilter jwtFilter;

    @Test
    void register_shouldReturn201() throws Exception {
        when(userService.register(any(RegisterRequest.class)))
                .thenReturn(ApiMessageResponse.of("User registered successfully"));

        mockMvc.perform(
                post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "fullName": "John Doe",
                                    "email": "john@example.com",
                                    "password": "Password123"
                                }
                                """)
        )
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.message").value("User registered successfully"));
    }

    @Test
    void register_shouldRejectInvalidEmail() throws Exception {
        mockMvc.perform(
                post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "fullName": "John Doe",
                                    "email": "invalid-email",
                                    "password": "Password123"
                                }
                                """)
        )
        .andExpect(status().isBadRequest());
    }

    @Test
    void register_shouldRejectShortPassword() throws Exception {
        mockMvc.perform(
                post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "fullName": "John Doe",
                                    "email": "john@example.com",
                                    "password": "123"
                                }
                                """)
        )
        .andExpect(status().isBadRequest());
    }

    @Test
    void register_shouldRejectMissingFullName() throws Exception {
        mockMvc.perform(
                post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "fullName": "",
                                    "email": "john@example.com",
                                    "password": "Password123"
                                }
                                """)
        )
        .andExpect(status().isBadRequest());
    }

    @Test
    void login_shouldReturn200WithTokens() throws Exception {
        AuthResponse authResponse = new AuthResponse(
                "access-jwt",
                "refresh-raw",
                "Bearer",
                900000L,
                1L,
                "John Doe",
                "john@example.com"
        );

        when(userService.login(any(LoginRequest.class))).thenReturn(authResponse);

        mockMvc.perform(
                post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "john@example.com",
                                    "password": "Password123"
                                }
                                """)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").value("access-jwt"))
        .andExpect(jsonPath("$.refreshToken").value("refresh-raw"))
        .andExpect(jsonPath("$.email").value("john@example.com"));
    }

    @Test
    void login_shouldRejectInvalidEmail() throws Exception {
        mockMvc.perform(
                post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "invalid-email",
                                    "password": "Password123"
                                }
                                """)
        )
        .andExpect(status().isBadRequest());
    }

    @Test
    void login_shouldRejectBlankPassword() throws Exception {
        mockMvc.perform(
                post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "john@example.com",
                                    "password": ""
                                }
                                """)
        )
        .andExpect(status().isBadRequest());
    }

    @Test
    void refresh_shouldReturn200WithRotatedTokens() throws Exception {
        AuthResponse authResponse = new AuthResponse(
                "new-access-jwt",
                "new-refresh-raw",
                "Bearer",
                900000L,
                1L,
                "John Doe",
                "john@example.com"
        );

        when(userService.refresh(any(RefreshTokenRequest.class))).thenReturn(authResponse);

        mockMvc.perform(
                post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "refreshToken": "old-refresh-raw"
                                }
                                """)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.accessToken").value("new-access-jwt"))
        .andExpect(jsonPath("$.refreshToken").value("new-refresh-raw"));
    }

    @Test
    void logout_shouldReturn200() throws Exception {
        when(userService.logout(any(RefreshTokenRequest.class)))
                .thenReturn(ApiMessageResponse.of("Logged out successfully"));

        mockMvc.perform(
                post("/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "refreshToken": "refresh-raw"
                                }
                                """)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.message").value("Logged out successfully"));
    }
}