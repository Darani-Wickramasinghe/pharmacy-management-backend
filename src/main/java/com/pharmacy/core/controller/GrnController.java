package com.pharmacy.core.controller;

import jakarta.validation.Valid;
import com.pharmacy.core.entity.Grn;
import com.pharmacy.core.service.GrnService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/grns")
public class GrnController {

    private final GrnService grnService;

    public GrnController(GrnService grnService) {
        this.grnService = grnService;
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

    @PostMapping(
            "/supplier/{supplierId}/received-by/{receivedById}")
    @ResponseStatus(HttpStatus.CREATED)
    public Grn createGrn(
            @PathVariable UUID supplierId,
            @PathVariable UUID receivedById,
            @RequestBody @Valid Grn grn) {

        return grnService.createGrn(
                supplierId,
                receivedById,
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