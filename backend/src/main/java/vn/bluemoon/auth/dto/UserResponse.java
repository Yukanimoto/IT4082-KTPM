package vn.bluemoon.auth.dto;

import vn.bluemoon.auth.entity.User;

public class UserResponse {
    private Long id;
    private String fullName;
    private String username;
    private String email;
    private String phone;
    private String role;
    private Long buildingId;
    private String buildingName;
    private String status;

    public static UserResponse from(User user) {
        UserResponse res = new UserResponse();
        res.id = user.getId();
        res.fullName = user.getFullName();
        res.username = user.getUsername();
        res.email = user.getEmail();
        res.phone = user.getPhone() == null ? "" : user.getPhone();
        res.role = user.getRole();
        res.buildingId = user.getBuildingId();
        res.status = user.getStatus();
        return res;
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getRole() { return role; }
    public Long getBuildingId() { return buildingId; }
    public String getStatus() { return status; }
}