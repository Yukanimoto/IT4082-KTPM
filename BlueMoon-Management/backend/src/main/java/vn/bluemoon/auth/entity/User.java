package vn.bluemoon.auth.entity;
import jakarta.persistence.*;
@Entity
@Table(name="users")
public class User {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false, unique=true, length=50) public String username;
    @Column(name="password_hash", nullable=false, length=100) public String passwordHash;
    @Column(name="full_name", nullable=false, length=100) public String fullName;
    @Column(nullable=false, length=150) public String email;
    @Column(length=20) public String phone;
    @Column(nullable=false, length=20) public String role;
}
