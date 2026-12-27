package cn.iocoder.yudao.module.erp.controller.admin.sale.vo.order;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/** Adjust one sale order line using the quantity seen in the preview. */
public record ErpSaleOrderItemQuantityReqVO(
        @NotNull @Positive Long orderId,
        @NotNull @Positive Long itemId,
        @NotNull @Positive Long productId,
        @NotNull @Digits(integer = 18, fraction = 6) BigDecimal expectedQuantity,
        @NotNull @Positive @Digits(integer = 18, fraction = 6) BigDecimal quantity) {
}
