package com.firdauscollective.backend.controllers.admin;

import com.firdauscollective.backend.models.AccountModel;
import com.firdauscollective.backend.models.CartModel;
import com.firdauscollective.backend.models.CategoryModel;
import com.firdauscollective.backend.models.OrderItemModel;
import com.firdauscollective.backend.models.OrderModel;
import com.firdauscollective.backend.models.PaymentModel;
import com.firdauscollective.backend.models.ProductColorModel;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.models.ProductVariantModel;
import com.firdauscollective.backend.models.SubCategoryModel;
import com.firdauscollective.backend.repositories.AccountRepository;
import com.firdauscollective.backend.repositories.CartRepository;
import com.firdauscollective.backend.repositories.CategoryRepository;
import com.firdauscollective.backend.repositories.OrderRepository;
import com.firdauscollective.backend.repositories.PaymentRepository;
import com.firdauscollective.backend.repositories.ProductRepository;
import com.firdauscollective.backend.repositories.SubCategoryRepository;
import com.firdauscollective.backend.utils.enums.AccountRole;
import com.firdauscollective.backend.utils.enums.Currency;
import com.firdauscollective.backend.utils.enums.OAuthProvider;
import com.firdauscollective.backend.utils.enums.OrderStatus;
import com.firdauscollective.backend.utils.enums.PaymentProvider;
import com.firdauscollective.backend.utils.enums.PaymentStatus;
import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(authorities = "ADMIN")
class CustomerApiIntegrationTest {

    private static final String BASE_PATH = "/api/v1/admin/customers";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private SubCategoryRepository subCategoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void getCustomers_returnsVerifiedCustomersWithPagination() throws Exception {
        saveCustomer("alice@example.com", "Alice", true, OAuthProvider.GOOGLE);
        saveCustomer("bob@example.com", "Bob", true, null);
        saveCustomer("unverified@example.com", "Unverified", false, null);
        saveAdmin("admin@example.com");
        flushAndClear();

        mockMvc.perform(get(BASE_PATH).param("page", "1").param("limit", "10").param("sortBy", "createdAt").param("sortDir", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[*].email", org.hamcrest.Matchers.containsInAnyOrder("alice@example.com", "bob@example.com")))
                .andExpect(jsonPath("$.data.items[?(@.email=='alice@example.com')].isVerified").value(true))
                .andExpect(jsonPath("$.data.items[?(@.email=='alice@example.com')].oAuthProvider").value("GOOGLE"))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.limit").value(10))
                .andExpect(jsonPath("$.data.totalItems").value(2))
                .andExpect(jsonPath("$.data.totalPages").value(1))
                .andExpect(jsonPath("$.data.hasNext").value(false))
                .andExpect(jsonPath("$.data.hasPrevious").value(false));
    }

    @Test
    void getCustomerMetrics_returnsLastMonthOrderAndRevenueMetrics() throws Exception {
        saveCustomer("verified@example.com", "Verified", true, null);
        saveCustomer("not-verified@example.com", "Not Verified", false, null);
        saveGuestCart();

        ProductFixture fixture = saveProductFixture();
        AccountModel orderOwner = accountRepository.findByEmail("verified@example.com").orElseThrow();

        saveOrder(orderOwner, fixture, OrderStatus.CONFIRMED, LocalDateTime.now().minusDays(5), PaymentStatus.SUCCESS, 5000);
        saveOrder(orderOwner, fixture, OrderStatus.SHIPPED, LocalDateTime.now().minusDays(2), PaymentStatus.SUCCESS, 2500);
        saveOrder(orderOwner, fixture, OrderStatus.PENDING, LocalDateTime.now().minusDays(1), PaymentStatus.SUCCESS, 9999);
        saveOrder(orderOwner, fixture, OrderStatus.CANCELLED, LocalDateTime.now().minusDays(1), PaymentStatus.SUCCESS, 8888);
        saveOrder(orderOwner, fixture, OrderStatus.DELIVERED, LocalDateTime.now().minusDays(40), PaymentStatus.SUCCESS, 7777);
        saveOrder(orderOwner, fixture, OrderStatus.CONFIRMED, LocalDateTime.now().minusDays(3), PaymentStatus.FAILED, 3333);
        flushAndClear();

        mockMvc.perform(get(BASE_PATH + "/metrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalCustomers").value(2))
                .andExpect(jsonPath("$.data.verifiedCustomers").value(1))
                .andExpect(jsonPath("$.data.totalOrdersThisMonth").value(3))
                .andExpect(jsonPath("$.data.totalRevenueThisMonth").value(26387));
    }

    @Test
    @WithMockUser(authorities = "CUSTOMER")
    void customerEndpoints_requireAdminAuthority() throws Exception {
        mockMvc.perform(get(BASE_PATH)).andExpect(status().isForbidden());
        mockMvc.perform(get(BASE_PATH + "/metrics")).andExpect(status().isForbidden());
    }

    @Test
    @WithAnonymousUser
    void customerEndpoints_requireAuthentication() throws Exception {
        mockMvc.perform(get(BASE_PATH)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(BASE_PATH + "/metrics")).andExpect(status().isUnauthorized());
    }

    @Test
    void openApiDocs_describeCustomerOperations() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/admin/customers'].get.tags[0]").value("Admin - Customers"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/customers'].get.operationId").value("getCustomers"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/customers/metrics'].get.tags[0]").value("Admin - Customers"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/customers/metrics'].get.operationId").value("getCustomerMetrics"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/customers/metrics'].get.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.components.schemas.CustomerResponse.properties.oAuthProvider.description")
                        .value("OAuth provider used by the account, if any"))
                .andExpect(jsonPath("$.components.schemas.CustomerMetricsResponse.properties.totalRevenueThisMonth.description")
                        .value("Revenue in paise from successful payments created in the last month"));
    }

    private AccountModel saveCustomer(String email, String name, boolean verified, OAuthProvider provider) {
        AccountModel account = new AccountModel();
        account.setEmail(email);
        account.setName(name);
        account.setRole(AccountRole.CUSTOMER);
        account.setVerified(verified);
        account.setOAuthProvider(provider);
        AccountModel saved = accountRepository.save(account);
        entityManager.flush();
        entityManager.createNativeQuery("update accounts set created_at = :createdAt where id = :id")
                .setParameter("createdAt", LocalDateTime.now().minusDays(10).plusNanos(saved.getId() * 1_000_000L))
                .setParameter("id", saved.getId())
                .executeUpdate();
        return saved;
    }

    private void saveAdmin(String email) {
        AccountModel account = new AccountModel();
        account.setEmail(email);
        account.setName("Admin");
        account.setRole(AccountRole.ADMIN);
        account.setVerified(true);
        accountRepository.save(account);
    }

    private void saveGuestCart() {
        CartModel cart = new CartModel();
        cart.setGuestId("guest-" + UUID.randomUUID());
        cartRepository.save(cart);
    }

    private OrderModel saveOrder(AccountModel account, ProductFixture fixture, OrderStatus status, LocalDateTime createdAt,
                                 PaymentStatus paymentStatus, int amount) {
        OrderModel order = new OrderModel();
        order.setAccount(account);
        order.setOrderNumber("ORD-" + UUID.randomUUID().toString().substring(0, 8));
        order.setCurrency(Currency.INR);
        order.setPaymentStatus(paymentStatus);
        order.setStatus(status);
        order.setSubtotal(amount);
        order.setDiscount(0);
        order.setShippingCharge(0);
        order.setTotalAmount(amount);
        order.setShippingName("Order User");
        order.setShippingPhone("9999999999");
        order.setShippingAddress("Street 1");
        order.setShippingCity("Kolkata");
        order.setShippingState("West Bengal");
        order.setShippingPostalCode("700001");
        order.setShippingCountry("INDIA");

        OrderItemModel item = new OrderItemModel();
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
        item.setQuantity(1);
        order.getOrderItems().add(item);
        OrderModel saved = orderRepository.save(order);
        entityManager.flush();
        entityManager.createNativeQuery("update orders set created_at = :createdAt where id = :id")
                .setParameter("createdAt", createdAt)
                .setParameter("id", saved.getId())
                .executeUpdate();

        PaymentModel payment = new PaymentModel();
        payment.setOrder(saved);
        payment.setProvider(PaymentProvider.RAZORPAY);
        payment.setProviderOrderId("rp-order-" + UUID.randomUUID());
        payment.setProviderPaymentId("rp-pay-" + UUID.randomUUID());
        payment.setStatus(paymentStatus);
        payment.setAmount(amount);
        payment.setCurrency(Currency.INR);
        paymentRepository.save(payment);
        entityManager.flush();
        entityManager.createNativeQuery("update payments set created_at = :createdAt where order_id = :orderId")
                .setParameter("createdAt", createdAt)
                .setParameter("orderId", saved.getId())
                .executeUpdate();
        return saved;
    }

    private ProductFixture saveProductFixture() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        CategoryModel category = new CategoryModel();
        category.setName("customer-category-" + suffix);
        categoryRepository.save(category);

        SubCategoryModel subCategory = new SubCategoryModel();
        subCategory.setName("customer-subcategory-" + suffix);
        subCategory.setCategory(category);
        subCategoryRepository.save(subCategory);

        ProductModel product = new ProductModel();
        product.setTitle("Customer Product " + suffix);
        product.setSlug(suffix);
        product.setIsPublished(true);
        product.setDetails("Details");
        product.setMinPrice(1000);
        product.setCategory(category);
        product.setSubCategory(subCategory);

        ProductVariantModel variant = new ProductVariantModel(ProductSizeUnit.CM, 100, 2000, 1000, 10f, 10);
        ProductColorModel color = new ProductColorModel("#111111", "Black");
        product.addVariant(variant);
        product.addColor(color);
        ProductModel saved = productRepository.save(product);
        return new ProductFixture(saved, saved.getProductVariants().get(0), saved.getProductColors().get(0));
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private record ProductFixture(ProductModel product, ProductVariantModel variant, ProductColorModel color) {
    }
}
