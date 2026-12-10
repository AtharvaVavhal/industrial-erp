package com.industrialerp.masters;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Runs against the configured MySQL database with real commits, so rollback behaviour is genuine.
 * Every row it creates carries a per-run "ZZT-" code and is removed afterwards.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(CsrfByDefault.class)
@WithMockUser(roles = "ADMIN")
class MasterApiIntegrationTest {

    private final String run = "ZZT-" + UUID.randomUUID().toString().substring(0, 8);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    @AfterEach
    void cleanUp() {
        String like = run + "%";
        jdbc.sql("delete from item_master where item_code like ?").param(like).update();
        jdbc.sql("delete from customer_master where cust_code like ?").param(like).update();
        jdbc.sql("delete from supplier_master where supp_code like ?").param(like).update();
        jdbc.sql("delete from sub_category where name like ?").param(like).update();
        jdbc.sql("delete from category where name like ?").param(like).update();
        jdbc.sql("delete from branch where name like ?").param(like).update();
    }

    @Test
    void staleUpdateIsRefusedAndKeepsTheOtherSave() throws Exception {
        int supplier = supplier("V1");
        String created = post("/api/items", "{\"itemCode\":\"%s-V\",\"itemName\":\"Versioned\"}".formatted(run))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String url = "/api/items/" + JsonPath.read(created, "$.id");
        String opened = "{\"version\":%d,\"itemCode\":\"%s-V\",\"itemName\":\"Versioned\",\"supplierIds\":[%s]}";

        // Only the mappings differ, which must still count as a change.
        putAs(url, opened.formatted(0, run, supplier)).andExpect(status().isOk());
        putAs(url, opened.formatted(0, run, "")).andExpect(status().isConflict());
        mvc.perform(get(url)).andExpect(jsonPath("$.suppliers.length()").value(1));
        putAs(url, "{\"itemCode\":\"%s-V\",\"itemName\":\"No version\"}".formatted(run))
                .andExpect(status().isBadRequest());

        // A mapping removed through the mapping API also makes an open form stale.
        String current = mvc.perform(get(url)).andReturn().getResponse().getContentAsString();
        int version = JsonPath.read(current, "$.version");
        int mapping = JsonPath.read(current, "$.suppliers[0].mappingId");
        mvc.perform(delete("/api/mappings/suppliers/" + mapping)).andExpect(status().isNoContent());
        putAs(url, opened.formatted(version, run, supplier)).andExpect(status().isConflict());
    }

    @Test
    void itemSavesWithBothMappingsAndUpdatesThem() throws Exception {
        int customer = customer("C1");
        int supplier = supplier("S1");
        int item = id(post("/api/items", """
                {"itemCode":"%s-I1","itemName":"Bolt","gstRate":18,"customerIds":[%d],"supplierIds":[%d]}
                """.formatted(run, customer, supplier))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customers[0].id").value(customer))
                .andExpect(jsonPath("$.suppliers[0].id").value(supplier)));

        // Omitted list stays as it was; an empty list clears.
        put("/api/items/" + item, """
                {"itemCode":"%s-I1","itemName":"Bolt M8","customerIds":[]}
                """.formatted(run))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemName").value("Bolt M8"))
                .andExpect(jsonPath("$.customers").isEmpty())
                .andExpect(jsonPath("$.suppliers[0].id").value(supplier));

        mvc.perform(delete("/api/items/" + item)).andExpect(status().isNoContent());
        assertThat(count("select count(*) from item_supplier_mapping where item_id = " + item)).isZero();
    }

    @Test
    void failedMappingRollsBackTheItem() throws Exception {
        post("/api/items", """
                {"itemCode":"%s-I2","itemName":"Nut","customerIds":[%d],"supplierIds":[999999999]}
                """.formatted(run, customer("C2"))).andExpect(status().isBadRequest());

        assertThat(count("select count(*) from item_master where item_code = '" + run + "-I2'")).isZero();
    }

    @Test
    void duplicatesAreRejected() throws Exception {
        int customer = customer("C3");
        int supplier = supplier("S3");
        int item = id(post("/api/items", """
                {"itemCode":"%s-I3","itemName":"Washer"}
                """.formatted(run)).andExpect(status().isCreated()));

        post("/api/items", """
                {"itemCode":"  %s-i3 ","itemName":"Same code, other case"}
                """.formatted(run)).andExpect(status().isConflict());
        post("/api/customers", """
                {"custCode":"%s-C3","custName":"Again"}
                """.formatted(run)).andExpect(status().isConflict());
        post("/api/suppliers", """
                {"suppCode":"%s-S3","suppName":"Again"}
                """.formatted(run)).andExpect(status().isConflict());

        String customerPair = "{\"itemId\":%d,\"customerId\":%d}".formatted(item, customer);
        post("/api/mappings/customers", customerPair).andExpect(status().isCreated());
        post("/api/mappings/customers", customerPair).andExpect(status().isConflict());
        String supplierPair = "{\"itemId\":%d,\"supplierId\":%d}".formatted(item, supplier);
        post("/api/mappings/suppliers", supplierPair).andExpect(status().isCreated());
        post("/api/mappings/suppliers", supplierPair).andExpect(status().isConflict());

        put("/api/items/" + item, """
                {"itemCode":"%s-I3","itemName":"Washer","customerIds":[%d,%d]}
                """.formatted(run, customer, customer)).andExpect(status().isConflict());

        mvc.perform(delete("/api/customers/" + customer)).andExpect(status().isConflict());
        mvc.perform(delete("/api/suppliers/" + supplier)).andExpect(status().isConflict());
    }

    @Test
    void invalidInputIsReported() throws Exception {
        post("/api/items", "{\"itemCode\":\"   \",\"gstRate\":101,\"sellingPrice\":-1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.itemCode").exists())
                .andExpect(jsonPath("$.errors.itemName").exists())
                .andExpect(jsonPath("$.errors.gstRate").exists())
                .andExpect(jsonPath("$.errors.sellingPrice").exists());
        post("/api/suppliers", """
                {"suppCode":"%s-S4","suppName":"x","mobile":"12ab","emailId":"nope"}
                """.formatted(run))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.mobile").exists())
                .andExpect(jsonPath("$.errors.emailId").exists());
        post("/api/items", """
                {"itemCode":"%s-I4","itemName":"x","unitId":999999999}
                """.formatted(run)).andExpect(status().isBadRequest());
        mvc.perform(get("/api/items/999999999")).andExpect(status().isNotFound());
        mvc.perform(get("/api/lookups/nonsense")).andExpect(status().isNotFound());
        mvc.perform(get("/api/items/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void lookupsCanBeAddedAndRespectTheirHierarchy() throws Exception {
        int category = id(post("/api/lookups/categories", "{\"name\":\"%s-A\"}".formatted(run))
                .andExpect(status().isCreated()));
        int other = id(post("/api/lookups/categories", "{\"name\":\"%s-B\"}".formatted(run))
                .andExpect(status().isCreated()));
        int sub = id(post("/api/lookups/sub-categories",
                "{\"name\":\"%s-sub\",\"parentId\":%d}".formatted(run, category))
                .andExpect(status().isCreated()));

        post("/api/lookups/categories", "{\"name\":\"%s-A\"}".formatted(run)).andExpect(status().isConflict());
        post("/api/lookups/sub-categories", "{\"name\":\"x\"}").andExpect(status().isBadRequest());
        post("/api/items", """
                {"itemCode":"%s-I6","itemName":"x","categoryId":%d,"subCategoryId":%d}
                """.formatted(run, other, sub)).andExpect(status().isBadRequest());
        post("/api/items", """
                {"itemCode":"%s-I7","itemName":"x","subCategoryId":%d}
                """.formatted(run, sub))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categoryId").value(category));
    }

    @Test
    void lookupNamesFillTextColumns() throws Exception {
        int state = jdbc.sql("select id from state where name = 'Maharashtra'").query(Integer.class).single();
        post("/api/customers", """
                {"custCode":"%s-C5","custName":"Lookup","stateId":%d,"remarks":"long text","pinCode":"001234"}
                """.formatted(run, state))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.state").value("Maharashtra"))
                .andExpect(jsonPath("$.country").value("India"))
                .andExpect(jsonPath("$.countryId").isNumber())
                .andExpect(jsonPath("$.pinCode").value("001234"))
                .andExpect(jsonPath("$.systemEntryDate").exists());
    }

    @Test
    void typedBranchTextIsNotOverwritten() throws Exception {
        int branch = id(post("/api/lookups/branches", "{\"name\":\"%s-HQ\"}".formatted(run))
                .andExpect(status().isCreated()));
        post("/api/customers", """
                {"custCode":"%s-C8","custName":"x","branch":"Pune Plant","branchId":%d}
                """.formatted(run, branch))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.branch").value("Pune Plant"))
                .andExpect(jsonPath("$.loginBranch").value(run + "-HQ"));
    }

    @Test
    void moneyKeepsEveryDigit() throws Exception {
        int item = id(post("/api/items", """
                {"itemCode":"%s-I8","itemName":"x","purchaseCost":99999999999999.99,"sellingPrice":"999999999999999999.99"}
                """.formatted(run))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.purchaseCost").value("99999999999999.99"))
                .andExpect(jsonPath("$.sellingPrice").value("999999999999999999.99")));
        mvc.perform(get("/api/items/" + item))
                .andExpect(jsonPath("$.purchaseCost").value("99999999999999.99"))
                .andExpect(jsonPath("$.sellingPrice").value("999999999999999999.99"));
        post("/api/items", """
                {"itemCode":"%s-I9","itemName":"x","purchaseCost":"1000000000000000000","sellingPrice":"1.001"}
                """.formatted(run))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.purchaseCost").exists())
                .andExpect(jsonPath("$.errors.sellingPrice").exists());
    }

    @Test
    void invisibleTextIsBlankButUnicodeTextIsKept() throws Exception {
        for (String invisible : new String[] {"\\u00a0", "\\u200b", "\\u2007\\u3000", "\\ufeff", "\\u3164"}) {
            post("/api/items", "{\"itemCode\":\"%s\",\"itemName\":\"%s\"}".formatted(invisible, invisible))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.itemCode").exists())
                    .andExpect(jsonPath("$.errors.itemName").exists());
        }
        post("/api/items", """
                {"itemCode":"\\u00a0%s-U ","itemName":"\\u0915\\u094d\\u200d Caf\\u00e9\\u00a0M8","material":"\\u200b"}
                """.formatted(run))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.itemCode").value(run + "-U"))
                .andExpect(jsonPath("$.itemName").value("क्‍ Café M8"))
                .andExpect(jsonPath("$.material").doesNotExist());
    }

    @Test
    void emailRuleMatchesTheForm() throws Exception {
        int n = 0;
        for (String bad : new String[] {"plain", "a@", "a b@c.com", "a..b@c.com", ".a@c.com", "a(1)@c.com",
                "a@-b.com", "a@b.com."}) {
            post("/api/customers", "{\"custCode\":\"%s-E%d\",\"custName\":\"x\",\"emailId\":\"%s\"}".formatted(run, n++, bad))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.emailId").value("must be a valid email address"));
        }
        for (String good : new String[] {"a@b.com", "a.b+c@d-e.co.in", "a@b", ""}) {
            post("/api/suppliers", "{\"suppCode\":\"%s-E%d\",\"suppName\":\"x\",\"emailId\":\"%s\"}".formatted(run, n++, good))
                    .andExpect(status().isCreated());
        }
    }

    @Test
    void autoFilledBranchFollowsLoginBranchAndTypedBranchStays() throws Exception {
        int first = id(post("/api/lookups/branches", "{\"name\":\"%s-B1\"}".formatted(run)));
        int second = id(post("/api/lookups/branches", "{\"name\":\"%s-B2\"}".formatted(run)));
        String body = "{\"custCode\":\"%s-C9\",\"custName\":\"x\",\"branch\":%s,\"branchId\":%s}";
        int customer = id(post("/api/customers", body.formatted(run, null, first))
                .andExpect(jsonPath("$.branch").value(run + "-B1")));
        String url = "/api/customers/" + customer;

        put(url, body.formatted(run, quoted(run + "-B1"), second))
                .andExpect(jsonPath("$.branch").value(run + "-B2"));
        put(url, body.formatted(run, quoted(run + "-B2"), null))
                .andExpect(jsonPath("$.branch").doesNotExist())
                .andExpect(jsonPath("$.loginBranch").doesNotExist());
        put(url, body.formatted(run, quoted("Pune Plant"), first))
                .andExpect(jsonPath("$.branch").value("Pune Plant"));
        put(url, body.formatted(run, quoted("Pune Plant"), second))
                .andExpect(jsonPath("$.branch").value("Pune Plant"))
                .andExpect(jsonPath("$.loginBranch").value(run + "-B2"));
    }

    @Test
    void malformedIdsAreRejected() throws Exception {
        for (String bad : new String[] {"1.5", "1.0", "\"1.5\"", "\"abc\"", "99999999999", "true"}) {
            post("/api/items", "{\"itemCode\":\"%s-ID\",\"itemName\":\"x\",\"unitId\":%s}".formatted(run, bad))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.unitId").exists());
        }
        post("/api/items", "{\"itemCode\":\"%s-ID\",\"itemName\":\"x\",\"customerIds\":[1.5]}".formatted(run))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerIds").exists());
        post("/api/mappings/suppliers", "{\"itemId\":1.5,\"supplierId\":1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.itemId").exists());
        assertThat(count("select count(*) from item_master where item_code = '" + run + "-ID'")).isZero();
    }

    private static String quoted(String value) {
        return "\"" + value + "\"";
    }

    private int customer(String suffix) throws Exception {
        return id(post("/api/customers", "{\"custCode\":\"%s-%s\",\"custName\":\"Cust\"}".formatted(run, suffix))
                .andExpect(status().isCreated()));
    }

    private int supplier(String suffix) throws Exception {
        return id(post("/api/suppliers", "{\"suppCode\":\"%s-%s\",\"suppName\":\"Supp\"}".formatted(run, suffix))
                .andExpect(status().isCreated()));
    }

    private ResultActions post(String url, String body) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** Updates must name the version they are based on, so this sends the current one. */
    private ResultActions put(String url, String body) throws Exception {
        String current = mvc.perform(get(url)).andReturn().getResponse().getContentAsString();
        Integer version = JsonPath.read(current, "$.version");
        return putAs(url, body.replaceFirst("\\{", "{\"version\":" + version + ","));
    }

    private ResultActions putAs(String url, String body) throws Exception {
        return mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(url)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static int id(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private long count(String sql) {
        return jdbc.sql(sql).query(Long.class).single();
    }
}
