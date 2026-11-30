package vn.bluemoon.householdmember.dto;
import jakarta.validation.constraints.*;
import vn.bluemoon.householdmember.entity.Relation;
public class MemberDto {
    public record Create(@NotNull @Positive Long householdId,@NotNull @Positive Long residentId,@NotNull Relation relation) {}
    public record Update(@NotNull Relation relation) {}
    public record View(Long id,Long householdId,String householdCode,Long residentId,String residentName,Relation relation) {}
    public record Option(Long id,String label) {}
}
