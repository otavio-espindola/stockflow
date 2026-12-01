package com.stockflow.dto.movement;

public record TransferResponse(
        String transferId,
        MovementResponse source,
        MovementResponse destination) {
}
