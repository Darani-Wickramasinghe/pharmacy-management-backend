package com.pharmacy.core.service;

import com.pharmacy.core.client.NotificationClient;
import com.pharmacy.core.entity.MedicineBatch;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.repository.MedicineBatchRepository;
import com.pharmacy.core.repository.UserRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@Service
public class ExpiryNotificationScheduler {

    private final MedicineBatchRepository batchRepository;
    private final UserRepository userRepository;
    private final NotificationClient notificationClient;

    public ExpiryNotificationScheduler(
            MedicineBatchRepository batchRepository,
            UserRepository userRepository,
            NotificationClient notificationClient) {

        this.batchRepository = batchRepository;
        this.userRepository = userRepository;
        this.notificationClient = notificationClient;
    }

    @Scheduled(cron = "0 0 8 * * *")
    public void checkNearExpiryMedicines() {

        LocalDate today = LocalDate.now();
        LocalDate expiryLimit = today.plusDays(30);

        List<MedicineBatch> expiringBatches =
                batchRepository
                        .findByExpiryDateBetweenAndQuantityAvailableGreaterThan(
                                today,
                                expiryLimit,
                                0
                        );

        List<User> recipients =
                userRepository.findByRole_RoleNameInAndStatusIgnoreCase(
                        Arrays.asList("admin", "pharmacist"),
                        "active"
                );

        for (MedicineBatch batch : expiringBatches) {

            for (User user : recipients) {

                boolean alreadySent = notificationClient.hasExistingNotification(
                        user.getUserId(),
                        "NEAR_EXPIRY",
                        batch.getMedicine().getMedicineName()
                                + " (Batch: " + batch.getBatchNumber() + ")"
                );

                if (alreadySent) {
                    continue;
                }

                notificationClient.sendNotification(
                        user.getUserId(),
                        "NEAR_EXPIRY",
                        "Near Expiry Alert",
                        batch.getMedicine().getMedicineName()
                                + " (Batch: " + batch.getBatchNumber()
                                + ") will expire on "
                                + batch.getExpiryDate()
                                + ". Remaining quantity: "
                                + batch.getQuantityAvailable(),
                        "HIGH"
                );
            }
        }
    }
}
