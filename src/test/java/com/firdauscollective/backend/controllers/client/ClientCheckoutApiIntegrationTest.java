package com.firdauscollective.backend.controllers.client;

import com.firdauscollective.backend.models.AccountModel;
import com.firdauscollective.backend.models.AddressModel;
import com.firdauscollective.backend.models.CartItemModel;
import com.firdauscollective.backend.models.CartModel;
import com.firdauscollective.backend.models.CategoryModel;
import com.firdauscollective.backend.models.OrderModel;
import com.firdauscollective.backend.models.PaymentModel;
import com.firdauscollective.backend.models.ProductColorModel;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.models.ProductVariantModel;
import com.firdauscollective.backend.models.SubCategoryModel;
import com.firdauscollective.backend.repositories.AccountRepository;
import com.firdauscollective.backend.repositories.AddressRepository;
import com.firdauscollective.backend.repositories.CartItemRepository;
import com.firdauscollective.backend.repositories.CartRepository;
import com.firdauscollective.backend.repositories.CategoryRepository;
import com.firdauscollective.backend.repositories.OrderRepository;
import com.firdauscollective.backend.repositories.PaymentRepository;
import com.firdauscollective.backend.repositories.ProductRepository;
import com.firdauscollective.backend.repositories.SubCategoryRepository;
import com.firdauscollective.backend.security.JwtService;
import com.firdauscollective.backend.services.RazorpayService;
import com.firdauscollective.backend.utils.enums.AccountRole;
import com.firdauscollective.backend.utils.enums.Currency;
import com.firdauscollective.backend.utils.enums.OrderStatus;
import com.firdauscollective.backend.utils.enums.PaymentProvider;
import com.firdauscollective.backend.utils.enums.PaymentStatus;
import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ClientCheckoutApiIntegrationTest {

    private static final String PREVIEW_PATH = "/api/v1/checkout/preview";
    private static final String ORDER_PATH = "/api/v1/checkout/order";
    private static final String VERIFY_PATH = "/api/v1/payments/verify";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SubCategoryRepository subCategoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @MockitoBean
    private RazorpayService razorpayService;

    @Test
    void preview_returnsPricingAndItems() throws Exception {
        AccountModel account = saveAccount("checkout-preview@example.com");
        saveCartItem(account, 2, 10, 0);
        flushAndClear();

        mockMvc.perform(get(PREVIEW_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(account)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].quantity").value(2))
                .andExpect(jsonPath("$.data.pricing.subtotal").value(4000))
                .andExpect(jsonPath("$.data.pricing.discount").value(2000))
                .andExpect(jsonPath("$.data.pricing.shippingCharges").value(200))
                .andExpect(jsonPath("$.data.pricing.totalAmount").value(2200))
                .andExpect(jsonPath("$.data.pricing.currency").value("INR"));
    }

    @Test
    void preview_requiresAuthentication() throws Exception {
        mockMvc.perform(get(PREVIEW_PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void createOrder_createsPendingOrderPaymentAndReservesStock() throws Exception {
        AccountModel account = saveAccount("checkout-create@example.com");
        AddressModel address = saveAddress(account);
        ProductFixture fixture = saveCartItem(account, 2, 10, 0);
        flushAndClear();

        when(razorpayService.createOrder(any())).thenReturn(new com.firdauscollective.backend.dtos.checkout.RazorpayOrderResponse(
                2200L, 2200L, 0L, 0, 1L, "INR", "order", "order_123", null, "rcpt", "created"
        ));
        when(razorpayService.getKeyId()).thenReturn("rzp_test_key");

        mockMvc.perform(post(ORDER_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(account))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":" + address.getId() + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.orderStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.paymentStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.amount").value(2200))
                .andExpect(jsonPath("$.data.currency").value("INR"))
                .andExpect(jsonPath("$.data.payment.provider").value("RAZORPAY"))
                .andExpect(jsonPath("$.data.payment.razorpayOrderId").value("order_123"))
                .andExpect(jsonPath("$.data.payment.keyId").value("rzp_test_key"));

        flushAndClear();

        assertThat(orderRepository.count()).isEqualTo(1);
        assertThat(paymentRepository.count()).isEqualTo(1);
        OrderModel order = orderRepository.findAll().get(0);
        PaymentModel payment = paymentRepository.findAll().get(0);
        ProductVariantModel variant = entityManager.find(ProductVariantModel.class, fixture.variant().getId());

        assertThat(order.getOrderItems()).hasSize(1);
        assertThat(order.getOrderItems().get(0).getQuantity()).isEqualTo(2);
        assertThat(order.getTotalAmount()).isEqualTo(2200);
        assertThat(payment.getProviderOrderId()).isEqualTo("order_123");
        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(variant.getStock()).isEqualTo(10);
        assertThat(variant.getReservedStock()).isEqualTo(2);
    }

    @Test
    void createOrder_rejectsEmptyCart() throws Exception {
        AccountModel account = saveAccount("checkout-empty@example.com");
        AddressModel address = saveAddress(account);
        CartModel cart = new CartModel();
        cart.setAccount(account);
        cartRepository.save(cart);
        flushAndClear();

        mockMvc.perform(post(ORDER_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(account))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":" + address.getId() + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").value("Bad Request"));
    }

    @Test
    void createOrder_rejectsInsufficientStock() throws Exception {
        AccountModel account = saveAccount("checkout-stock@example.com");
        AddressModel address = saveAddress(account);
        saveCartItem(account, 3, 2, 0);
        flushAndClear();

        mockMvc.perform(post(ORDER_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(account))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":" + address.getId() + "}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors.title").value("Unprocessable Request"));
    }

    @Test
    void createOrder_validatesRequest() throws Exception {
        AccountModel account = saveAccount("checkout-validate@example.com");
        flushAndClear();

        mockMvc.perform(post(ORDER_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(account))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"addressId\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.errors.addressId").value("Address id must be greater than 0"));
    }

    @Test
    void verifyPayment_confirmsOrderCommitsStockAndClearsCart() throws Exception {
        AccountModel account = saveAccount("verify-success@example.com");
        ProductFixture fixture = saveCartItem(account, 2, 10, 2);
        OrderModel order = saveOrder(account, fixture, 2, 2200);
        savePayment(order, "order_ok", PaymentStatus.PENDING, null);
        flushAndClear();

        when(razorpayService.verifyRazorpayPayment("order_ok", "pay_ok", "sig_ok")).thenReturn(true);

        mockMvc.perform(post(VERIFY_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(account))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId":"order_ok","paymentId":"pay_ok","signature":"sig_ok"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.orderStatus").value("CONFIRMED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.data.paymentId").value("pay_ok"));

        flushAndClear();

        OrderModel savedOrder = orderRepository.findAll().get(0);
        PaymentModel savedPayment = paymentRepository.findAll().get(0);
        ProductVariantModel variant = entityManager.find(ProductVariantModel.class, fixture.variant().getId());
        CartModel cart = cartRepository.findByAccount_Id(account.getId()).orElseThrow();

        assertThat(savedOrder.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(savedOrder.getPaymentStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(savedPayment.getStatus()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(savedPayment.getProviderPaymentId()).isEqualTo("pay_ok");
        assertThat(variant.getStock()).isEqualTo(8);
        assertThat(variant.getReservedStock()).isEqualTo(0);
        assertThat(cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(cart.getId())).isEmpty();
    }

    @Test
    void verifyPayment_invalidSignature_marksFailedAndReleasesStock() throws Exception {
        AccountModel account = saveAccount("verify-fail@example.com");
        ProductFixture fixture = saveCartItem(account, 2, 10, 2);
        OrderModel order = saveOrder(account, fixture, 2, 2200);
        savePayment(order, "order_bad", PaymentStatus.PENDING, null);
        flushAndClear();

        when(razorpayService.verifyRazorpayPayment("order_bad", "pay_bad", "sig_bad")).thenReturn(false);

        mockMvc.perform(post(VERIFY_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(account))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId":"order_bad","paymentId":"pay_bad","signature":"sig_bad"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").value("Bad Request"));

        flushAndClear();

        OrderModel savedOrder = orderRepository.findAll().get(0);
        PaymentModel savedPayment = paymentRepository.findAll().get(0);
        ProductVariantModel variant = entityManager.find(ProductVariantModel.class, fixture.variant().getId());

        assertThat(savedOrder.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(savedOrder.getPaymentStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(savedPayment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(variant.getStock()).isEqualTo(10);
        assertThat(variant.getReservedStock()).isEqualTo(0);
    }

    @Test
    void verifyPayment_rejectsOtherUsersPayment() throws Exception {
        AccountModel owner = saveAccount("verify-owner@example.com");
        AccountModel other = saveAccount("verify-other@example.com");
        ProductFixture fixture = saveCartItem(owner, 1, 10, 1);
        OrderModel order = saveOrder(owner, fixture, 1, 1100);
        savePayment(order, "order_other", PaymentStatus.PENDING, null);
        flushAndClear();

        when(razorpayService.verifyRazorpayPayment(eq("order_other"), eq("pay_other"), eq("sig_other"))).thenReturn(true);

        mockMvc.perform(post(VERIFY_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(other))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId":"order_other","paymentId":"pay_other","signature":"sig_other"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errors.title").value("Forbidden Request"));
    }

    @Test
    void verifyPayment_isIdempotentForProcessedPayment() throws Exception {
        AccountModel account = saveAccount("verify-idem@example.com");
        ProductFixture fixture = saveCartItem(account, 1, 10, 0);
        OrderModel order = saveOrder(account, fixture, 1, 1100);
        order.setStatus(OrderStatus.CONFIRMED);
        order.setPaymentStatus(PaymentStatus.SUCCESS);
        savePayment(order, "order_done", PaymentStatus.SUCCESS, "pay_done");
        flushAndClear();

        mockMvc.perform(post(VERIFY_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(account))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId":"order_done","paymentId":"pay_done","signature":"sig_done"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderStatus").value("CONFIRMED"))
                .andExpect(jsonPath("$.data.paymentStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.data.paymentId").value("pay_done"));
    }

    @Test
    void verifyPayment_validatesRequest() throws Exception {
        AccountModel account = saveAccount("verify-validate@example.com");
        flushAndClear();

        mockMvc.perform(post(VERIFY_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(account))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId":"","paymentId":"","signature":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.errors.orderId").value("Order id is required"))
                .andExpect(jsonPath("$.errors.errors.paymentId").value("Payment id is required"))
                .andExpect(jsonPath("$.errors.errors.signature").value("Signature is required"));
    }

    @Test
    void openApiDocs_describeCheckoutAndPaymentOperations() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/checkout/preview'].get.tags[0]").value("Checkout"))
                .andExpect(jsonPath("$.paths['/api/v1/checkout/preview'].get.operationId").value("getCheckoutPreview"))
                .andExpect(jsonPath("$.paths['/api/v1/checkout/order'].post.tags[0]").value("Checkout"))
                .andExpect(jsonPath("$.paths['/api/v1/checkout/order'].post.operationId").value("createCheckoutOrder"))
                .andExpect(jsonPath("$.paths['/api/v1/payments/verify'].post.tags[0]").value("Payments"))
                .andExpect(jsonPath("$.paths['/api/v1/payments/verify'].post.operationId").value("verifyPayment"))
                .andExpect(jsonPath("$.paths['/api/v1/checkout/preview'].get.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/v1/checkout/order'].post.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/v1/payments/verify'].post.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.components.schemas.CreateOrderRequest.properties.addressId.description").value("Selected checkout address identifier"))
                .andExpect(jsonPath("$.components.schemas.VerifyPaymentRequest.properties.paymentId.description").value("Razorpay payment identifier"))
                .andExpect(jsonPath("$.components.schemas.PricingResponse.properties.totalAmount.description").value("Total payable amount in paise"))
                .andExpect(jsonPath("$.paths['/api/v1/payments/verify'].post.responses['403'].description").value("Payment does not belong to the current user"));
    }

    private OrderModel saveOrder(AccountModel account, ProductFixture fixture, int quantity, int totalAmount) {
        OrderModel order = new OrderModel();
        order.setAccount(account);
        order.setOrderNumber("ORD-" + UUID.randomUUID().toString().substring(0, 8));
        order.setCurrency(Currency.INR);
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setStatus(OrderStatus.PENDING);
        order.setSubtotal(2000 * quantity);
        order.setDiscount(1000 * quantity);
        order.setShippingCharge(100 * quantity);
        order.setTotalAmount(totalAmount);
        order.setShippingName("Checkout User");
        order.setShippingPhone("9999999999");
        order.setShippingAddress("Street 1");
        order.setShippingCity("Kolkata");
        order.setShippingState("West Bengal");
        order.setShippingPostalCode("700001");
        order.setShippingCountry("INDIA");

        com.firdauscollective.backend.models.OrderItemModel item = new com.firdauscollective.backend.models.OrderItemModel();
        item.setOrder(order);
        item.setProduct(fixture.product());
        item.setVariant(fixture.variant());
        item.setColor(fixture.color());
        item.setProductTitle(fixture.product().getTitle());
        item.setVariantSize(fixture.variant().getSize());
        item.setVariantPrice(fixture.variant().getPrice());
        item.setVariantSizeUnit(fixture.variant().getUnit());
        item.setProductColor(fixture.color().getColor());
        item.setProductLabel(fixture.color().getLabel());
        item.setQuantity(quantity);
        order.getOrderItems().add(item);
        return orderRepository.save(order);
    }

    private PaymentModel savePayment(OrderModel order, String providerOrderId, PaymentStatus status, String providerPaymentId) {
        PaymentModel payment = new PaymentModel();
        payment.setOrder(order);
        payment.setProvider(PaymentProvider.RAZORPAY);
        payment.setProviderOrderId(providerOrderId);
        payment.setProviderPaymentId(providerPaymentId);
        payment.setStatus(status);
        payment.setAmount(order.getTotalAmount());
        payment.setCurrency(Currency.INR);
        return paymentRepository.save(payment);
    }

    private ProductFixture saveCartItem(AccountModel account, int quantity, int stock, int reservedStock) {
        CartModel cart = new CartModel();
        cart.setAccount(account);
        cartRepository.save(cart);
        ProductFixture fixture = saveProduct("Checkout Product", stock);
        ProductVariantModel managedVariant = entityManager.find(ProductVariantModel.class, fixture.variant().getId());
        managedVariant.setReservedStock(reservedStock);
        CartItemModel item = new CartItemModel();
        item.setCart(cart);
        item.setProduct(fixture.product());
        item.setVariant(managedVariant);
        item.setColor(fixture.color());
        item.setQuantity(quantity);
        cartItemRepository.save(item);
        return fixture;
    }

    private AddressModel saveAddress(AccountModel account) {
        AddressModel address = new AddressModel();
        address.setAccount(account);
        address.setName("Checkout User");
        address.setPhone("9999999999");
        address.setAddress("Street 1");
        address.setCity("Kolkata");
        address.setState("West Bengal");
        address.setPostalCode("700001");
        address.setCountry("INDIA");
        return addressRepository.save(address);
    }

    private String tokenFor(AccountModel account) {
        return this.jwtService.generateToken(User.withUsername(account.getEmail())
                .password("secret")
                .roles(account.getRole().name())
                .build());
    }

    private AccountModel saveAccount(String email) {
        AccountModel account = new AccountModel();
        account.setEmail(email);
        account.setName("Checkout User");
        account.setRole(AccountRole.CUSTOMER);
        account.setVerified(true);
        return this.accountRepository.save(account);
    }

    private ProductFixture saveProduct(String title, int stock) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        CategoryModel category = saveCategory("checkout-category-" + suffix);
        SubCategoryModel subCategory = saveSubCategory(category, "checkout-subcategory-" + suffix);

        ProductModel product = new ProductModel();
        product.setTitle(title + " " + suffix);
        product.setSlug(suffix);
        product.setIsPublished(true);
        product.setDetails("Details for " + title);
        product.setMinPrice(1000);
        product.setCategory(category);
        product.setSubCategory(subCategory);

        ProductVariantModel variant = new ProductVariantModel(
                ProductSizeUnit.CM, 100, 2000, 1000, 10f, stock
        );
        ProductColorModel color = new ProductColorModel("#111111", "Black");
        product.addVariant(variant);
        product.addColor(color);

        ProductModel savedProduct = this.productRepository.save(product);
        return new ProductFixture(
                savedProduct,
                savedProduct.getProductVariants().get(0),
                savedProduct.getProductColors().get(0)
        );
    }

    private CategoryModel saveCategory(String name) {
        CategoryModel category = new CategoryModel();
        category.setName(name);
        return this.categoryRepository.save(category);
    }

    private SubCategoryModel saveSubCategory(CategoryModel category, String name) {
        SubCategoryModel subCategory = new SubCategoryModel();
        subCategory.setName(name);
        subCategory.setCategory(category);
        return this.subCategoryRepository.save(subCategory);
    }

    private void flushAndClear() {
        this.entityManager.flush();
        this.entityManager.clear();
    }

    private record ProductFixture(
            ProductModel product,
            ProductVariantModel variant,
            ProductColorModel color
    ) {
    }
}
