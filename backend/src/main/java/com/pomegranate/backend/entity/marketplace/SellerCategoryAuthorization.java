package com.pomegranate.backend.entity.marketplace;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "seller_category_authorizations",
       uniqueConstraints = @UniqueConstraint(name = "uk_seller_category_auth", columnNames = {"seller_id", "category_id"}))
public class SellerCategoryAuthorization {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private Seller seller;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private ProductCategory category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "license_id")
    private SellerLicense license;

    @Column(name = "authorized_at", nullable = false)
    private Instant authorizedAt = Instant.now();

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    public SellerCategoryAuthorization() {}

    public SellerCategoryAuthorization(Seller seller, ProductCategory category, SellerLicense license) {
        this.seller = seller;
        this.category = category;
        this.license = license;
        this.authorizedAt = Instant.now();
        this.active = true;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Seller getSeller() {
        return seller;
    }

    public void setSeller(Seller seller) {
        this.seller = seller;
    }

    public ProductCategory getCategory() {
        return category;
    }

    public void setCategory(ProductCategory category) {
        this.category = category;
    }

    public SellerLicense getLicense() {
        return license;
    }

    public void setLicense(SellerLicense license) {
        this.license = license;
    }

    public Instant getAuthorizedAt() {
        return authorizedAt;
    }

    public void setAuthorizedAt(Instant authorizedAt) {
        this.authorizedAt = authorizedAt;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
