package com.example.demo2.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder

public class OrderItemRequest {

    @NotNull(message ="Product is required")
    private Long productId;

    @NotNull(message ="Quantity is required")
    @Min(value = 1, message = "Quantity has to be greater than 1")
    private int quantity;
}
