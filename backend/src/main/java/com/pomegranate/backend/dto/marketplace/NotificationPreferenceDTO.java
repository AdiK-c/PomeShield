package com.pomegranate.backend.dto.marketplace;

public class NotificationPreferenceDTO {
    private Boolean inAppEnabled = true;
    private Boolean emailEnabled = true;
    private Boolean smsEnabled = false;
    private Boolean pushEnabled = false;
    private Boolean scanAlertsEnabled = true;
    private Boolean treatmentAlertsEnabled = true;
    private Boolean orderAlertsEnabled = true;
    private Boolean paymentAlertsEnabled = true;
    private Boolean systemAlertsEnabled = true;

    public NotificationPreferenceDTO() {}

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
}
