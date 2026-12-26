package com.csee.hgu.menu.cook.api.dto;

import java.time.Instant;
import java.util.List;

public class PendingOrderDto {
    public Long orderId;
    public Instant orderedAt;
    public int totalPrice;
    public List<CookTicketItemDto> items;
}
