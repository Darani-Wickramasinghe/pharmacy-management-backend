package com.pharmacy.core.service;

import com.pharmacy.core.client.NotificationClient;
import com.pharmacy.core.entity.Medicine;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.repository.MedicineBatchRepository;
import com.pharmacy.core.repository.MedicineRepository;
import com.pharmacy.core.repository.UserRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class LowStockNotificationScheduler {

    private static final int REMINDER_WINDOW_DAYS = 3;

    private final MedicineRepository medicineRepository;
    private final MedicineBatchRepository batchRepository;
    private final UserRepository userRepository;
    private final NotificationClient notificationClient;

    public LowStockNotificationScheduler(
            MedicineRepository medicineRepository,
            MedicineBatchRepository batchRepository,
            UserRepository userRepository,
            NotificationClient notificationClient) {

        this.medicineRepository = medicineRepository;
        this.batchRepository = batchRepository;
        this.userRepository = userRepository;
        this.notificationClient = notificationClient;
    }

    @Scheduled(cron = "0 15 8 * * *")
    public void checkLowStockMedicines() {

        // Sellable stock only: expired batches do not count.
        Map<UUID, Integer> sellableStock = new HashMap<>();

        for (Object[] row : batchRepository
                .findSellableStockByMedicine(LocalDate.now())) {

            Number quantity = (Number) row[1];

            sellableStock.put(
                    (UUID) row[0],
                    quantity == null ? 0 : quantity.intValue());
        }

        List<User> recipients =
                userRepository.findActiveNotificationRecipients(
                        Arrays.asList("admin", "pharmacist"),
                        "active"
                );

        if (recipients.isEmpty()) {
            return;
        }

        for (Medicine medicine : medicineRepository.findAll()) {

            if ("INACTIVE".equalsIgnoreCase(medicine.getStatus())) {
                continue;
            }

            int quantity = sellableStock.getOrDefault(
                    medicine.getMedicineId(), 0);

            if (quantity > medicine.getReorderLevel()) {
                continue;
            }

            // This text is also what the duplicate check looks for.
            String alertStart =
                    medicine.getMedicineName() + " is running low";

            for (User user : recipients) {

                if (notificationClient.hasExistingNotification(
                        user.getUserId(),
                        "LOW_STOCK",
                        alertStart,
                        REMINDER_WINDOW_DAYS)) {
                    continue;
                }

                notificationClient.sendNotification(
                        user.getUserId(),
                        "LOW_STOCK",
                        "Low Stock Alert",
                        alertStart
                                + ". Sellable quantity: " + quantity
                                + ", reorder level: "
                                + medicine.getReorderLevel() + ".",
                        quantity == 0 ? "HIGH" : "MEDIUM"
                );
            }
        }
    }
}