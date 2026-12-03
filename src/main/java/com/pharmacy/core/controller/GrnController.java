package com.pharmacy.core.controller;

import com.pharmacy.core.entity.Grn;
import com.pharmacy.core.service.CurrentUserService;
import com.pharmacy.core.service.GrnService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/grns")
public class GrnController {

    private final GrnService grnService;
    private final CurrentUserService currentUserService;

    public GrnController(
            GrnService grnService,
            CurrentUserService currentUserService) {

        this.grnService = grnService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public List<Grn> getAllGrns() {
        return grnService.getAllGrns();
    }

    @GetMapping("/{id}")
    public Grn getGrnById(
            @PathVariable UUID id) {

        return grnService.getGrnById(id);
    }

    @PostMapping("/supplier/{supplierId}")
    @ResponseStatus(HttpStatus.CREATED)
    public Grn createGrn(
            @PathVariable UUID supplierId,
            @RequestParam(required = false) UUID purchaseOrderId,
            @RequestBody @Valid Grn grn) {

        return grnService.createGrn(
                supplierId,
                currentUserService.getCurrentUserId(),
                purchaseOrderId,
                grn);
    }

    @PutMapping("/{id}")
    public Grn updateGrn(
            @PathVariable UUID id,
            @RequestBody @Valid Grn grn) {

        return grnService.updateGrn(id, grn);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGrn(
            @PathVariable UUID id) {

        grnService.deleteGrn(id);
    }
}
