package ma.youcode.driveSpace.payment;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import ma.youcode.driveSpace.security.AuthenticatedUser;
import ma.youcode.driveSpace.security.CustomUserDetailsService;
import ma.youcode.driveSpace.security.JwtService;

@WebMvcTest(PaymentController.class)
@Import(PaymentControllerTest.MethodSecurityConfig.class)
class PaymentControllerTest {

  @TestConfiguration
  @EnableMethodSecurity
  static class MethodSecurityConfig {
  }

  private static final Long USER_ID = 42L;

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private PaymentService paymentService;

  @MockitoBean
  private JwtService jwtService;

  @MockitoBean
  private CustomUserDetailsService customUserDetailsService;

  private RequestPostProcessor passager;
  private RequestPostProcessor conducteur;

  @BeforeEach
  void setUp() {
    AuthenticatedUser user = mock(AuthenticatedUser.class);
    when(user.getId()).thenReturn(USER_ID);

    passager = authentication(new UsernamePasswordAuthenticationToken(
        user, null, List.of(new SimpleGrantedAuthority("ROLE_PASSAGER"))));
    conducteur = authentication(new UsernamePasswordAuthenticationToken(
        user, null, List.of(new SimpleGrantedAuthority("ROLE_CONDUCTEUR"))));
  }

  @Test
  void pay_returns201WithLocation_whenRequestIsValid() throws Exception {
    when(paymentService.pay(any(PaymentRequest.class), eq(USER_ID))).thenReturn(response(1L));

    mockMvc.perform(post("/api/paiements")
        .with(passager).with(csrf())
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            { "reservationId": 10, "mode": "CARTE" }
            """))
        .andExpect(status().isCreated())
        .andExpect(header().string("Location", "/api/paiements/1"))
        .andExpect(jsonPath("$.id").value(1));

    verify(paymentService).pay(any(PaymentRequest.class), eq(USER_ID));
  }

  @Test
  void pay_returns400_whenBodyIsInvalid() throws Exception {
    mockMvc.perform(post("/api/paiements")
        .with(passager).with(csrf())
        .contentType(MediaType.APPLICATION_JSON)
        .content("{}"))
        .andExpect(status().isBadRequest());

    verifyNoInteractions(paymentService);
  }

  @Test
  void pay_returns403_whenUserIsNotPassager() throws Exception {
    mockMvc.perform(post("/api/paiements")
        .with(conducteur).with(csrf())
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            { "reservationId": 10, "mode": "CARTE" }
            """))
        .andExpect(status().isForbidden());

    verifyNoInteractions(paymentService);
  }

  @Test
  void pay_returns401_whenUnauthenticated() throws Exception {
    mockMvc.perform(post("/api/paiements")
        .with(csrf())
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            { "reservationId": 10, "mode": "CARTE" }
            """))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void findById_returnsPayment() throws Exception {
    when(paymentService.findByIdForPassenger(5L, USER_ID)).thenReturn(response(5L));

    mockMvc.perform(get("/api/paiements/5").with(passager))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(5));
  }

  @Test
  void findById_returns403_whenUserIsNotPassager() throws Exception {
    mockMvc.perform(get("/api/paiements/5").with(conducteur))
        .andExpect(status().isForbidden());
  }

  @Test
  void findMyPayments_returnsPage() throws Exception {
    Pageable pageable = PageRequest.of(0, 10);
    when(paymentService.findMyPayments(eq(USER_ID), any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(response(1L), response(2L)), pageable, 2));

    mockMvc.perform(get("/api/paiements/mes-paiements")
        .param("page", "0").param("size", "10")
        .with(passager))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content.length()").value(2))
        .andExpect(jsonPath("$.content[0].id").value(1))
        .andExpect(jsonPath("$.totalElements").value(2));
  }

  @Test
  void refund_returnsUpdatedPayment() throws Exception {
    when(paymentService.refund(7L, USER_ID)).thenReturn(response(7L));

    mockMvc.perform(post("/api/paiements/7/remboursement")
        .with(passager).with(csrf()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(7));

    verify(paymentService).refund(7L, USER_ID);
  }

  @Test
  void refund_returns403_whenUserIsNotPassager() throws Exception {
    mockMvc.perform(post("/api/paiements/7/remboursement")
        .with(conducteur).with(csrf()))
        .andExpect(status().isForbidden());

    verifyNoInteractions(paymentService);
  }

  private PaymentResponse response(Long id) {
    return new PaymentResponse(id, 10L, new BigDecimal("50.00"), ModePaiement.CARTE,
        StatutPayment.PAYE, null, LocalDateTime.now());
  }
}
