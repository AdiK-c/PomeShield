package com.pomegranate.backend.entity.marketplace;

import com.pomegranate.backend.entity.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notification_preferences")
public class NotificationPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "in_app_enabled", nullable = false)
    private Boolean inAppEnabled = true;

    @Column(name = "email_enabled", nullable = false)
    private Boolean emailEnabled = true;

    @Column(name = "sms_enabled", nullable = false)
    private Boolean smsEnabled = false;

    @Column(name = "push_enabled", nullable = false)
    private Boolean pushEnabled = false;

    @Column(name = "scan_alerts_enabled", nullable = false)
    private Boolean scanAlertsEnabled = true;

    @Column(name = "treatment_alerts_enabled", nullable = false)
    private Boolean treatmentAlertsEnabled = true;

    @Column(name = "order_alerts_enabled", nullable = false)
    private Boolean orderAlertsEnabled = true;

    @Column(name = "payment_alerts_enabled", nullable = false)
    private Boolean paymentAlertsEnabled = true;

    @Column(name = "system_alerts_enabled", nullable = false)
    private Boolean systemAlertsEnabled = true;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public NotificationPreference() {}

    public NotificationPreference(User user) {
        this.user = user;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Boolean getInAppEnabled() { return inAppEnabled; }
    public void setInAppEnabled(Boolean inAppEnabled) { this.inAppEnabled = inAppEnabled; }

    public Boolean getEmailEnabled() { return emailEnabled; }
    public void setEmailEnabled(Boolean emailEnabled) { this.emailEnabled = emailEnabled; }

    public Boolean getSmsEnabled() { return smsEnabled; }
    public void setSmsEnabled(Boolean smsEnabled) { this.smsEnabled = smsEnabled; }

    public Boolean getPushEnabled() { return pushEnabled; }
    public void setPushEnabled(Boolean pushEnabled) { this.pushEnabled = pushEnabled; }

    public Boolean getScanAlertsEnabled() { return scanAlertsEnabled; }
    public void setScanAlertsEnabled(Boolean scanAlertsEnabled) { this.scanAlertsEnabled = scanAlertsEnabled; }

    public Boolean getTreatmentAlertsEnabled() { return treatmentAlertsEnabled; }
    public void setTreatmentAlertsEnabled(Boolean treatmentAlertsEnabled) { this.treatmentAlertsEnabled = treatmentAlertsEnabled; }

    public Boolean getOrderAlertsEnabled() { return orderAlertsEnabled; }
    public void setOrderAlertsEnabled(Boolean orderAlertsEnabled) { this.orderAlertsEnabled = orderAlertsEnabled; }

    public Boolean getPaymentAlertsEnabled() { return paymentAlertsEnabled; }
    public void setPaymentAlertsEnabled(Boolean paymentAlertsEnabled) { this.paymentAlertsEnabled = paymentAlertsEnabled; }

    public Boolean getSystemAlertsEnabled() { return systemAlertsEnabled; }
    public void setSystemAlertsEnabled(Boolean systemAlertsEnabled) { this.systemAlertsEnabled = systemAlertsEnabled; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    @PreUpdate
    @PrePersist
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
