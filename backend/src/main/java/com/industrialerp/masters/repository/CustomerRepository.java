package com.industrialerp.masters.repository;

import com.industrialerp.masters.dto.Option;
import com.industrialerp.masters.entity.Customer;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CustomerRepository extends JpaRepository<Customer, Integer> {

    boolean existsByCustCodeIgnoreCase(String custCode);

    boolean existsByCustCodeIgnoreCaseAndIdNot(String custCode, Integer id);

    Page<Customer> findByCustCodeContainingIgnoreCaseOrCustNameContainingIgnoreCase(String code, String name, Pageable pageable);

    @Query("select new com.industrialerp.masters.dto.Option(c.id, c.custCode, c.custName) from Customer c order by c.custCode")
    List<Option> options();
}
