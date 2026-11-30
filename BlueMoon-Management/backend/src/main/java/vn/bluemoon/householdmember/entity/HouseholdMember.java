package vn.bluemoon.householdmember.entity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.bluemoon.household.entity.Household;
import vn.bluemoon.resident.entity.Resident;
@Entity
@Table(name="household_members")
public class HouseholdMember {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="household_id",nullable=false) public Household household;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="resident_id",nullable=false) public Resident resident;
    @Enumerated(EnumType.STRING) @JdbcTypeCode(SqlTypes.VARCHAR) @Column(name="relation_to_head",nullable=false,length=20) public Relation relation;
}
