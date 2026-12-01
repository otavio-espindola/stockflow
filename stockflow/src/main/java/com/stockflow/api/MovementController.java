package com.stockflow.api;

import java.time.LocalDateTime;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.stockflow.domain.MovementType;
import com.stockflow.dto.common.PageResponse;
import com.stockflow.dto.movement.AdjustmentRequest;
import com.stockflow.dto.movement.EntryRequest;
import com.stockflow.dto.movement.ExitRequest;
import com.stockflow.dto.movement.MovementResponse;
import com.stockflow.dto.movement.TransferRequest;
import com.stockflow.dto.movement.TransferResponse;
import com.stockflow.service.MovementService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/movements")
@Tag(name = "Movimentações")
public class MovementController {

    private final MovementService movementService;

    public MovementController(MovementService movementService) {
        this.movementService = movementService;
    }

    @PostMapping("/entry")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public MovementResponse entry(@Valid @RequestBody EntryRequest request, Authentication authentication) {
        return movementService.entry(request, authentication.getName());
    }

    @PostMapping("/exit")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public MovementResponse exit(@Valid @RequestBody ExitRequest request, Authentication authentication) {
        return movementService.exit(request, authentication.getName());
    }

    @PostMapping("/transfer")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public TransferResponse transfer(@Valid @RequestBody TransferRequest request, Authentication authentication) {
        return movementService.transfer(request, authentication.getName());
    }

    @PostMapping("/adjustment")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','OPERATOR')")
    public MovementResponse adjustment(@Valid @RequestBody AdjustmentRequest request, Authentication authentication) {
        return movementService.adjustment(request, authentication.getName());
    }

    @GetMapping
    public PageResponse<MovementResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) MovementType type,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return movementService.list(q, type, productId, warehouseId, from, to, pageable);
    }
}
