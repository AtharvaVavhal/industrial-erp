package com.industrialerp.masters.repository;

import com.industrialerp.masters.dto.MappingResponse;
import com.industrialerp.masters.dto.PartnerRef;
import com.industrialerp.masters.entity.ItemSupplierMapping;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemSupplierMappingRepository extends JpaRepository<ItemSupplierMapping, Integer> {

    String VIEW = """
            select new com.industrialerp.masters.dto.MappingResponse(
                m.id, i.id, i.itemCode, i.itemName, p.id, p.suppCode, p.suppName, m.createdAt)
            from ItemSupplierMapping m
            join Item i on i.id = m.itemId
            join Supplier p on p.id = m.supplierId
            """;

    String FILTER = """
            where (:itemId is null or m.itemId = :itemId)
              and (:partnerId is null or m.supplierId = :partnerId)
              and (locate(lower(:q), lower(i.itemCode)) > 0 or locate(lower(:q), lower(i.itemName)) > 0
                or locate(lower(:q), lower(p.suppCode)) > 0 or locate(lower(:q), lower(p.suppName)) > 0)
            """;

    @Query(value = VIEW + FILTER + " order by m.id desc",
            countQuery = "select count(m) from ItemSupplierMapping m join Item i on i.id = m.itemId "
                    + "join Supplier p on p.id = m.supplierId " + FILTER)
    Page<MappingResponse> search(@Param("itemId") Integer itemId, @Param("partnerId") Integer partnerId,
            @Param("q") String q, Pageable pageable);

    @Query(VIEW + " where m.id = :id")
    MappingResponse view(@Param("id") Integer id);

    @Query("""
            select new com.industrialerp.masters.dto.PartnerRef(m.id, p.id, p.suppCode, p.suppName)
            from ItemSupplierMapping m join Supplier p on p.id = m.supplierId
            where m.itemId = :itemId order by m.id
            """)
    List<PartnerRef> partnersOf(@Param("itemId") Integer itemId);

    List<ItemSupplierMapping> findByItemId(Integer itemId);

    boolean existsByItemIdAndSupplierId(Integer itemId, Integer supplierId);

    long countBySupplierId(Integer supplierId);
}
