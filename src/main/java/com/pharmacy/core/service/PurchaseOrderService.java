package com.pharmacy.core.service;

import com.pharmacy.core.client.NotificationClient;
import com.pharmacy.core.dto.SupplierInvoiceRequest;
import com.pharmacy.core.dto.SupplierOrderResponse;
import com.pharmacy.core.entity.PurchaseOrder;
import com.pharmacy.core.entity.PurchaseOrderItem;
import com.pharmacy.core.entity.Supplier;
import com.pharmacy.core.entity.User;
import com.pharmacy.core.exception.ResourceNotFoundException;
import com.pharmacy.core.repository.GrnItemRepository;
import com.pharmacy.core.repository.PurchaseOrderItemRepository;
import com.pharmacy.core.repository.PurchaseOrderRepository;
import com.pharmacy.core.repository.SupplierRepository;
import com.pharmacy.core.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class PurchaseOrderService {

    public static final String PENDING = "PENDING";
    public static final String SENT = "SENT";
    public static final String ACCEPTED = "ACCEPTED";
    public static final String REJECTED = "REJECTED";
    public static final String PARTIALLY_RECEIVED = "PARTIALLY_RECEIVED";
    public static final String RECEIVED = "RECEIVED";
    public static final String CANCELLED = "CANCELLED";

    private static final Set<String> RECEIVABLE_STATUSES =
            Set.of(ACCEPTED, PARTIALLY_RECEIVED, RECEIVED);

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderItemRepository itemRepository;
    private final SupplierRepository supplierRepository;
    private final UserRepository userRepository;
    private final GrnItemRepository grnItemRepository;
    private final NotificationClient notificationClient;
    private final AuditLogService auditLogService;

    public PurchaseOrderService(
            PurchaseOrderRepository purchaseOrderRepository,
            PurchaseOrderItemRepository itemRepository,
            SupplierRepository supplierRepository,
            UserRepository userRepository,
            GrnItemRepository grnItemRepository,
            NotificationClient notificationClient,
            AuditLogService auditLogService) {

        this.purchaseOrderRepository = purchaseOrderRepository;
        this.itemRepository = itemRepository;
        this.supplierRepository = supplierRepository;
        this.userRepository = userRepository;
        this.grnItemRepository = grnItemRepository;
        this.notificationClient = notificationClient;
        this.auditLogService = auditLogService;
    }


    public List<PurchaseOrder> getAllPurchaseOrders() {
        return purchaseOrderRepository.findAll();
    }

    public PurchaseOrder getPurchaseOrderById(UUID id) {
        return purchaseOrderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Purchase order not found"));
    }

    @Transactional
    public PurchaseOrder createPurchaseOrder(
            UUID supplierId,
            UUID createdById,
            PurchaseOrder purchaseOrder) {

        if (purchaseOrderRepository.existsByOrderNumber(
                purchaseOrder.getOrderNumber())) {
            throw new IllegalArgumentException(
                    "Order number already exists");
        }

        Supplier supplier =
                supplierRepository.findById(supplierId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Supplier not found"));

        User user =
                userRepository.findById(createdById)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "User not found"));

        purchaseOrder.setPurchaseOrderId(null);
        purchaseOrder.setSupplier(supplier);
        purchaseOrder.setCreatedBy(user);
        purchaseOrder.setStatus(PENDING);
        purchaseOrder.setTotalAmount(BigDecimal.ZERO);
        purchaseOrder.setCreatedAt(LocalDateTime.now());

        if (purchaseOrder.getOrderDate() == null) {
            purchaseOrder.setOrderDate(LocalDateTime.now());
        }

        purchaseOrder.setSentAt(null);
        purchaseOrder.setRespondedAt(null);
        purchaseOrder.setResponseNote(null);
        purchaseOrder.setInvoiceNumber(null);
        purchaseOrder.setInvoiceAmount(null);
        purchaseOrder.setInvoiceDate(null);
        purchaseOrder.setInvoiceProvidedAt(null);

        PurchaseOrder saved =
                purchaseOrderRepository.save(purchaseOrder);

        auditLogService.log(user, "PURCHASE_ORDER_CREATED",
                "PurchaseOrder", saved.getPurchaseOrderId(),
                saved.getOrderNumber());

        return saved;
    }

    @Transactional
    public PurchaseOrder updatePurchaseOrder(
            UUID id,
            PurchaseOrder updatedOrder) {

        PurchaseOrder order = getPurchaseOrderById(id);

        requireStatus(order, "Only a draft purchase order can be edited",
                PENDING);

        order.setExpectedDate(updatedOrder.getExpectedDate());

        return purchaseOrderRepository.save(order);
    }

    @Transactional
    public PurchaseOrder sendPurchaseOrder(UUID id, User actingUser) {

        PurchaseOrder order = getPurchaseOrderById(id);

        requireStatus(order, "Only a draft purchase order can be sent",
                PENDING);

        if (itemRepository
                .findByPurchaseOrderPurchaseOrderId(id).isEmpty()) {

            throw new IllegalArgumentException(
                    "Add at least one medicine before sending the order");
        }

        Supplier supplier = order.getSupplier();

        if (supplier.getUser() == null) {
            throw new IllegalArgumentException(
                    "This supplier has no portal account linked, so it "
                            + "cannot receive the order");
        }

        recalculateTotal(order);

        order.setStatus(SENT);
        order.setSentAt(LocalDateTime.now());

        PurchaseOrder saved = purchaseOrderRepository.save(order);

        notify(List.of(supplier.getUser()),
                "New purchase order " + saved.getOrderNumber(),
                "The pharmacy sent you purchase order "
                        + saved.getOrderNumber()
                        + ". Please accept or reject it.",
                "HIGH");

        auditLogService.log(actingUser, "PURCHASE_ORDER_SENT",
                "PurchaseOrder", id, saved.getOrderNumber());

        return saved;
    }

    @Transactional
    public PurchaseOrder cancelPurchaseOrder(UUID id, User actingUser) {

        PurchaseOrder order = getPurchaseOrderById(id);

        requireStatus(order,
                "Only a draft or sent purchase order can be cancelled",
                PENDING, SENT);

        boolean wasSent = SENT.equals(order.getStatus());

        order.setStatus(CANCELLED);

        PurchaseOrder saved = purchaseOrderRepository.save(order);

        if (wasSent && order.getSupplier().getUser() != null) {
            notify(List.of(order.getSupplier().getUser()),
                    "Purchase order " + order.getOrderNumber()
                            + " cancelled",
                    "The pharmacy cancelled purchase order "
                            + order.getOrderNumber() + ".",
                    "MEDIUM");
        }

        auditLogService.log(actingUser, "PURCHASE_ORDER_CANCELLED",
                "PurchaseOrder", id, order.getOrderNumber());

        return saved;
    }

    @Transactional
    public void deletePurchaseOrder(UUID id) {

        PurchaseOrder order = getPurchaseOrderById(id);

        requireStatus(order,
                "Only a draft or cancelled purchase order can be deleted",
                PENDING, CANCELLED);

        itemRepository.deleteAll(
                itemRepository.findByPurchaseOrderPurchaseOrderId(id));

        purchaseOrderRepository.delete(order);
    }

    @Transactional
    public PurchaseOrder recalculateTotal(PurchaseOrder order) {

        BigDecimal total = itemRepository
                .findByPurchaseOrderPurchaseOrderId(
                        order.getPurchaseOrderId())
                .stream()
                .map(PurchaseOrderItem::getTotalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        order.setTotalAmount(total);

        return purchaseOrderRepository.save(order);
    }

    @Transactional
    public void refreshReceiptStatus(PurchaseOrder order) {

        if (order == null
                || !RECEIVABLE_STATUSES.contains(order.getStatus())) {
            return;
        }

        List<PurchaseOrderItem> items = itemRepository
                .findByPurchaseOrderPurchaseOrderId(
                        order.getPurchaseOrderId());

        boolean anyReceived = false;
        boolean allReceived = !items.isEmpty();

        for (PurchaseOrderItem item : items) {

            long received = getReceivedQuantity(
                    order.getPurchaseOrderId(),
                    item.getMedicine().getMedicineId());

            if (received > 0) {
                anyReceived = true;
            }

            if (received < item.getQuantity()) {
                allReceived = false;
            }
        }

        String newStatus =
                allReceived ? RECEIVED
                        : anyReceived ? PARTIALLY_RECEIVED
                        : ACCEPTED;

        if (!newStatus.equals(order.getStatus())) {
            order.setStatus(newStatus);
            purchaseOrderRepository.save(order);
        }
    }

    public long getReceivedQuantity(UUID purchaseOrderId,
                                    UUID medicineId) {

        Long received = grnItemRepository.sumReceivedQuantity(
                purchaseOrderId, medicineId);

        return received == null ? 0 : received;
    }

    public List<SupplierOrderResponse> getOrdersForSupplier(
            User supplierUser) {

        Supplier supplier = resolveSupplier(supplierUser);

        return purchaseOrderRepository
                .findBySupplierSupplierIdAndStatusNotOrderByOrderDateDesc(
                        supplier.getSupplierId(), PENDING)
                .stream()
                .map(this::toSupplierView)
                .toList();
    }

    public SupplierOrderResponse getOrderForSupplier(
            UUID id,
            User supplierUser) {

        return toSupplierView(
                findOwnedOrder(id, supplierUser));
    }

    @Transactional
    public SupplierOrderResponse acceptOrder(
            UUID id,
            User supplierUser) {

        PurchaseOrder order = findOwnedOrder(id, supplierUser);

        requireStatus(order,
                "Only an order in SENT status can be accepted", SENT);

        order.setStatus(ACCEPTED);
        order.setRespondedAt(LocalDateTime.now());
        order.setResponseNote(null);

        PurchaseOrder saved = purchaseOrderRepository.save(order);

        notify(pharmacyRecipients(order),
                "Purchase order " + order.getOrderNumber() + " accepted",
                order.getSupplier().getSupplierName()
                        + " accepted purchase order "
                        + order.getOrderNumber() + ".",
                "MEDIUM");

        auditLogService.log(supplierUser, "PURCHASE_ORDER_ACCEPTED",
                "PurchaseOrder", id, order.getOrderNumber());

        return toSupplierView(saved);
    }

    @Transactional
    public SupplierOrderResponse rejectOrder(
            UUID id,
            String reason,
            User supplierUser) {

        PurchaseOrder order = findOwnedOrder(id, supplierUser);

        requireStatus(order,
                "Only an order in SENT status can be rejected", SENT);

        order.setStatus(REJECTED);
        order.setRespondedAt(LocalDateTime.now());
        order.setResponseNote(reason.trim());

        PurchaseOrder saved = purchaseOrderRepository.save(order);

        notify(pharmacyRecipients(order),
                "Purchase order " + order.getOrderNumber() + " rejected",
                order.getSupplier().getSupplierName()
                        + " rejected purchase order "
                        + order.getOrderNumber()
                        + ". Reason: " + reason.trim(),
                "HIGH");

        auditLogService.log(supplierUser, "PURCHASE_ORDER_REJECTED",
                "PurchaseOrder", id, reason.trim());

        return toSupplierView(saved);
    }

    @Transactional
    public SupplierOrderResponse provideInvoice(
            UUID id,
            SupplierInvoiceRequest request,
            User supplierUser) {

        PurchaseOrder order = findOwnedOrder(id, supplierUser);

        requireStatus(order,
                "An invoice can only be provided for an accepted order",
                ACCEPTED, PARTIALLY_RECEIVED, RECEIVED);

        order.setInvoiceNumber(request.invoiceNumber().trim());
        order.setInvoiceAmount(request.invoiceAmount());
        order.setInvoiceDate(request.invoiceDate());
        order.setInvoiceProvidedAt(LocalDateTime.now());

        PurchaseOrder saved = purchaseOrderRepository.save(order);

        notify(pharmacyRecipients(order),
                "Invoice received for " + order.getOrderNumber(),
                order.getSupplier().getSupplierName()
                        + " provided invoice "
                        + request.invoiceNumber().trim()
                        + " for purchase order "
                        + order.getOrderNumber() + ".",
                "LOW");

        auditLogService.log(supplierUser, "PURCHASE_ORDER_INVOICE",
                "PurchaseOrder", id, request.invoiceNumber());

        return toSupplierView(saved);
    }


    private Supplier resolveSupplier(User supplierUser) {

        return supplierRepository
                .findByUserUserId(supplierUser.getUserId())
                .orElseThrow(() ->
                        new AccessDeniedException(
                                "No supplier is linked to this account"));
    }

    private PurchaseOrder findOwnedOrder(UUID id, User supplierUser) {

        Supplier supplier = resolveSupplier(supplierUser);

        PurchaseOrder order = purchaseOrderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Purchase order not found"));

        if (!order.getSupplier().getSupplierId()
                .equals(supplier.getSupplierId())
                || PENDING.equals(order.getStatus())) {

            throw new ResourceNotFoundException(
                    "Purchase order not found");
        }

        return order;
    }

    private SupplierOrderResponse toSupplierView(PurchaseOrder order) {

        return SupplierOrderResponse.from(
                order,
                itemRepository.findByPurchaseOrderPurchaseOrderId(
                        order.getPurchaseOrderId()));
    }

    private void requireStatus(
            PurchaseOrder order,
            String message,
            String... allowedStatuses) {

        for (String allowed : allowedStatuses) {
            if (allowed.equalsIgnoreCase(order.getStatus())) {
                return;
            }
        }

        throw new IllegalArgumentException(
                message + " (current status: " + order.getStatus() + ")");
    }

    private List<User> pharmacyRecipients(PurchaseOrder order) {

        List<User> recipients = new java.util.ArrayList<>(
                userRepository.findActiveNotificationRecipients(
                        List.of("admin", "pharmacist"), "active"));

        User creator = order.getCreatedBy();

        if (creator != null && recipients.stream().noneMatch(
                user -> user.getUserId().equals(creator.getUserId()))) {

            recipients.add(creator);
        }

        return recipients;
    }

    private void notify(
            List<User> recipients,
            String title,
            String message,
            String priority) {

        for (User recipient : recipients) {
            notificationClient.sendNotification(
                    recipient.getUserId(),
                    "PURCHASE_ORDER",
                    title,
                    message,
                    priority);
        }
    }
}