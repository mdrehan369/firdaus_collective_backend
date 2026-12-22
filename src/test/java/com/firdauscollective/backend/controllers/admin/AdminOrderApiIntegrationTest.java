package com.firdauscollective.backend.controllers.admin;

import com.firdauscollective.backend.models.AccountModel;
import com.firdauscollective.backend.models.CategoryModel;
import com.firdauscollective.backend.models.OrderItemModel;
import com.firdauscollective.backend.models.OrderModel;
import com.firdauscollective.backend.models.PaymentModel;
import com.firdauscollective.backend.models.ProductColorModel;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.models.ProductVariantModel;
import com.firdauscollective.backend.models.SubCategoryModel;
import com.firdauscollective.backend.repositories.AccountRepository;
import com.firdauscollective.backend.repositories.CategoryRepository;
import com.firdauscollective.backend.repositories.OrderRepository;
import com.firdauscollective.backend.repositories.PaymentRepository;
import com.firdauscollective.backend.repositories.ProductRepository;
import com.firdauscollective.backend.repositories.SubCategoryRepository;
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
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(authorities = "ADMIN")
class AdminOrderApiIntegrationTest {

    private static final String BASE_PATH = "/api/v1/admin/orders/order";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SubCategoryRepository subCategoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Test
    void updateOrderStatus_followsFulfilmentLifecycle() throws Exception {
        OrderModel order = saveOrder(OrderStatus.CONFIRMED, PaymentStatus.SUCCESS, 10, 2);

        for (OrderStatus next : new OrderStatus[]{OrderStatus.PROCESSING, OrderStatus.SHIPPED, OrderStatus.DELIVERED}) {
            mockMvc.perform(patch(statusPath(order.getOrderNumber()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"" + next + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Updated!"))
                    .andExpect(jsonPath("$.data.status").value(next.name()));
        }

        flushAndClear();
        assertThat(orderRepository.findByOrderNumber(order.getOrderNumber()).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.DELIVERED);
    }

    @Test
    void updateOrderStatus_pendingToConfirmed_withSuccessfulPayment() throws Exception {
        OrderModel order = saveOrder(OrderStatus.PENDING, PaymentStatus.SUCCESS, 10, 2);

        mockMvc.perform(patch(statusPath(order.getOrderNumber()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CONFIRMED"));

        flushAndClear();
        assertThat(orderRepository.findByOrderNumber(order.getOrderNumber()).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.CONFIRMED);
    }

    @Test
    void updateOrderStatus_pendingToConfirmed_withoutSuccessfulPayment_returnsBadRequest() throws Exception {
        OrderModel order = saveOrder(OrderStatus.PENDING, PaymentStatus.PENDING, 10, 2);

        mockMvc.perform(patch(statusPath(order.getOrderNumber()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("Order payment has not been confirmed"));

        flushAndClear();
        assertThat(orderRepository.findByOrderNumber(order.getOrderNumber()).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void updateOrderStatus_pendingToCancelled_releasesReservedStock() throws Exception {
        OrderModel order = saveOrder(OrderStatus.PENDING, PaymentStatus.PENDING, 10, 2);
        ProductVariantModel variant = order.getOrderItems().get(0).getVariant();
        assertThat(variant.getReservedStock()).isEqualTo(2);

        mockMvc.perform(patch(statusPath(order.getOrderNumber()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        flushAndClear();
        assertThat(orderRepository.findByOrderNumber(order.getOrderNumber()).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.CANCELLED);
        ProductVariantModel updatedVariant = entityManager.find(ProductVariantModel.class, variant.getId());
        assertThat(updatedVariant.getStock()).isEqualTo(10);
        assertThat(updatedVariant.getReservedStock()).isEqualTo(0);
    }

    @Test
    void updateOrderStatus_confirmedToCancelled_onlyChangesOrderStatus() throws Exception {
        OrderModel order = saveOrder(OrderStatus.CONFIRMED, PaymentStatus.SUCCESS, 8, 0);
        savePayment(order, "order_paid", PaymentStatus.SUCCESS);
        flushAndClear();

        mockMvc.perform(patch(statusPath(order.getOrderNumber()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));

        flushAndClear();
        ProductVariantModel variant = entityManager.find(ProductVariantModel.class,
                order.getOrderItems().get(0).getVariant().getId());
        assertThat(variant.getStock()).isEqualTo(8);
        assertThat(variant.getReservedStock()).isEqualTo(0);
        assertThat(paymentRepository.findAll().get(0).getStatus()).isEqualTo(PaymentStatus.SUCCESS);
    }

    @Test
    void updateOrderStatus_rejectsInvalidTransitions() throws Exception {
        OrderModel pending = saveOrder(OrderStatus.PENDING, PaymentStatus.PENDING, 10, 2);
        mockMvc.perform(patch(statusPath(pending.getOrderNumber()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHIPPED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("Cannot change order status from PENDING to SHIPPED"));

        OrderModel delivered = saveOrder(OrderStatus.DELIVERED, PaymentStatus.SUCCESS, 10, 2);
        mockMvc.perform(patch(statusPath(delivered.getOrderNumber()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("Cannot change order status from DELIVERED to CANCELLED"));

        OrderModel processing = saveOrder(OrderStatus.PROCESSING, PaymentStatus.SUCCESS, 10, 2);
        mockMvc.perform(patch(statusPath(processing.getOrderNumber()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PROCESSING\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("Cannot change order status from PROCESSING to PROCESSING"));

        flushAndClear();
        assertThat(orderRepository.findByOrderNumber(pending.getOrderNumber()).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void updateOrderStatus_unknownOrder_returnsNotFound() throws Exception {
        mockMvc.perform(patch(statusPath("ORD-UNKNOWN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PROCESSING\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.title").value("Resource Not Found"));
    }

    @Test
    void updateOrderStatus_validatesRequest() throws Exception {
        OrderModel order = saveOrder(OrderStatus.CONFIRMED, PaymentStatus.SUCCESS, 10, 2);

        mockMvc.perform(patch(statusPath(order.getOrderNumber()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.errors.status").value("Order status is required"));
    }

    @Test
    @WithMockUser(authorities = "CUSTOMER")
    void updateOrderStatus_requiresAdminAuthority() throws Exception {
        OrderModel order = saveOrder(OrderStatus.CONFIRMED, PaymentStatus.SUCCESS, 10, 2);

        mockMvc.perform(patch(statusPath(order.getOrderNumber()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PROCESSING\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithAnonymousUser
    void updateOrderStatus_requiresAuthentication() throws Exception {
        mockMvc.perform(patch(statusPath("ORD-12345678"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PROCESSING\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void openApiDocs_describeUpdateOrderStatusOperation() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/admin/orders/order/{orderNumber}/status'].patch.tags[0]")
                        .value("Admin - Orders"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/orders/order/{orderNumber}/status'].patch.operationId")
                        .value("updateOrderStatus"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/orders/order/{orderNumber}/status'].patch.security[0].bearerAuth")
                        .isArray())
                .andExpect(jsonPath("$.paths['/api/v1/admin/orders/order/{orderNumber}/status'].patch.responses['400'].description")
                        .value("Invalid request body or invalid status transition"))
                .andExpect(jsonPath("$.components.schemas.UpdateOrderStatusRequest.properties.status.description")
                        .value("Next status in the order lifecycle"));
    }

    private String statusPath(String orderNumber) {
        return BASE_PATH + "/" + orderNumber + "/status";
    }

    private OrderModel saveOrder(OrderStatus status, PaymentStatus paymentStatus, int stock, int reservedStock) {
        AccountModel account = new AccountModel();
        account.setEmail("order-" + UUID.randomUUID() + "@example.com");
        account.setName("Order User");
        account.setRole(AccountRole.CUSTOMER);
        account.setVerified(true);
        accountRepository.save(account);

        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        CategoryModel category = new CategoryModel();
        category.setName("order-category-" + suffix);
        categoryRepository.save(category);

        SubCategoryModel subCategory = new SubCategoryModel();
        subCategory.setName("order-subcategory-" + suffix);
        subCategory.setCategory(category);
        subCategoryRepository.save(subCategory);

        ProductModel product = new ProductModel();
        product.setTitle("Order Product " + suffix);
        product.setSlug(suffix);
        product.setIsPublished(true);
        product.setDetails("Details for order product");
        product.setMinPrice(1000);
        product.setCategory(category);
        product.setSubCategory(subCategory);

        ProductVariantModel variant = new ProductVariantModel(ProductSizeUnit.CM, 100, 2000, 1000, 10f, stock);
        variant.setReservedStock(reservedStock);
        ProductColorModel color = new ProductColorModel("#111111", "Black");
        product.addVariant(variant);
        product.addColor(color);
        ProductModel savedProduct = productRepository.save(product);
        ProductVariantModel savedVariant = savedProduct.getProductVariants().get(0);
        ProductColorModel savedColor = savedProduct.getProductColors().get(0);

        OrderModel order = new OrderModel();
        order.setAccount(account);
        order.setOrderNumber("ORD-" + suffix);
        order.setCurrency(Currency.INR);
        order.setPaymentStatus(paymentStatus);
        order.setStatus(status);
        order.setSubtotal(2000);
        order.setDiscount(0);
        order.setShippingCharge(100);
        order.setTotalAmount(2100);
        order.setShippingName("Order User");
        order.setShippingPhone("9999999999");
        order.setShippingAddress("Street 1");
        order.setShippingCity("Kolkata");
        order.setShippingState("West Bengal");
        order.setShippingPostalCode("700001");
        order.setShippingCountry("INDIA");

        OrderItemModel item = new OrderItemModel();
        item.setOrder(order);
        item.setProduct(savedProduct);
        item.setVariant(savedVariant);
        item.setColor(savedColor);
        item.setProductTitle(savedProduct.getTitle());
        item.setVariantSize(savedVariant.getSize());
        item.setVariantPrice(savedVariant.getPrice());
        item.setVariantSizeUnit(savedVariant.getUnit());
        item.setProductColor(savedColor.getColor());
        item.setProductLabel(savedColor.getLabel());
        item.setQuantity(2);
        order.getOrderItems().add(item);
        return orderRepository.save(order);
    }

    private void savePayment(OrderModel order, String providerOrderId, PaymentStatus status) {
        PaymentModel payment = new PaymentModel();
        payment.setOrder(order);
        payment.setProvider(PaymentProvider.RAZORPAY);
        payment.setProviderOrderId(providerOrderId);
        payment.setStatus(status);
        payment.setAmount(order.getTotalAmount());
        payment.setCurrency(Currency.INR);
        paymentRepository.save(payment);
    }

    private void flushAndClear() {
        this.entityManager.flush();
        this.entityManager.clear();
    }
}
