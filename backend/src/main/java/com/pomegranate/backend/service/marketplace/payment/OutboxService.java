package com.pomegranate.backend.service.marketplace.payment;

import com.pomegranate.backend.entity.marketplace.PaymentAttempt;

public interface OutboxService {

    void enqueueTask(PaymentAttempt attempt, String taskType, String outboxKey);

    int claimAndProcessTasks();
}
