package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.core.exceptions.UnprocessableException;
import com.firdauscollective.backend.dtos.checkout.*;
import com.firdauscollective.backend.mappers.CartItemMapper;
import com.firdauscollective.backend.models.*;
import com.firdauscollective.backend.repositories.*;
import com.firdauscollective.backend.security.AccountPrincipal;
import com.firdauscollective.backend.utils.UtilityMethods;
import com.firdauscollective.backend.utils.enums.Currency;
import com.firdauscollective.backend.utils.enums.OrderStatus;
import com.firdauscollective.backend.utils.enums.PaymentProvider;
import com.firdauscollective.backend.utils.enums.PaymentStatus;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CheckoutService {

    private final CartItemRepository cartItemRepository;
    private final CartRepository cartRepository;
    private final AddressRepository addressRepository;
    private final OrderRepository orderRepository;
    private final ProductVariantRepository productVariantRepository;
    private final PaymentRepository paymentRepository;

    private final CartItemMapper cartItemMapper;

    private final RazorpayService razorpayService;

    private final double PRICE_PER_UNIT_WEIGHT = 1;

    public CheckoutService(CartItemRepository cartItemRepository, CartRepository cartRepository, AddressRepository addressRepository, OrderRepository orderRepository, ProductVariantRepository productVariantRepository, PaymentRepository paymentRepository, CartItemMapper cartItemMapper, RazorpayService razorpayService) {
        this.cartItemRepository = cartItemRepository;
        this.cartRepository = cartRepository;
        this.addressRepository = addressRepository;
        this.orderRepository = orderRepository;
        this.productVariantRepository = productVariantRepository;
        this.paymentRepository = paymentRepository;
        this.cartItemMapper = cartItemMapper;
        this.razorpayService = razorpayService;
    }

    public PreviewCheckoutResponse getCheckoutPreview() {
        AccountPrincipal account = UtilityMethods.getCurrentAccount();

        CartModel cart = this.cartRepository.findByAccount_Id(account.getAccountId()).orElseThrow(() -> new BadRequestException("No cart found!"));
        List<CartItemModel> items = this.cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(cart.getId());

        int subtotal = 0;
        int discount = 0;
        int shippingCharges = 0;

        for(CartItemModel ci : items) {
            ProductVariantModel pv = ci.getVariant();
            int comparePrice = pv.getComparePrice() != null ? pv.getComparePrice() : pv.getPrice();
            int weight = pv.getWeight() != null ? pv.getWeight() : 0;
            if (pv.getStock() - pv.getReservedStock() < ci.getQuantity()) {
                throw new UnprocessableException("The product named " + ci.getProduct().getTitle() + " is out of stock for this variant");
            }
            subtotal += comparePrice * ci.getQuantity();
            discount += (comparePrice - pv.getPrice()) * ci.getQuantity();
            shippingCharges += (int) (weight * PRICE_PER_UNIT_WEIGHT) * ci.getQuantity();
        }

        return new PreviewCheckoutResponse(
                items.stream().map(this.cartItemMapper::toFullResponse).toList(),
                new PricingResponse(
                        subtotal,
                        discount,
                        shippingCharges,
                        subtotal-discount+shippingCharges,
                        Currency.INR.toString()
                )
        );
    }

    @Transactional
    public CreateOrderResponse createOrder(CreateOrderRequest request) {
        AccountPrincipal account = UtilityMethods.getCurrentAccount();

        AddressModel address = this.addressRepository.findByIdAndAccount_Id(request.addressId(), account.getAccountId()).orElseThrow(
                () -> new ResourceNotFoundException("Address not found!")
        );

        CartModel cart = this.cartRepository.findByAccount_Id(account.getAccountId()).orElseThrow(() -> new BadRequestException("No cart found!"));
        List<CartItemModel> items = this.cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(cart.getId());

        if(items.isEmpty()) throw new BadRequestException("Empty cart");

        int subtotal = 0;
        int discount = 0;
        int shippingCharges = 0;

        OrderModel order = new OrderModel();
        order.setAccount(account.getAccount());
        order.setOrderNumber(UtilityMethods.generateRandomString(10));
        order.setCurrency(Currency.INR);
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setStatus(OrderStatus.PENDING);

        this.mapAddressToOrder(address, order);

        for(CartItemModel ci : items) {
            ProductVariantModel pv = ci.getVariant();
            int comparePrice = pv.getComparePrice() != null ? pv.getComparePrice() : pv.getPrice();
            int weight = pv.getWeight() != null ? pv.getWeight() : 0;
            subtotal += comparePrice * ci.getQuantity();
            discount += (comparePrice - pv.getPrice()) * ci.getQuantity();
            shippingCharges += (int) (weight * PRICE_PER_UNIT_WEIGHT) * ci.getQuantity();

            int reserved = this.productVariantRepository.reserveStock(pv.getId(), ci.getQuantity());
            if (reserved == 0) {
                throw new UnprocessableException("The product named " + ci.getProduct().getTitle() + " is out of stock for this variant");
            }

            OrderItemModel orderItem = new OrderItemModel();

            this.mapProductToOrderItem(ci.getProduct(), orderItem);
            this.mapVariantToOrderItem(pv, orderItem);
            this.mapColorToOrderItem(ci.getColor(), orderItem);

            orderItem.setQuantity(ci.getQuantity());

            order.getOrderItems().add(orderItem);
            orderItem.setOrder(order);
        }

        int totalAmount = subtotal - discount + shippingCharges;

        order.setShippingCharge(shippingCharges);
        order.setDiscount(discount);
        order.setSubtotal(subtotal);
        order.setTotalAmount(totalAmount);

        RazorpayOrderResponse razorpayOrderResponse = this.razorpayService.createOrder(
                new CreateRazorpayOrderRequest(totalAmount, Currency.INR, order.getOrderNumber())
        );

        OrderModel savedOrder = this.orderRepository.save(order);
        PaymentModel payment = new PaymentModel();
        payment.setOrder(savedOrder);
        payment.setCurrency(Currency.INR);
        payment.setProvider(PaymentProvider.RAZORPAY);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setProviderOrderId(razorpayOrderResponse.id());
        payment.setAmount(totalAmount);

        this.paymentRepository.save(payment);

        CreateOrderResponse response = new CreateOrderResponse(
                savedOrder.getId(),
                OrderStatus.PENDING,
                PaymentStatus.PENDING,
                totalAmount,
                Currency.INR.toString(),
                new PaymentResponse(
                        PaymentProvider.RAZORPAY.toString(),
                        razorpayOrderResponse.id(),
                        totalAmount,
                        Currency.INR.toString(),
                        this.razorpayService.getKeyId()
                )
        );

        return response;
    }

    private void mapProductToOrderItem(ProductModel p, OrderItemModel item) {
        item.setProduct(p);
        item.setProductTitle(p.getTitle());
    }

    private void mapVariantToOrderItem(ProductVariantModel pv, OrderItemModel item) {
        item.setVariant(pv);
        item.setVariantSize(pv.getSize());
        item.setVariantPrice(pv.getPrice());
        item.setVariantSizeUnit(pv.getUnit());
    }

    private void mapColorToOrderItem(ProductColorModel pc, OrderItemModel item) {
        item.setColor(pc);
        item.setProductColor(pc.getColor());
        item.setProductLabel(pc.getLabel());
    }

    private void mapAddressToOrder(AddressModel a, OrderModel o) {
        o.setShippingAddress(a.getAddress());
        o.setShippingCity(a.getCity());
        o.setShippingName(a.getName());
        o.setShippingPhone(a.getPhone());
        o.setShippingCountry(a.getCountry());
        o.setShippingState(a.getState());
        o.setShippingPostalCode(a.getPostalCode());
    }

}
