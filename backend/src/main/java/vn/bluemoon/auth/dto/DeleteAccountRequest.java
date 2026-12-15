package vn.bluemoon.auth.dto;

public class DeleteAccountRequest {
    private String currentPassword;
    private String confirmUsername;

    public String getCurrentPassword() { return currentPassword; }
    public void setCurrentPassword(String currentPassword) { this.currentPassword = currentPassword; }
    public String getConfirmUsername() { return confirmUsername; }
    public void setConfirmUsername(String confirmUsername) { this.confirmUsername = confirmUsername; }
}