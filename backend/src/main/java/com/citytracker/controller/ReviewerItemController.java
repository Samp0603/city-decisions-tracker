
package com.citytracker.controller;

import com.citytracker.dto.ItemListResponse;
import com.citytracker.dto.ItemRequest;
import com.citytracker.dto.ItemResponse;
import com.citytracker.service.ReviewerItemService;
import com.citytracker.dto.ItemPublicationResponse;
import com.citytracker.entity.Item;
import com.citytracker.service.ItemPublicationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reviewer/items")
public class ReviewerItemController {


    private final ReviewerItemService reviewerItemService;

    private final ItemPublicationService itemPublicationService;

    public ReviewerItemController(
            ReviewerItemService reviewerItemService,
            ItemPublicationService itemPublicationService) {

        this.reviewerItemService = reviewerItemService;

        this.itemPublicationService = itemPublicationService;
    }


    // Retrieve reviewer items with optional filters.
    @GetMapping
    public ResponseEntity<ItemListResponse> getItems(

            @RequestParam(
                    name = "meetingId",
                    required = false)
            Long meetingId,

            @RequestParam(
                    name = "publicationState",
                    required = false)
            String publicationState) {

        ItemListResponse response =
                reviewerItemService.getItems(
                        meetingId,
                        publicationState
                );

        return ResponseEntity.ok(response);
    }

    // Retrieve an individual reviewer item.
    @GetMapping("/{id}")
    public ResponseEntity<ItemResponse> getItem(
            @PathVariable("id") Long id) {

        ItemResponse response =
                reviewerItemService.getItem(id);

        return ResponseEntity.ok(response);
    }

    // Create a new draft item.
    @PostMapping
    public ResponseEntity<ItemResponse> createItem(
            @Valid @RequestBody ItemRequest request) {

        ItemResponse response =
                reviewerItemService.createItem(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Update an existing reviewer item.
    @PutMapping("/{id}")
    public ResponseEntity<ItemResponse> updateItem(
            @PathVariable("id") Long id,
            @Valid @RequestBody ItemRequest request) {

        ItemResponse response =
                reviewerItemService.updateItem(id, request);

        return ResponseEntity.ok(response);
    }


    // Validate and publish an existing reviewer item.
    @PostMapping("/{id}/publish")
    public ResponseEntity<ItemPublicationResponse> publishItem(
            @PathVariable("id") Long id) {

        Item publishedItem =
                itemPublicationService.publishItem(id);

        ItemPublicationResponse response =
                ItemPublicationResponse.published(
                        publishedItem.getId()
                );

        return ResponseEntity.ok(response);
    }
}
