package com.csee.hgu.menu;

import com.csee.hgu.menu.order.domain.OrderStatus;
import com.csee.hgu.menu.waiting.domain.WaitingStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;

/** Every allowed order and ticket status change. Anything not listed here is a 409. */
public final class StatusTransition<S extends Enum<S>> {

    public static final StatusTransition<OrderStatus> PAY =
            new StatusTransition<>(OrderStatus.PAID, OrderStatus.PENDING_PAYMENT);

    // CONFIRMED -> CONFIRMED: the customer saves a phone number on a ticket the kitchen already has
    public static final StatusTransition<WaitingStatus> CONFIRM =
            new StatusTransition<>(WaitingStatus.CONFIRMED, WaitingStatus.ISSUED, WaitingStatus.CONFIRMED);
    public static final StatusTransition<WaitingStatus> COOK =
            new StatusTransition<>(WaitingStatus.COOKED, WaitingStatus.CONFIRMED);
    public static final StatusTransition<WaitingStatus> PICK_UP =
            new StatusTransition<>(WaitingStatus.PICKED_UP, WaitingStatus.COOKED);
    public static final StatusTransition<WaitingStatus> REOPEN =
            new StatusTransition<>(WaitingStatus.CONFIRMED, WaitingStatus.COOKED, WaitingStatus.PICKED_UP);

    private final S to;
    private final List<S> from;

    @SafeVarargs
    private StatusTransition(S to, S... from) {
        this.to = to;
        this.from = Arrays.asList(from);
    }

    /** Returns the new status, or throws 409 if the current status does not allow this change. */
    public S from(S current) {
        if (!from.contains(current)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "cannot change status from " + current + " to " + to);
        }
        return to;
    }
}
