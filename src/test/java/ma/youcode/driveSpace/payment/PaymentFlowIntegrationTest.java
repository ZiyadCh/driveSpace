package ma.youcode.driveSpace.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import tools.jackson.databind.ObjectMapper;

import ma.youcode.driveSpace.entities.Conductor;
import ma.youcode.driveSpace.entities.Passenger;
import ma.youcode.driveSpace.entities.StopPoint;
import ma.youcode.driveSpace.entities.Trip;
import ma.youcode.driveSpace.entities.Vehicle;
import ma.youcode.driveSpace.enums.ReservationStatus;
import ma.youcode.driveSpace.enums.Role;
import ma.youcode.driveSpace.enums.TripStatus;
import ma.youcode.driveSpace.payment.ModePaiement;
import ma.youcode.driveSpace.payment.Payment;
import ma.youcode.driveSpace.payment.PaymentRepository;
import ma.youcode.driveSpace.payment.StatutPayment;
import ma.youcode.driveSpace.repository.ConductorRepository;
import ma.youcode.driveSpace.repository.PassengerRepository;
import ma.youcode.driveSpace.repository.ReservationRepository;
import ma.youcode.driveSpace.repository.TripRepository;
import ma.youcode.driveSpace.repository.VehicleRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class PaymentFlowIntegrationTest {

  private static final String EMAIL = "integration.passenger@example.com";
  private static final String PASSWORD = "Password123!";

  @Container
  static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

  @DynamicPropertySource
  static void registerDataSource(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
    registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
  }

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Autowired
  private ConductorRepository conductorRepository;

  @Autowired
  private PassengerRepository passengerRepository;

  @Autowired
  private VehicleRepository vehicleRepository;

  @Autowired
  private TripRepository tripRepository;

  @Autowired
  private ReservationRepository reservationRepository;

  @Autowired
  private PaymentRepository paymentRepository;

  private Passenger passenger;
  private Trip trip;

  @BeforeEach
  void setUp() {
    Conductor conductor = conductorRepository.saveAndFlush(conductor());
    Vehicle vehicle = vehicleRepository.saveAndFlush(vehicle(conductor));
    trip = tripRepository.saveAndFlush(trip(conductor, vehicle));
    passenger = passengerRepository.saveAndFlush(passenger());
  }

  @Test
  void completeReservationPaymentCancellationAndRefundFlow() throws Exception {
    String token = login();

    MvcResult reservationResult = mockMvc.perform(post("/api/reservations")
        .header("Authorization", bearer(token))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {
              "passengerId": %d,
              "tripId": %d,
              "pickupCity": "Tanger",
              "dropoffCity": "Rabat",
              "seats": 2
            }
            """.formatted(passenger.getId(), trip.getId())))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.passengerId").value(passenger.getId()))
        .andExpect(jsonPath("$.status").value("CONFIRMEE"))
        .andExpect(jsonPath("$.totalAmount").value(80.00))
        .andReturn();

    Long reservationId = readId(reservationResult);

    MvcResult paymentResult = mockMvc.perform(post("/api/paiements")
        .header("Authorization", bearer(token))
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {
              "reservationId": %d,
              "mode": "CARTE",
              "cardLastFourDigits": "4242"
            }
            """.formatted(reservationId)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.reservationId").value(reservationId))
        .andExpect(jsonPath("$.montant").value(80.00))
        .andExpect(jsonPath("$.statut").value("PAYE"))
        .andReturn();

    Long paymentId = readId(paymentResult);
    assertThat(paymentRepository.existsByReservationIdAndStatut(reservationId, StatutPayment.PAYE)).isTrue();

    mockMvc.perform(patch("/api/reservations/{id}/cancel", reservationId)
        .header("Authorization", bearer(token)))
        .andExpect(status().isNoContent());

    assertThat(reservationRepository.findById(reservationId).orElseThrow().getStatus())
        .isEqualTo(ReservationStatus.ANNULEE);

    mockMvc.perform(post("/api/paiements/{id}/remboursement", paymentId)
        .header("Authorization", bearer(token)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.statut").value("REMBOURSE"));

    Payment payment = paymentRepository.findById(paymentId).orElseThrow();
    assertThat(payment.getStatut()).isEqualTo(StatutPayment.REMBOURSE);
  }

  private String login() throws Exception {
    MvcResult result = mockMvc.perform(post("/api/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content("""
            {"email":"%s","password":"%s"}
            """.formatted(EMAIL, PASSWORD)))
        .andExpect(status().isOk())
        .andReturn();

    return objectMapper.readTree(result.getResponse().getContentAsString())
        .get("accessToken").asText();
  }

  private Long readId(MvcResult result) throws Exception {
    return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
  }

  private String bearer(String token) {
    return "Bearer " + token;
  }

  private StopPoint stopPoint(String city, int order, String time, String price) {
    StopPoint stopPoint = new StopPoint();
    stopPoint.setCity(city);
    stopPoint.setStopOrder(order);
    stopPoint.setPassageTime(LocalTime.parse(time));
    stopPoint.setPriceFromDeparture(new BigDecimal(price));
    return stopPoint;
  }

  private Conductor conductor() {
    Conductor conductor = new Conductor();
    conductor.setFirstName("Integration");
    conductor.setLastName("Driver");
    conductor.setEmail("integration.driver@example.com");
    conductor.setPassword(passwordEncoder.encode(PASSWORD));
    conductor.setRole(Role.CONDUCTEUR);
    conductor.setActif(true);
    conductor.setLicenseNumber("INTEGRATION-LICENSE");
    return conductor;
  }

  private Vehicle vehicle(Conductor conductor) {
    Vehicle vehicle = new Vehicle();
    vehicle.setPlateNumber("INT-123");
    vehicle.setBrand("Test");
    vehicle.setModel("Integration");
    vehicle.setCapacity(4);
    vehicle.setConductor(conductor);
    return vehicle;
  }

  private Trip trip(Conductor conductor, Vehicle vehicle) {
    Trip trip = new Trip();
    trip.setConductor(conductor);
    trip.setVehicle(vehicle);
    trip.setDepartureCity("Tanger");
    trip.setArrivalCity("Rabat");
    trip.setDepartureTime(LocalDateTime.now().plusDays(3));
    trip.setOfferedSeats(4);
    trip.setStatus(TripStatus.PUBLIE);
    trip.getStopPoints().add(stopPoint(trip, "Tanger", 1, "08:00", "0.00"));
    trip.getStopPoints().add(stopPoint(trip, "Rabat", 2, "12:00", "40.00"));
    return trip;
  }

  private StopPoint stopPoint(Trip trip, String city, int order, String time, String price) {
    StopPoint stopPoint = stopPoint(city, order, time, price);
    stopPoint.setTrip(trip);
    return stopPoint;
  }

  private Passenger passenger() {
    Passenger passenger = new Passenger();
    passenger.setFirstName("Integration");
    passenger.setLastName("Passenger");
    passenger.setEmail(EMAIL);
    passenger.setPassword(passwordEncoder.encode(PASSWORD));
    passenger.setRole(Role.PASSAGER);
    passenger.setActif(true);
    return passenger;
  }
}
