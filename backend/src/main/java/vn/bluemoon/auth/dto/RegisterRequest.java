package vn.bluemoon.auth.dto;

public class RegisterRequest {
    private String fullName;
    private String username;
    private String email;
    private String phone;
    private String password;
    private String confirmPassword;
    private String buildingName;
    private String buildingCode;
    private String buildingAddress;
    private String buildingPhone;
    private String buildingEmail;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
    public String getBuildingName() { return buildingName; }
    public void setBuildingName(String buildingName) { this.buildingName = buildingName; }
    public String getBuildingCode() { return buildingCode; }
    public void setBuildingCode(String buildingCode) { this.buildingCode = buildingCode; }
    public String getBuildingAddress() { return buildingAddress; }
    public void setBuildingAddress(String buildingAddress) { this.buildingAddress = buildingAddress; }
    public String getBuildingPhone() { return buildingPhone; }
    public void setBuildingPhone(String buildingPhone) { this.buildingPhone = buildingPhone; }
    public String getBuildingEmail() { return buildingEmail; }
    public void setBuildingEmail(String buildingEmail) { this.buildingEmail = buildingEmail; }
}