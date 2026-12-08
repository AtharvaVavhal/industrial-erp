package com.industrialerp.masters.repository;

import com.industrialerp.masters.dto.LookupResponse;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

/** One repository for the thirteen (id, name, optional parent) tables, instead of thirteen entities. */
@Repository
public class LookupRepository {

    private final JdbcClient jdbc;

    public LookupRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<LookupResponse> findAll(LookupType type, Integer parentId) {
        boolean filtered = parentId != null && type.parentColumn() != null;
        var statement = jdbc.sql(select(type)
                + (filtered ? " where " + type.parentColumn() + " = ?" : "")
                + " order by " + type.nameColumn());
        if (filtered) {
            statement = statement.param(parentId);
        }
        return statement.query(LookupRepository::map).list();
    }

    public Optional<LookupResponse> findById(LookupType type, Integer id) {
        return jdbc.sql(select(type) + " where id = ?").param(id).query(LookupRepository::map).optional();
    }

    public boolean exists(LookupType type, String name, Integer parentId) {
        String sql = "select count(*) from " + type.table() + " where " + type.nameColumn() + " = ?";
        var statement = type.parentColumn() == null
                ? jdbc.sql(sql).param(name)
                : jdbc.sql(sql + " and " + type.parentColumn() + " = ?").param(name).param(parentId);
        return statement.query(Long.class).single() > 0;
    }

    public int insert(LookupType type, String name, Integer parentId) {
        var keys = new GeneratedKeyHolder();
        var statement = type.parentColumn() == null
                ? jdbc.sql("insert into " + type.table() + " (" + type.nameColumn() + ") values (?)").param(name)
                : jdbc.sql("insert into " + type.table() + " (" + type.nameColumn() + ", " + type.parentColumn()
                        + ") values (?, ?)").param(name).param(parentId);
        statement.update(keys);
        return keys.getKey().intValue();
    }

    private static String select(LookupType type) {
        String parent = type.parentColumn() == null ? "null" : type.parentColumn();
        return "select id, " + type.nameColumn() + " as name, " + parent + " as parent_id from " + type.table();
    }

    private static LookupResponse map(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new LookupResponse(rs.getInt("id"), rs.getString("name"), rs.getObject("parent_id", Integer.class));
    }
}
