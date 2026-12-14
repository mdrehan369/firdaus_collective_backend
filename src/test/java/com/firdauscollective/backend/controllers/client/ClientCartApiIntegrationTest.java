package com.firdauscollective.backend.controllers.client;

import com.firdauscollective.backend.models.AccountModel;
import com.firdauscollective.backend.models.CartItemModel;
import com.firdauscollective.backend.models.CartModel;
import com.firdauscollective.backend.models.CategoryModel;
import com.firdauscollective.backend.models.ProductColorModel;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.models.ProductVariantModel;
import com.firdauscollective.backend.models.SubCategoryModel;
import com.firdauscollective.backend.repositories.AccountRepository;
import com.firdauscollective.backend.repositories.CartItemRepository;
import com.firdauscollective.backend.repositories.CartRepository;
import com.firdauscollective.backend.repositories.CategoryRepository;
import com.firdauscollective.backend.repositories.ProductRepository;
import com.firdauscollective.backend.repositories.SubCategoryRepository;
import com.firdauscollective.backend.security.JwtService;
import com.firdauscollective.backend.utils.enums.AccountRole;
import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import jakarta.persistence.EntityManager;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ClientCartApiIntegrationTest {

    private static final String BASE_PATH = "/api/v1/carts";
    private static final String GUEST_COOKIE = "guestId";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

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
    private CartRepository cartRepository;

    @Autowired
    private CartItemRepository cartItemRepository;

    @Test
    void addToCart_createsGuestCartAndSetsCookie() throws Exception {
        ProductFixture fixture = saveProduct("Guest Cart Product", 10);
        flushAndClear();

        MvcResult result = mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(fixture, 2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Added!"))
                .andExpect(jsonPath("$.data.productId").value(fixture.product().getId()))
                .andExpect(jsonPath("$.data.variantId").value(fixture.variant().getId()))
                .andExpect(jsonPath("$.data.colorId").value(fixture.color().getId()))
                .andExpect(jsonPath("$.data.quantity").value(2))
                .andExpect(cookie().exists(GUEST_COOKIE))
                .andReturn();

        String guestId = guestCookie(result);
        CartModel cart = this.cartRepository.findByGuestId(guestId).orElseThrow();
        assertThat(cart.getAccount()).isNull();
        assertThat(this.cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(cart.getId())).hasSize(1);

        mockMvc.perform(get(BASE_PATH).cookie(new Cookie(GUEST_COOKIE, guestId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cartId").value(cart.getId()))
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].product.id").value(fixture.product().getId()))
                .andExpect(jsonPath("$.data.items[0].variant.id").value(fixture.variant().getId()))
                .andExpect(jsonPath("$.data.items[0].color.id").value(fixture.color().getId()))
                .andExpect(jsonPath("$.data.items[0].quantity").value(2));
    }

    @Test
    void getCart_withoutGuestCookieCreatesCartAndCookie() throws Exception {
        MvcResult result = mockMvc.perform(get(BASE_PATH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0))
                .andExpect(cookie().exists(GUEST_COOKIE))
                .andReturn();

        String guestId = guestCookie(result);
        assertThat(this.cartRepository.findByGuestId(guestId)).isPresent();
    }

    @Test
    void getCart_rejectsUnknownGuestCookie() throws Exception {
        mockMvc.perform(get(BASE_PATH).cookie(new Cookie(GUEST_COOKIE, "missing-guest")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("Invalid guest user!"));
    }

    @Test
    void addToCart_rejectsDuplicateItem() throws Exception {
        ProductFixture fixture = saveProduct("Duplicate Cart Product", 10);
        flushAndClear();
        String guestId = addGuestItem(fixture, 1);

        mockMvc.perform(post(BASE_PATH)
                        .cookie(new Cookie(GUEST_COOKIE, guestId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(fixture, 1)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors.detail").value("This cart item already exists in the cart"));
    }

    @Test
    void addToCart_rejectsInvalidQuantity() throws Exception {
        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(1L, 1L, 1L, 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.errors.quantity").value("Quantity must be greater than zero"));
    }

    @Test
    void addToCart_rejectsMismatchedVariant() throws Exception {
        ProductFixture first = saveProduct("First Cart Product", 10);
        ProductFixture second = saveProduct("Second Cart Product", 10);
        flushAndClear();

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(first.product().getId(), second.variant().getId(),
                                first.color().getId(), 1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("This variant does not belong to this product"));
    }

    @Test
    void addToCart_returnsNotFoundForUnknownVariant() throws Exception {
        ProductFixture fixture = saveProduct("Missing Variant Product", 10);
        flushAndClear();

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(fixture.product().getId(), 999999L,
                                fixture.color().getId(), 1)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.detail").value("Product variant not found!"));
    }

    @Test
    void addToCart_rejectsInsufficientStock() throws Exception {
        ProductFixture fixture = saveProduct("Low Stock Product", 2);
        flushAndClear();

        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(fixture, 3)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("Stock not available"));
    }

    @Test
    void addToCart_authenticatedUserUsesAccountCartAndKeepsGuestCart() throws Exception {
        AccountModel account = saveAccount("cart-auth@example.com");
        ProductFixture fixture = saveProduct("Authenticated Cart Product", 10);
        flushAndClear();
        String guestId = addGuestItem(fixture, 1);
        String token = tokenFor(account);

        mockMvc.perform(post(BASE_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .cookie(new Cookie(GUEST_COOKIE, guestId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(fixture, 1)))
                .andExpect(status().isCreated())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));

        assertThat(this.cartRepository.findByGuestId(guestId)).isPresent();
        CartModel accountCart = this.cartRepository.findByAccount_Id(account.getId()).orElseThrow();
        assertThat(this.cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(accountCart.getId())).hasSize(1);

        mockMvc.perform(get(BASE_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cartId").value(accountCart.getId()))
                .andExpect(jsonPath("$.data.items.length()").value(1));
    }

    @Test
    void updateCartItemQuantity_incrementsAndRemovesAtZero() throws Exception {
        ProductFixture fixture = saveProduct("Update Cart Product", 10);
        flushAndClear();
        String guestId = addGuestItem(fixture, 2);
        CartModel cart = this.cartRepository.findByGuestId(guestId).orElseThrow();
        Long cartItemId = firstCartItemId(cart);

        mockMvc.perform(patch(BASE_PATH + "/" + cart.getId() + "/items/" + cartItemId)
                        .cookie(new Cookie(GUEST_COOKIE, guestId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"updateBy": 3}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Done!"))
                .andExpect(jsonPath("$.data.quantity").value(5));

        mockMvc.perform(patch(BASE_PATH + "/" + cart.getId() + "/items/" + cartItemId)
                        .cookie(new Cookie(GUEST_COOKIE, guestId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"updateBy": -5}
                                """))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(BASE_PATH).cookie(new Cookie(GUEST_COOKIE, guestId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0));
    }

    @Test
    void updateCartItemQuantity_rejectsMissingChange() throws Exception {
        mockMvc.perform(patch(BASE_PATH + "/1/items/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.errors.updateBy").value("Quantity change is required"));
    }

    @Test
    void updateCartItemQuantity_rejectsStockOverflow() throws Exception {
        ProductFixture fixture = saveProduct("Stock Cap Product", 5);
        flushAndClear();
        String guestId = addGuestItem(fixture, 2);
        CartModel cart = this.cartRepository.findByGuestId(guestId).orElseThrow();
        Long cartItemId = firstCartItemId(cart);

        mockMvc.perform(patch(BASE_PATH + "/" + cart.getId() + "/items/" + cartItemId)
                        .cookie(new Cookie(GUEST_COOKIE, guestId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"updateBy": 10}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("Stock not available"));
    }

    @Test
    void updateCartItemQuantity_rejectsAnotherGuestsCart() throws Exception {
        ProductFixture fixture = saveProduct("Ownership Cart Product", 10);
        flushAndClear();
        String firstGuestId = addGuestItem(fixture, 1);
        CartModel firstCart = this.cartRepository.findByGuestId(firstGuestId).orElseThrow();
        Long firstCartItemId = firstCartItemId(firstCart);

        MvcResult secondGuestResult = mockMvc.perform(get(BASE_PATH))
                .andExpect(status().isOk())
                .andReturn();
        String secondGuestId = guestCookie(secondGuestResult);

        mockMvc.perform(patch(BASE_PATH + "/" + firstCart.getId() + "/items/" + firstCartItemId)
                        .cookie(new Cookie(GUEST_COOKIE, secondGuestId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"updateBy": 1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.detail").value("This cart does not belong to this user"));
    }

    @Test
    void removeCartItem_deletesItem() throws Exception {
        ProductFixture fixture = saveProduct("Remove Cart Product", 10);
        flushAndClear();
        String guestId = addGuestItem(fixture, 1);
        CartModel cart = this.cartRepository.findByGuestId(guestId).orElseThrow();
        Long cartItemId = firstCartItemId(cart);

        mockMvc.perform(delete(BASE_PATH + "/" + cart.getId() + "/items/" + cartItemId)
                        .cookie(new Cookie(GUEST_COOKIE, guestId)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(BASE_PATH).cookie(new Cookie(GUEST_COOKIE, guestId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(0));
    }

    @Test
    void removeCartItem_returnsNotFoundForUnknownItem() throws Exception {
        MvcResult cartResult = mockMvc.perform(get(BASE_PATH))
                .andExpect(status().isOk())
                .andReturn();
        String guestId = guestCookie(cartResult);
        CartModel cart = this.cartRepository.findByGuestId(guestId).orElseThrow();

        mockMvc.perform(delete(BASE_PATH + "/" + cart.getId() + "/items/999999")
                        .cookie(new Cookie(GUEST_COOKIE, guestId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors.detail").value("Cart item not found!"));
    }

    @Test
    void mergeCarts_requiresAuthentication() throws Exception {
        mockMvc.perform(post(BASE_PATH + "/merge"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errors.detail").value("User is not authorized!"));
    }

    @Test
    void mergeCarts_sumsCopiesDeletesGuestAndClearsCookie() throws Exception {
        AccountModel account = saveAccount("cart-merge@example.com");
        ProductFixture matching = saveProduct("Merge Match Product", 5);
        ProductFixture guestOnly = saveProduct("Merge Guest Product", 10);
        flushAndClear();
        String token = tokenFor(account);

        String guestId = addGuestItem(matching, 3);
        addGuestItem(guestOnly, 2, guestId);
        addAuthenticatedItem(matching, 3, token);
        CartModel guestCart = this.cartRepository.findByGuestId(guestId).orElseThrow();
        CartModel accountCart = this.cartRepository.findByAccount_Id(account.getId()).orElseThrow();

        mockMvc.perform(post(BASE_PATH + "/merge")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .cookie(new Cookie(GUEST_COOKIE, guestId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Merged!"))
                .andExpect(jsonPath("$.data.cartId").value(accountCart.getId()))
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].product.id").value(matching.product().getId()))
                .andExpect(jsonPath("$.data.items[0].quantity").value(6))
                .andExpect(jsonPath("$.data.items[1].product.id").value(guestOnly.product().getId()))
                .andExpect(jsonPath("$.data.items[1].quantity").value(2))
                .andExpect(cookie().maxAge(GUEST_COOKIE, 0));

        flushAndClear();
        assertThat(this.cartRepository.findByGuestId(guestId)).isEmpty();
        assertThat(this.cartRepository.findById(guestCart.getId())).isEmpty();
        assertThat(this.cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(accountCart.getId())).hasSize(2);
    }

    @Test
    void mergeCarts_returnsAccountCartWhenGuestCookieMissing() throws Exception {
        AccountModel account = saveAccount("cart-merge-empty@example.com");
        ProductFixture fixture = saveProduct("Merge Empty Product", 10);
        flushAndClear();
        String token = tokenFor(account);
        addAuthenticatedItem(fixture, 1, token);

        mockMvc.perform(post(BASE_PATH + "/merge")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1));
    }

    @Test
    void openApiDocs_describeCartOperations() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/carts'].post.operationId").value("addCartItem"))
                .andExpect(jsonPath("$.paths['/api/v1/carts'].post.tags[0]").value("Carts"))
                .andExpect(jsonPath("$.paths['/api/v1/carts'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/carts'].post.responses['400'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/carts'].post.requestBody.content['application/json'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/carts'].get.operationId").value("getCart"))
                .andExpect(jsonPath("$.paths['/api/v1/carts'].get.tags[0]").value("Carts"))
                .andExpect(jsonPath("$.paths['/api/v1/carts'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/carts/{cartId}/items/{cartItemId}'].patch.operationId").value("updateCartItemQuantity"))
                .andExpect(jsonPath("$.paths['/api/v1/carts/{cartId}/items/{cartItemId}'].patch.parameters[0].name").value("cartId"))
                .andExpect(jsonPath("$.paths['/api/v1/carts/{cartId}/items/{cartItemId}'].patch.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/carts/{cartId}/items/{cartItemId}'].patch.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/carts/{cartId}/items/{cartItemId}'].patch.responses['404'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/carts/{cartId}/items/{cartItemId}'].delete.operationId").value("removeCartItem"))
                .andExpect(jsonPath("$.paths['/api/v1/carts/{cartId}/items/{cartItemId}'].delete.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/carts/merge'].post.operationId").value("mergeGuestCart"))
                .andExpect(jsonPath("$.paths['/api/v1/carts/merge'].post.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/carts/merge'].post.responses['401'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/carts/merge'].post.security[0].bearerAuth").exists());
    }

    private String addGuestItem(ProductFixture fixture, int quantity) throws Exception {
        MvcResult result = mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(fixture, quantity)))
                .andExpect(status().isCreated())
                .andReturn();
        return guestCookie(result);
    }

    private void addGuestItem(ProductFixture fixture, int quantity, String guestId) throws Exception {
        mockMvc.perform(post(BASE_PATH)
                        .cookie(new Cookie(GUEST_COOKIE, guestId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(fixture, quantity)))
                .andExpect(status().isCreated());
    }

    private void addAuthenticatedItem(ProductFixture fixture, int quantity, String token) throws Exception {
        mockMvc.perform(post(BASE_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addItemJson(fixture, quantity)))
                .andExpect(status().isCreated());
    }

    private String guestCookie(MvcResult result) {
        Cookie guestCookie = result.getResponse().getCookie(GUEST_COOKIE);
        assertThat(guestCookie).isNotNull();
        assertThat(guestCookie.getValue()).isNotBlank();
        return guestCookie.getValue();
    }

    private Long firstCartItemId(CartModel cart) {
        List<CartItemModel> items = this.cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(cart.getId());
        assertThat(items).hasSize(1);
        return items.get(0).getId();
    }

    private String addItemJson(ProductFixture fixture, int quantity) {
        return addItemJson(fixture.product().getId(), fixture.variant().getId(), fixture.color().getId(), quantity);
    }

    private String addItemJson(Long productId, Long variantId, Long colorId, int quantity) {
        return """
                {
                  "productId": %d,
                  "variantId": %d,
                  "colorId": %d,
                  "quantity": %d
                }
                """.formatted(productId, variantId, colorId, quantity);
    }

    private AccountModel saveAccount(String email) {
        AccountModel account = new AccountModel();
        account.setEmail(email);
        account.setName("Cart User");
        account.setRole(AccountRole.CUSTOMER);
        account.setVerified(true);
        return this.accountRepository.save(account);
    }

    private String tokenFor(AccountModel account) {
        return this.jwtService.generateToken(User.withUsername(account.getEmail())
                .password("secret")
                .roles(account.getRole().name())
                .build());
    }

    private ProductFixture saveProduct(String title, int stock) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        CategoryModel category = saveCategory("cart-category-" + suffix);
        SubCategoryModel subCategory = saveSubCategory(category, "cart-subcategory-" + suffix);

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
