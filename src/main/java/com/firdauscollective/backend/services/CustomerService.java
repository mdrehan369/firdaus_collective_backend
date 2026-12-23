package com.firdauscollective.backend.services;

import com.firdauscollective.backend.dtos.common.PagedResponse;
import com.firdauscollective.backend.dtos.common.PaginationRequest;
import com.firdauscollective.backend.dtos.customer.CustomerMetricsResponse;
import com.firdauscollective.backend.dtos.customer.CustomerResponse;
import com.firdauscollective.backend.mappers.AccountMapper;
import com.firdauscollective.backend.models.AccountModel;
import com.firdauscollective.backend.repositories.AccountRepository;
import com.firdauscollective.backend.repositories.CartRepository;
import com.firdauscollective.backend.repositories.OrderRepository;
import com.firdauscollective.backend.repositories.PaymentRepository;
import com.firdauscollective.backend.utils.enums.AccountRole;
import com.firdauscollective.backend.utils.enums.OrderStatus;
import com.firdauscollective.backend.utils.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class CustomerService {

    private final AccountRepository accountRepository;
    private final CartRepository cartRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;

    private final AccountMapper accountMapper;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("createdAt");
    private static final String DEFAULT_SORT_FIELD = "createdAt";

    public CustomerService(AccountRepository accountRepository, CartRepository cartRepository, OrderRepository orderRepository, PaymentRepository paymentRepository, AccountMapper accountMapper) {
        this.accountRepository = accountRepository;
        this.cartRepository = cartRepository;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.accountMapper = accountMapper;
    }

    public PagedResponse<CustomerResponse> getCustomers(PaginationRequest request) {
        Page<AccountModel> accounts = this.accountRepository.findByRoleAndIsVerifiedTrue(AccountRole.CUSTOMER, request.toPageable(ALLOWED_SORT_FIELDS, DEFAULT_SORT_FIELD));
        return new PagedResponse<>(
                accounts.stream().map(this.accountMapper::toCustomerResponse).toList(),
                request.page(),
                request.limit(),
                accounts.getTotalElements(),
                accounts.getTotalPages(),
                accounts.hasNext(),
                accounts.hasPrevious()
        );
    }

    public CustomerMetricsResponse getCustomersMetrics() {
        Long verifiedCustomers = this.accountRepository.countByIsVerifiedTrueAndRole(AccountRole.CUSTOMER);
        Long guestCustomers = this.cartRepository.countByGuestIdNotNull();
        Long totalCustomers = verifiedCustomers + guestCustomers;

        LocalDateTime sinceOneMonth = LocalDateTime.now().minusMonths(1);

        Long totalOrdersThisMonth = this.orderRepository.countByStatusNotInAndCreatedAtGreaterThanEqual(List.of(OrderStatus.PENDING, OrderStatus.CANCELLED), sinceOneMonth);
        Long totalRevenueThisMonth = this.paymentRepository.getRevenueSince(PaymentStatus.SUCCESS, sinceOneMonth);

        return new CustomerMetricsResponse(
                totalCustomers,
                verifiedCustomers,
                totalOrdersThisMonth,
                totalRevenueThisMonth
        );
    }

}
