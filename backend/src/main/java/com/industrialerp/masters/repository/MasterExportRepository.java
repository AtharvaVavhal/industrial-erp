package com.industrialerp.masters.repository;

import com.industrialerp.masters.dto.ExportTable;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class MasterExportRepository {

    private final JdbcTemplate jdbc;

    public MasterExportRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public ExportTable items(String term) {
        return query("""
                select i.id as 'ID', i.item_code as 'Item Code', i.item_name as 'Item Name',
                    i.material as 'Material', i.item_type as 'Item Type', i.item_sub_type as 'Item Sub Type',
                    i.color as 'Colour', i.uom as 'Unit (UOM)', i.hsn_code as 'HSN Code',
                    i.gst_rate as 'GST Rate (%)', i.purchase_cost as 'Purchase Cost', i.selling_price as 'Selling Price',
                    i.username as 'User', i.login_branch as 'Login Branch', i.raw_material as 'Raw Material',
                    i.drawing_no as 'Drawing No', i.specification as 'Specification',
                    i.system_entry_date as 'System Entry Date',
                    i.category_id as 'Category ID', c.name as 'Category',
                    i.sub_category_id as 'Sub Category ID', sc.name as 'Sub Category',
                    i.manufacturer_id as 'Manufacturer ID', m.name as 'Manufacturer',
                    i.colour_id as 'Colour ID', i.unit_id as 'Unit ID',
                    i.user_id as 'User ID', i.branch_id as 'Login Branch ID'
                from item_master i
                left join category c on c.id = i.category_id
                left join sub_category sc on sc.id = i.sub_category_id
                left join manufacturer m on m.id = i.manufacturer_id
                """ + filter("i", "item_code", "item_name"), term);
    }

    public ExportTable customers(String term) {
        return query(partyColumns("cust") + """
                    , p.customer_type_id as 'Customer Type ID', t.name as 'Customer Type',
                    p.consignee_id as 'Consignee ID', c.name as 'Consignee'
                from customer_master p
                left join customer_type t on t.id = p.customer_type_id
                left join consignee c on c.id = p.consignee_id
                """ + filter("p", "cust_code", "cust_name"), term);
    }

    public ExportTable suppliers(String term) {
        return query(partyColumns("supp") + """
                    , p.supp_type_id as 'Supplier Type ID', t.name as 'Supplier Type'
                from supplier_master p
                left join supplier_type t on t.id = p.supp_type_id
                """ + filter("p", "supp_code", "supp_name"), term);
    }

    public ExportTable customerMappings(String term) {
        return query(mappingColumns("cust", "Customer") + """
                from item_customer_mapping m
                join item_master i on i.id = m.item_id
                join customer_master p on p.id = m.customer_id
                """ + filter("i", "item_code", "item_name") + ", p.cust_code", term);
    }

    public ExportTable supplierMappings(String term) {
        return query(mappingColumns("supp", "Supplier") + """
                from item_supplier_mapping m
                join item_master i on i.id = m.item_id
                join supplier_master p on p.id = m.supplier_id
                """ + filter("i", "item_code", "item_name") + ", p.supp_code", term);
    }

    private static String partyColumns(String prefix) {
        String label = prefix.equals("cust") ? "Customer" : "Supplier";
        return "select p.id as 'ID', p." + prefix + "_code as '" + label + " Code', p." + prefix
                + "_name as '" + label + " Name', " + """
                    p.contact_person as 'Contact Person', p.branch as 'Branch',
                    p.address1 as 'Address 1', p.address2 as 'Address 2', p.city as 'City',
                    p.state as 'State', p.country as 'Country', p.pin_code as 'PIN Code',
                    p.email_id as 'Email ID', p.telephone as 'Telephone', p.mobile as 'Mobile',
                    p.fax as 'Fax', p.website as 'Website', p.gstin as 'GSTIN', p.remarks as 'Remarks',
                    p.username as 'Login User', p.login_branch as 'Login Branch',
                    p.system_entry_date as 'System Entry Date',
                    p.city_id as 'City ID', p.state_id as 'State ID', p.country_id as 'Country ID',
                    p.branch_id as 'Login Branch ID', p.login_user_id as 'Login User ID'
                """;
    }

    private static String mappingColumns(String prefix, String label) {
        return """
                select m.id as 'Mapping ID', i.id as 'Item ID', i.item_code as 'Item Code',
                    i.item_name as 'Item Name',
                """ + " p.id as '" + label + " ID', p." + prefix + "_code as '" + label + " Code', p."
                + prefix + "_name as '" + label + " Name', m.created_at as 'Created At' ";
    }

    /** Literal substring matching, like the list's ContainingIgnoreCase query (%, _ and \\ stay literal). */
    private static String filter(String alias, String code, String name) {
        return " where (locate(lower(?), lower(" + alias + "." + code + ")) > 0"
                + " or locate(lower(?), lower(" + alias + "." + name + ")) > 0)"
                + " order by " + alias + "." + code;
    }

    private ExportTable query(String sql, String term) {
        // Identifiers above are fixed application constants. Search input is always bound.
        return jdbc.query(sql, rs -> {
            var meta = rs.getMetaData();
            List<String> headings = new ArrayList<>();
            for (int i = 1; i <= meta.getColumnCount(); i++) headings.add(meta.getColumnLabel(i));
            List<List<Object>> rows = new ArrayList<>();
            while (rs.next()) {
                List<Object> row = new ArrayList<>();
                for (int i = 1; i <= headings.size(); i++) row.add(rs.getObject(i));
                rows.add(row);
            }
            return new ExportTable(headings, rows);
        }, term, term);
    }
}
