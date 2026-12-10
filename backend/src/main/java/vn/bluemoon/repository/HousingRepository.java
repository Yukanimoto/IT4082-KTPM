package vn.bluemoon.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.*;
import vn.bluemoon.tenant.TenantContext;

@Repository
public class HousingRepository {
    private static final Set<String> TABLES = Set.of("apartments", "households", "residents", "household_members", "population_changes", "temporary_residences");
    private final JdbcTemplate jdbc;
    public HousingRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    private String table(String table) {
        if (!TABLES.contains(table)) throw new IllegalArgumentException("Unknown resource");
        return table;
    }
    private String tenantWhere() { return TenantContext.currentBuildingId() == null ? "" : " AND building_id=" + TenantContext.currentBuildingId(); }
    public List<Map<String,Object>> list(String table) { return jdbc.queryForList("SELECT * FROM " + table(table) + " WHERE 1=1" + tenantWhere() + " ORDER BY id DESC"); }
    public Map<String,Object> get(String table, long id) { return jdbc.queryForMap("SELECT * FROM " + table(table) + " WHERE id=?" + tenantWhere(), id); }
    public Map<String,Object> lock(String table, long id) { return jdbc.queryForMap("SELECT * FROM " + table(table) + " WHERE id=?" + tenantWhere() + " FOR UPDATE", id); }
    public int count(String sql, Object... args) { return jdbc.queryForObject(sql, Integer.class, args); }
    public void execute(String sql, Object... args) { jdbc.update(sql,args); }
    // Column names are supplied exclusively by service allowlists, never from a request.
    public long save(String table, Long id, LinkedHashMap<String,Object> values) {
        Long buildingId = TenantContext.currentBuildingId();
        if (buildingId != null && id == null) values.put("building_id", buildingId);
        String names = String.join(",",values.keySet());
        if (id == null) {
            jdbc.update("INSERT INTO " + table(table) + " (" + names + ") VALUES (" + String.join(",",Collections.nCopies(values.size(),"?")) + ")", values.values().toArray());
            return jdbc.queryForObject("SELECT LAST_INSERT_ID()",Long.class);
        }
        List<Object> args = new ArrayList<>(values.values()); args.add(id);
        jdbc.update("UPDATE " + table(table) + " SET " + String.join(",",values.keySet().stream().map(k -> k+"=?").toList()) + " WHERE id=?" + tenantWhere(),args.toArray());
        return id;
    }
    public void delete(String table,long id) { jdbc.update("DELETE FROM " + table(table) + " WHERE id=?" + tenantWhere(),id); }
}