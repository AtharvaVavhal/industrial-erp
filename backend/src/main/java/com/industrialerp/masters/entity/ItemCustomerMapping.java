package com.industrialerp.masters.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "item_customer_mapping")
public class ItemCustomerMapping {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "item_id", nullable = false, updatable = false)
    private Integer itemId;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private Integer customerId;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    protected ItemCustomerMapping() {
    }

    public ItemCustomerMapping(Integer itemId, Integer customerId) {
        this.itemId = itemId;
        this.customerId = customerId;
    }

    public Integer getId() {
        return id;
    }

    public Integer getItemId() {
        return itemId;
    }

    public Integer getCustomerId() {
        return customerId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
