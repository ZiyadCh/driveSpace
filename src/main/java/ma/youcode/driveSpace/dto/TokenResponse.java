package ma.youcode.driveSpace.dto;

public record TokenResponse(
    String accessToken,
    String refreshToken) {
}
