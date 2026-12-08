package com.industrialerp.masters.repository;

import com.industrialerp.masters.dto.MappingResponse;
import com.industrialerp.masters.dto.PartnerRef;
import com.industrialerp.masters.entity.ItemCustomerMapping;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemCustomerMappingRepository extends JpaRepository<ItemCustomerMapping, Integer> {

    String VIEW = """
            select new com.industrialerp.masters.dto.MappingResponse(
                m.id, i.id, i.itemCode, i.itemName, p.id, p.custCode, p.custName, m.createdAt)
            from ItemCustomerMapping m
            join Item i on i.id = m.itemId
            join Customer p on p.id = m.customerId
            """;

    String FILTER = """
            where (:itemId is null or m.itemId = :itemId)
              and (:partnerId is null or m.customerId = :partnerId)
              and (locate(lower(:q), lower(i.itemCode)) > 0 or locate(lower(:q), lower(i.itemName)) > 0
                or locate(lower(:q), lower(p.custCode)) > 0 or locate(lower(:q), lower(p.custName)) > 0)
            """;

    @Query(value = VIEW + FILTER + " order by m.id desc",
            countQuery = "select count(m) from ItemCustomerMapping m join Item i on i.id = m.itemId "
                    + "join Customer p on p.id = m.customerId " + FILTER)
    Page<MappingResponse> search(@Param("itemId") Integer itemId, @Param("partnerId") Integer partnerId,
            @Param("q") String q, Pageable pageable);

    @Query(VIEW + " where m.id = :id")
    MappingResponse view(@Param("id") Integer id);

    @Query("""
            select new com.industrialerp.masters.dto.PartnerRef(m.id, p.id, p.custCode, p.custName)
            from ItemCustomerMapping m join Customer p on p.id = m.customerId
            where m.itemId = :itemId order by m.id
            """)
    List<PartnerRef> partnersOf(@Param("itemId") Integer itemId);

    List<ItemCustomerMapping> findByItemId(Integer itemId);

    boolean existsByItemIdAndCustomerId(Integer itemId, Integer customerId);

    long countByCustomerId(Integer customerId);
}
