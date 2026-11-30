package vn.bluemoon.resident.entity;
import jakarta.persistence.*;
@Entity
@Table(name="residents")
public class Resident {
    @Id public Long id;
    @Column(name="full_name",nullable=false,length=100) public String fullName;
    public Long getId(){return id;}
    public String getFullName(){return fullName;}
}
