package com.industrialerp.masters.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "item_supplier_mapping")
public class ItemSupplierMapping {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(name = "item_id", nullable = false, updatable = false)
    private Integer itemId;

    @Column(name = "supplier_id", nullable = false, updatable = false)
    private Integer supplierId;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    protected ItemSupplierMapping() {
    }

    public ItemSupplierMapping(Integer itemId, Integer supplierId) {
        this.itemId = itemId;
        this.supplierId = supplierId;
    }

    public Integer getId() {
        return id;
    }

    public Integer getItemId() {
        return itemId;
    }

    public Integer getSupplierId() {
        return supplierId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
