package com.csee.hgu.menu.order.repo;

import com.csee.hgu.menu.order.domain.OrderEntity;
import com.csee.hgu.menu.order.domain.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;

import javax.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<OrderEntity, Long> {

    @EntityGraph(attributePaths = {"items", "items.toppings"})
    Optional<OrderEntity> findWithItemsById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<OrderEntity> findForUpdateById(Long id);

    List<OrderEntity> findByStatusAndCreatedAtGreaterThanEqualOrderByIdDesc(OrderStatus status, Instant from);
}

