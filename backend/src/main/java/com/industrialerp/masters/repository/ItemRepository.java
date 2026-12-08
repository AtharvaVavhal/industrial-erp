package com.industrialerp.masters.repository;

import com.industrialerp.masters.dto.Option;
import com.industrialerp.masters.entity.Item;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ItemRepository extends JpaRepository<Item, Integer> {

    boolean existsByItemCodeIgnoreCase(String itemCode);

    boolean existsByItemCodeIgnoreCaseAndIdNot(String itemCode, Integer id);

    Page<Item> findByItemCodeContainingIgnoreCaseOrItemNameContainingIgnoreCase(String code, String name, Pageable pageable);

    @Query("select new com.industrialerp.masters.dto.Option(i.id, i.itemCode, i.itemName) from Item i order by i.itemCode")
    List<Option> options();

    List<Item> findTop5ByOrderByIdDesc();
}
