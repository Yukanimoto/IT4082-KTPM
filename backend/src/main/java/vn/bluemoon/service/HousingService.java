package vn.bluemoon.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.bluemoon.repository.HousingRepository;
import vn.bluemoon.exception.BusinessException;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.*;

@Service
public class HousingService {
    private final HousingRepository repo;
    private static final Map<String,String> RESOURCES=Map.of("apartments","apartments","households","households","residents","residents","members","household_members","changes","population_changes","temporary","temporary_residences");
    public HousingService(HousingRepository repo) { this.repo=repo; }
    private String table(String resource) { String t=RESOURCES.get(resource); if(t==null) throw new BusinessException("Loại dữ liệu không hợp lệ."); return t; }
    public List<Map<String,Object>> list(String resource) { return repo.list(table(resource)); }
    public Map<String,Object> detail(String resource,long id) { return repo.get(table(resource),id); }
    private String text(Map<String,Object> r,String key,int max,boolean required) {
        String s=Objects.toString(r.get(key),"").trim();
        if((required && s.isEmpty()) || s.length()>max) throw new BusinessException("Trường "+key+" không hợp lệ.");
        return s;
    }
    private long number(Map<String,Object> r,String k) { try { long n=new BigDecimal(text(r,k,20,true)).longValueExact(); if(n<=0) throw new ArithmeticException(); return n; } catch(RuntimeException e) { throw new BusinessException("Trường "+k+" phải là số nguyên dương."); } }
    private LocalDate date(Map<String,Object> r,String k) { try { return LocalDate.parse(text(r,k,10,true)); } catch(RuntimeException e) { throw new BusinessException("Ngày "+k+" không hợp lệ."); } }
    private String option(Map<String,Object> r,String k,String... options) { String s=text(r,k,50,true); if(!Arrays.asList(options).contains(s)) throw new BusinessException("Giá trị "+k+" không hợp lệ."); return s; }
    private String phone(Map<String,Object> r) { String s=text(r,"phone",15,false); if(!s.isEmpty()&&!s.matches("0[0-9]{9,10}")) throw new BusinessException("Số điện thoại phải có 10 hoặc 11 chữ số."); return s.isEmpty()?null:s; }
    private void unique(String table,String column,String value,Long id) { if(repo.count("SELECT COUNT(*) FROM "+table+" WHERE "+column+"=? AND id<>?",value,id==null?0:id)>0) throw new BusinessException("Dữ liệu "+column+" đã tồn tại."); }
    private LinkedHashMap<String,Object> fields(Object... pairs) { LinkedHashMap<String,Object> m=new LinkedHashMap<>(); for(int i=0;i<pairs.length;i+=2) m.put((String)pairs[i],pairs[i+1]); return m; }
    private void activeHouse(long id) { if(!"ACTIVE".equals(repo.lock("households",id).get("status"))) throw new BusinessException("Hộ gia đình không còn cư trú."); }
    @Transactional
    public Map<String,Object> save(String resource,Long id,Map<String,Object> r) {
        String t=table(resource); Map<String,Object> old=id==null?null:repo.lock(t,id);
        LinkedHashMap<String,Object> v;
        switch(resource) {
            case "apartments" -> {
                String code=text(r,"apartment_code",20,true); unique(t,"apartment_code",code,id);
                long floor=number(r,"floor"); BigDecimal area;
                try { area=new BigDecimal(text(r,"area",10,true)); } catch(RuntimeException e) { throw new BusinessException("Diện tích không hợp lệ."); }
                if(floor>200||area.signum()<=0||area.compareTo(new BigDecimal("9999.99"))>0||area.scale()>2) throw new BusinessException("Tầng hoặc diện tích không hợp lệ.");
                String status=option(r,"status","VACANT","OCCUPIED","MAINTENANCE");
                if(id!=null && repo.count("SELECT COUNT(*) FROM households WHERE apartment_id=? AND status='ACTIVE'",id)>0 && !status.equals("OCCUPIED")) throw new BusinessException("Căn hộ đang có hộ cư trú.");
                v=fields("apartment_code",code,"floor",floor,"area",area,"room_type",text(r,"room_type",50,true),"status",status);
            }
            case "households" -> {
                String code=text(r,"household_code",20,true); unique(t,"household_code",code,id);
                long apartment=number(r,"apartment_id"); Map<String,Object> a=repo.lock("apartments",apartment);
                String status=option(r,"status","ACTIVE","MOVED_OUT");
                if(status.equals("ACTIVE") && ("MAINTENANCE".equals(a.get("status")) || repo.count("SELECT COUNT(*) FROM households WHERE apartment_id=? AND status='ACTIVE' AND id<>?",apartment,id==null?0:id)>0)) throw new BusinessException("Căn hộ không khả dụng hoặc đã có hộ ACTIVE.");
                String owner=text(r,"owner_name",100,true);
                if(id!=null && repo.count("SELECT COUNT(*) FROM residents WHERE household_id=? AND relation_to_owner='Chủ hộ' AND full_name<>?",id,owner)>0) throw new BusinessException("Tên chủ hộ phải khớp thành viên chủ hộ.");
                v=fields("household_code",code,"apartment_id",apartment,"owner_name",owner,"phone",phone(r),"move_in_date",date(r,"move_in_date"),"status",status);
            }
            case "residents" -> {
                long household=number(r,"household_id"); activeHouse(household);
                if(old!=null && ((Number)old.get("household_id")).longValue()!=household) throw new BusinessException("Chuyển hộ phải ghi nhận qua biến động nhân khẩu.");
                String birthValue=text(r,"date_of_birth",10,false);
                LocalDate birth=null;
                if(!birthValue.isBlank()) { try { birth=LocalDate.parse(birthValue); } catch(RuntimeException e) { throw new BusinessException("Ngày date_of_birth không hợp lệ."); } if(birth.isAfter(LocalDate.now())) throw new BusinessException("Ngày sinh không được ở tương lai."); }
                String cccd=text(r,"cccd",12,false); if(!cccd.isBlank()&&!cccd.matches("[0-9]{12}")) throw new BusinessException("CCCD phải gồm đúng 12 chữ số."); if(!cccd.isBlank()) unique(t,"cccd",cccd,id);
                String name=text(r,"full_name",100,true),relation=relation(r);
                checkOwner(household,id,name,relation);
                String gender=text(r,"gender",10,false); if(!gender.isBlank()&&!List.of("MALE","FEMALE","OTHER").contains(gender)) throw new BusinessException("Giá trị gender không hợp lệ.");
                v=fields("household_id",household,"full_name",name,"date_of_birth",birth,"gender",gender.isBlank()?null:gender,"cccd",cccd.isBlank()?null:cccd,"phone",phone(r),"relation_to_owner",relation,"residence_status",option(r,"residence_status","THUONG_TRU","TAM_TRU","TAM_VANG"));
            }
            case "members" -> {
                if(id!=null) throw new BusinessException("Quan hệ đã lưu không được ghi đè; kết thúc và tạo quan hệ mới qua biến động.");
                long resident=number(r,"resident_id"),household=number(r,"household_id");
                Map<String,Object> person=repo.lock("residents",resident); activeHouse(household);
                if(((Number)person.get("household_id")).longValue()!=household) throw new BusinessException("Cư dân thuộc hộ khác; hãy ghi nhận chuyển hộ.");
                if(repo.count("SELECT COUNT(*) FROM household_members WHERE resident_id=? AND end_date IS NULL",resident)>0) throw new BusinessException("Cư dân đã có quan hệ thành viên hiện tại.");
                String relation=relation(r); checkOwner(household,resident,person.get("full_name").toString(),relation);
                v=fields("resident_id",resident,"household_id",household,"relation_to_owner",relation,"start_date",date(r,"start_date"));
            }
            case "changes" -> {
                if(id!=null) throw new BusinessException("Lịch sử biến động không được ghi đè.");
                long resident=number(r,"resident_id"),target=number(r,"new_household_id");
                Map<String,Object> person=repo.lock("residents",resident); activeHouse(target);
                long source=((Number)person.get("household_id")).longValue();
                if(source==target) throw new BusinessException("Hộ mới phải khác hộ hiện tại.");
                if("Chủ hộ".equals(person.get("relation_to_owner"))) throw new BusinessException("Cần bàn giao vai trò chủ hộ trước khi chuyển hộ.");
                String relation=relation(r); if("Chủ hộ".equals(relation)) throw new BusinessException("Hãy thiết lập chủ hộ sau khi chuyển hộ.");
                LocalDate day=date(r,"change_date"); if(day.isAfter(LocalDate.now())) throw new BusinessException("Ngày biến động không được ở tương lai.");
                if(repo.count("SELECT COUNT(*) FROM household_members WHERE resident_id=? AND end_date IS NULL AND start_date>?",resident,day)>0) throw new BusinessException("Ngày chuyển trước ngày tham gia hộ.");
                repo.execute("UPDATE household_members SET end_date=? WHERE resident_id=? AND end_date IS NULL",day,resident);
                repo.save("household_members",null,fields("resident_id",resident,"household_id",target,"relation_to_owner",relation,"start_date",day));
                repo.execute("UPDATE residents SET household_id=?,relation_to_owner=? WHERE id=?",target,relation,resident);
                v=fields("resident_id",resident,"old_household_id",source,"new_household_id",target,"change_type","TRANSFER","change_date",day,"reason",text(r,"reason",255,true));
            }
            case "temporary" -> {
                long resident=number(r,"resident_id"); repo.lock("residents",resident);
                LocalDate from=date(r,"from_date"),to=date(r,"to_date"); if(to.isBefore(from)) throw new BusinessException("Ngày kết thúc phải từ ngày bắt đầu trở đi.");
                if(repo.count("SELECT COUNT(*) FROM temporary_residences WHERE resident_id=? AND from_date<=? AND to_date>=? AND id<>?",resident,to,from,id==null?0:id)>0) throw new BusinessException("Hồ sơ cư trú bị trùng khoảng thời gian.");
                v=fields("resident_id",resident,"type",option(r,"type","TAM_TRU","TAM_VANG"),"from_date",from,"to_date",to,"reason",text(r,"reason",255,false));
            }
            default -> throw new BusinessException("Không hỗ trợ.");
        }
        long saved=repo.save(t,id,v);
        if(resource.equals("households") && id==null) {
            repo.createInitialOwner(saved, v.get("owner_name").toString(), null, null,
                    (String)v.get("phone"), (LocalDate)v.get("move_in_date"));
        }
        if(resource.equals("households")) {
            refreshApartment(((Number)v.get("apartment_id")).longValue());
            if(old!=null) refreshApartment(((Number)old.get("apartment_id")).longValue());
        }
        if(resource.equals("residents")) {
            if(id==null) repo.save("household_members",null,fields("resident_id",saved,"household_id",v.get("household_id"),"relation_to_owner",v.get("relation_to_owner"),"start_date",LocalDate.now()));
            else repo.execute("UPDATE household_members SET relation_to_owner=? WHERE resident_id=? AND end_date IS NULL",v.get("relation_to_owner"),id);
        }
        return repo.get(t,saved);
    }
    private String relation(Map<String,Object> r) { return option(r,"relation_to_owner","Chủ hộ","Vợ","Chồng","Con","Bố","Mẹ","Anh trai","Em trai","Chị gái","Em gái","Khác"); }
    private void checkOwner(long household,Long resident,String name,String relation) {
        if(relation.equals("Chủ hộ")) {
            if(!name.equals(repo.get("households",household).get("owner_name")) || repo.count("SELECT COUNT(*) FROM residents WHERE household_id=? AND relation_to_owner='Chủ hộ' AND id<>?",household,resident==null?0:resident)>0) throw new BusinessException("Quan hệ chủ hộ mâu thuẫn hoặc đã có chủ hộ.");
        }
    }
    private void refreshApartment(long id) { repo.lock("apartments",id); repo.execute("UPDATE apartments SET status=CASE WHEN EXISTS(SELECT 1 FROM households WHERE apartment_id=? AND status='ACTIVE') THEN 'OCCUPIED' ELSE 'VACANT' END WHERE id=? AND status<>'MAINTENANCE'",id,id); }
    @Transactional public Map<String,Object> changeOwner(long householdId,long residentId) {
        activeHouse(householdId); Map<String,Object> resident=repo.lock("residents",residentId);
        if(((Number)resident.get("household_id")).longValue()!=householdId) throw new BusinessException("Cư dân không thuộc hộ gia đình này.");
        repo.changeOwner(householdId,residentId,resident.get("full_name").toString());
        return repo.get("residents",residentId);
    }
    @Transactional public void delete(String resource,long id) {
        String t=table(resource); repo.lock(t,id);
        if(resource.equals("changes")||resource.equals("members")||resource.equals("residents")||resource.equals("households")) throw new BusinessException("Dữ liệu có lịch sử: không xóa vật lý. Hãy kết thúc cư trú hoặc ghi nhận biến động.");
        if(resource.equals("apartments") && repo.count("SELECT COUNT(*) FROM households WHERE apartment_id=?",id)>0) throw new BusinessException("Không xóa căn hộ đang hoặc đã được hộ gia đình sử dụng.");
        repo.delete(t,id);
    }
}