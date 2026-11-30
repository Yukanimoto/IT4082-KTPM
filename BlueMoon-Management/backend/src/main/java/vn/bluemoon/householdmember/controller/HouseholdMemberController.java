package vn.bluemoon.householdmember.controller;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import vn.bluemoon.householdmember.dto.MemberDto.*;
import vn.bluemoon.householdmember.service.HouseholdMemberService;
@RestController
@RequestMapping("/api/household-members")
public class HouseholdMemberController {
    private final HouseholdMemberService service;
    public HouseholdMemberController(HouseholdMemberService service) { this.service=service; }
    @GetMapping public List<View> list(@RequestParam Long householdId,@RequestParam(defaultValue="") String keyword) { return service.list(householdId,keyword); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public View create(@Valid @RequestBody Create data) { return service.create(data); }
    @PutMapping("/{id}") public View update(@PathVariable Long id,@Valid @RequestBody Update data) { return service.update(id,data); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id) { service.delete(id); }
    @GetMapping("/households") public List<Option> households() { return service.householdOptions(); }
    @GetMapping("/available-residents") public List<Option> residents() { return service.residentOptions(); }
}
