package com.pharmacy.core.controller;

import jakarta.validation.Valid;
import com.pharmacy.core.entity.GrnItem;
import com.pharmacy.core.service.GrnItemService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/grn-items")
public class GrnItemController {

    private final GrnItemService grnItemService;

    public GrnItemController(
            GrnItemService grnItemService) {

        this.grnItemService = grnItemService;
    }

    @GetMapping
    public List<GrnItem> getAllItems() {
        return grnItemService.getAllItems();
    }

    @GetMapping("/{id}")
    public GrnItem getItemById(
            @PathVariable UUID id) {

        return grnItemService.getItemById(id);
    }

    @GetMapping("/grn/{grnId}")
    public List<GrnItem> getItemsByGrn(
            @PathVariable UUID grnId) {

        return grnItemService.getItemsByGrn(grnId);
    }

    @PostMapping(
            "/grn/{grnId}/medicine/{medicineId}/batch/{batchId}")
    @ResponseStatus(HttpStatus.CREATED)
    public GrnItem createItem(
            @PathVariable UUID grnId,
            @PathVariable UUID medicineId,
            @PathVariable UUID batchId,
            @RequestBody @Valid GrnItem item) {

        return grnItemService.createItem(
                grnId,
                medicineId,
                batchId,
                item);
    }

    @PutMapping("/{id}")
    public GrnItem updateItem(
            @PathVariable UUID id,
            @RequestBody @Valid GrnItem item) {

        return grnItemService.updateItem(
                id,
                item);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteItem(
            @PathVariable UUID id) {

        grnItemService.deleteItem(id);
    }
}