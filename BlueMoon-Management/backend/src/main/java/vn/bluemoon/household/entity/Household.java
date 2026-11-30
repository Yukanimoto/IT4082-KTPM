package vn.bluemoon.household.entity;
import jakarta.persistence.*;
@Entity
@Table(name="households")
public class Household {
    @Id public Long id;
    @Column(nullable=false,length=30) public String code;
    public Long getId(){return id;}
    public String getCode(){return code;}
}
