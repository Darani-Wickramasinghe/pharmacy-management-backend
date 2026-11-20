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
public class ExpiredMedicineNotificationScheduler {

    private final MedicineBatchRepository batchRepository;
    private final UserRepository userRepository;
    private final NotificationClient notificationClient;

    public ExpiredMedicineNotificationScheduler(
            MedicineBatchRepository batchRepository,
            UserRepository userRepository,
            NotificationClient notificationClient) {

        this.batchRepository = batchRepository;
        this.userRepository = userRepository;
        this.notificationClient = notificationClient;
    }

    @Scheduled(cron = "0 0 8 * * *")
    public void checkExpiredMedicines() {

        LocalDate today = LocalDate.now();

        List<MedicineBatch> expiredBatches =
                batchRepository
                        .findByExpiryDateBeforeAndQuantityAvailableGreaterThan(
                                today,
                                0
                        );

        List<User> recipients =
                userRepository.findByRole_RoleNameInAndStatusIgnoreCase(
                        Arrays.asList("admin", "pharmacist"),
                        "active"
                );

        for (MedicineBatch batch : expiredBatches) {

            for (User user : recipients) {

                boolean alreadySent =
                        notificationClient.hasExistingNotification(
                                user.getUserId(),
                                "EXPIRED_MEDICINE",
                                batch.getMedicine().getMedicineName()
                                        + " (Batch: "
                                        + batch.getBatchNumber() + ")"
                        );

                if (alreadySent) {
                    continue;
                }

                notificationClient.sendNotification(
                        user.getUserId(),
                        "EXPIRED_MEDICINE",
                        "Expired Medicine Alert",
                        batch.getMedicine().getMedicineName()
                                + " (Batch: " + batch.getBatchNumber()
                                + ") expired on "
                                + batch.getExpiryDate()
                                + ". Remaining quantity: "
                                + batch.getQuantityAvailable(),
                        "HIGH"
                );
            }
        }
    }
}