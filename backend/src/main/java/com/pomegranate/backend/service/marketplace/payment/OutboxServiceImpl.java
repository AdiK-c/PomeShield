package com.pomegranate.backend.service.marketplace.payment;

import com.pomegranate.backend.entity.marketplace.PaymentAttempt;
import com.pomegranate.backend.entity.marketplace.PaymentOutbox;
import com.pomegranate.backend.repository.marketplace.PaymentOutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class OutboxServiceImpl implements OutboxService {

    private static final Logger log = LoggerFactory.getLogger(OutboxServiceImpl.class);

    private final PaymentOutboxRepository outboxRepository;

    public OutboxServiceImpl(PaymentOutboxRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Override
    @Transactional
    public void enqueueTask(PaymentAttempt attempt, String taskType, String outboxKey) {
        if (outboxRepository.findByOutboxKey(outboxKey).isPresent()) {
            log.info("Outbox task with key {} already exists; skipping.", outboxKey);
            return;
        }

        PaymentOutbox outbox = new PaymentOutbox();
        outbox.setPaymentAttempt(attempt);
        outbox.setTaskType(taskType);
        outbox.setOutboxKey(outboxKey);
        outbox.setStatus("PENDING");
        outbox.setRetryCount(0);
        outbox.setMaxRetries(5);
        outbox.setNextAttemptAt(Instant.now().minusSeconds(1));
        outboxRepository.saveAndFlush(outbox);

        log.info("Enqueued payment outbox task: {} [{}]", outboxKey, taskType);
    }

    @Override
    @Transactional
    public int claimAndProcessTasks() {
        List<PaymentOutbox> claimable = outboxRepository.findClaimableTasksForUpdate(
                Instant.now().plusSeconds(1), PageRequest.of(0, 20)
        );

        if (claimable.isEmpty()) {
            return 0;
        }

        int processed = 0;
        for (PaymentOutbox task : claimable) {
            UUID workerToken = UUID.randomUUID();
            task.setLeaseToken(workerToken);
            task.setLeaseExpiresAt(Instant.now().plus(Duration.ofMinutes(5)));
            task.setStatus("PROCESSING");
            task.setRetryCount(task.getRetryCount() + 1);
            outboxRepository.save(task);

            try {
                // Execute task logic
                log.info("Processing outbox task {} ({})", task.getOutboxKey(), task.getTaskType());

                // Simulated dispatch success
                task.setStatus("COMPLETED");
                task.setCompletedAt(Instant.now());
                outboxRepository.save(task);
                processed++;
            } catch (Exception e) {
                log.error("Outbox task {} failed: {}", task.getOutboxKey(), e.getMessage());
                if (task.getRetryCount() >= task.getMaxRetries()) {
                    task.setStatus("FAILED_TERMINAL");
                } else {
                    task.setStatus("FAILED_RETRYABLE");
                    task.setNextAttemptAt(Instant.now().plus(Duration.ofSeconds((long) Math.pow(2, task.getRetryCount()) * 10)));
                }
                task.setLastErrorMessage(e.getMessage());
                outboxRepository.save(task);
            }
        }

        return processed;
    }
}
