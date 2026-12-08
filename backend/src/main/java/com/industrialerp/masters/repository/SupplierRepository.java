package com.industrialerp.masters.repository;

import com.industrialerp.masters.dto.Option;
import com.industrialerp.masters.entity.Supplier;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface SupplierRepository extends JpaRepository<Supplier, Integer> {

    boolean existsBySuppCodeIgnoreCase(String suppCode);

    boolean existsBySuppCodeIgnoreCaseAndIdNot(String suppCode, Integer id);

    Page<Supplier> findBySuppCodeContainingIgnoreCaseOrSuppNameContainingIgnoreCase(String code, String name, Pageable pageable);

    @Query("select new com.industrialerp.masters.dto.Option(s.id, s.suppCode, s.suppName) from Supplier s order by s.suppCode")
    List<Option> options();
}
