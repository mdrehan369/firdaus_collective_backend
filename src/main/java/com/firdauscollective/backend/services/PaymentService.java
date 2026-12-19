package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ForbiddenRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.core.exceptions.UnprocessableException;
import com.firdauscollective.backend.dtos.checkout.VerifyPaymentRequest;
import com.firdauscollective.backend.dtos.checkout.VerifyPaymentResponse;
import com.firdauscollective.backend.models.*;
import com.firdauscollective.backend.repositories.*;
import com.firdauscollective.backend.security.AccountPrincipal;
import com.firdauscollective.backend.utils.UtilityMethods;
import com.firdauscollective.backend.utils.enums.OrderStatus;
import com.firdauscollective.backend.utils.enums.PaymentStatus;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductVariantRepository productVariantRepository;

    private final RazorpayService razorpayService;

    public PaymentService(PaymentRepository paymentRepository, CartRepository cartRepository, CartItemRepository cartItemRepository, ProductVariantRepository productVariantRepository, RazorpayService razorpayService) {
        this.paymentRepository = paymentRepository;
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productVariantRepository = productVariantRepository;
        this.razorpayService = razorpayService;
    }

    @Transactional
    public VerifyPaymentResponse verifyPayment(VerifyPaymentRequest request) {

        AccountPrincipal account = UtilityMethods.getCurrentAccount();

        PaymentModel payment = this.paymentRepository.findByProviderOrderId(request.orderId()).orElseThrow(
                () -> new ResourceNotFoundException("Payment not found")
        );

        if(!Objects.equals(payment.getOrder().getAccount().getId(), account.getAccountId())) {
            throw new ForbiddenRequestException("Forbidden account");
        }
        if(payment.getStatus() != PaymentStatus.PENDING) {
            return new VerifyPaymentResponse(
                    payment.getOrder().getId(),
                    payment.getOrder().getOrderNumber(),
                    payment.getOrder().getStatus(),
                    payment.getStatus(),
                    payment.getProviderPaymentId() != null ? payment.getProviderPaymentId() : request.paymentId()
            );
        }

        Optional<PaymentModel> existingPayment = this.paymentRepository.findByProviderPaymentId(request.paymentId());
        if (existingPayment.isPresent()) {
            PaymentModel existing = existingPayment.get();
            if (!Objects.equals(existing.getOrder().getAccount().getId(), account.getAccountId())) {
                throw new ForbiddenRequestException("Forbidden account");
            }
            return new VerifyPaymentResponse(
                    existing.getOrder().getId(),
                    existing.getOrder().getOrderNumber(),
                    existing.getOrder().getStatus(),
                    existing.getStatus(),
                    request.paymentId()
            );
        }

        OrderModel order = payment.getOrder();
        List<OrderItemModel> items = order.getOrderItems();

        try {
            boolean isVerified = this.razorpayService.verifyRazorpayPayment(request.orderId(), request.paymentId(), request.signature());

            if(!isVerified) {
                payment.setStatus(PaymentStatus.FAILED);
                order.setStatus(OrderStatus.CANCELLED);
                order.setPaymentStatus(PaymentStatus.FAILED);

                for(OrderItemModel item : items) {
                    int released = this.productVariantRepository.releaseStock(item.getVariant().getId(), item.getQuantity());
                    if (released == 0) {
                        throw new UnprocessableException("Unable to release reserved stock");
                    }
                }

                throw new BadRequestException("Payment signature verification failed");
            }

            for(OrderItemModel item : items) {
                int committed = this.productVariantRepository.commitStock(item.getVariant().getId(), item.getQuantity());
                if (committed == 0) {
                    throw new UnprocessableException("Unable to commit reserved stock");
                }
            }

            payment.setProviderPaymentId(request.paymentId());
            payment.setStatus(PaymentStatus.SUCCESS);

            order.setStatus(OrderStatus.CONFIRMED);
            order.setPaymentStatus(PaymentStatus.SUCCESS);

            Optional<CartModel> cart = this.cartRepository.findByAccount_Id(account.getAccountId());
            cart.ifPresent(cartModel -> this.cartItemRepository.deleteByCartId(cartModel.getId()));

            return new VerifyPaymentResponse(
                    order.getId(),
                    order.getOrderNumber(),
                    OrderStatus.CONFIRMED,
                    PaymentStatus.SUCCESS,
                    request.paymentId()
            );

        } catch (NoSuchAlgorithmException | InvalidKeyException ex) {
            throw new UnprocessableException("Unable to verify payment signature");
        }
    }

}
