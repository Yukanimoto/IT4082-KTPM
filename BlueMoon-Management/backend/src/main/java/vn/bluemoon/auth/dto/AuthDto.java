package vn.bluemoon.auth.dto;
import jakarta.validation.constraints.*;
public class AuthDto {
    public record Login(@NotBlank @Size(max=50) String username, @NotBlank @Size(max=72) String password) {}
    public record Register(@NotBlank @Pattern(regexp="[a-zA-Z0-9_.-]{3,50}") String username,
        @NotBlank @Size(min=8,max=72) String password, @NotBlank @Size(max=100) String fullName,
        @NotBlank @Email @Size(max=150) String email, @Size(max=20) String phone) {}
    public record ProfileUpdate(@NotBlank @Size(max=100) String fullName, @NotBlank @Email @Size(max=150) String email,
        @Size(max=20) String phone) {}
    public record PasswordChange(@NotBlank @Size(max=72) String oldPassword,
        @NotBlank @Size(min=8,max=72) String newPassword) {}
    public record Profile(Long id, String username, String fullName, String email, String phone, String role) {}
    public record Token(String token, Profile user) {}
}
