package com.firdauscollective.backend.controllers.client;

import com.firdauscollective.backend.models.AccountModel;
import com.firdauscollective.backend.models.CategoryModel;
import com.firdauscollective.backend.models.ProductColorModel;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.models.ProductVariantModel;
import com.firdauscollective.backend.models.SubCategoryModel;
import com.firdauscollective.backend.models.WishlistModel;
import com.firdauscollective.backend.repositories.AccountRepository;
import com.firdauscollective.backend.repositories.CategoryRepository;
import com.firdauscollective.backend.repositories.ProductRepository;
import com.firdauscollective.backend.repositories.SubCategoryRepository;
import com.firdauscollective.backend.repositories.WishlistRepository;
import com.firdauscollective.backend.security.JwtService;
import com.firdauscollective.backend.utils.enums.AccountRole;
import com.firdauscollective.backend.utils.enums.ProductSizeUnit;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.userdetails.User;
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
class ClientWishlistApiIntegrationTest {

    private static final String BASE_PATH = "/api/v1/products";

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
    private WishlistRepository wishlistRepository;

    @Test
    void toggleWishlist_addsAndRemovesProductForAuthenticatedUser() throws Exception {
        AccountModel account = saveAccount("wishlist-toggle@example.com");
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel product = saveProduct("Alpha Beans", true, categoryId, subCategoryId, 100);
        flushAndClear();

        String token = tokenFor(account);

        mockMvc.perform(patch(BASE_PATH + "/" + product.getId() + "/wishlists/toggle")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Toggled!"))
                .andExpect(jsonPath("$.data.toggle").value(true));

        assertThat(this.wishlistRepository.findByProductIdAndAccountId(product.getId(), account.getId())).isPresent();

        mockMvc.perform(patch(BASE_PATH + "/" + product.getId() + "/wishlists/toggle")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.toggle").value(false));

        assertThat(this.wishlistRepository.findByProductIdAndAccountId(product.getId(), account.getId())).isEmpty();
    }

    @Test
    void wishlistEndpoints_requireAuthentication() throws Exception {
        mockMvc.perform(get(BASE_PATH + "/wishlists"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Unauthorized Request"))
                .andExpect(jsonPath("$.errors.detail").value("User needs to login to view their wishlists!"));

        mockMvc.perform(patch(BASE_PATH + "/1/wishlists/toggle"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Unauthorized Request"))
                .andExpect(jsonPath("$.errors.detail").value("User needs to login to use this resource"));
    }

    @Test
    void getClientWishlistedProducts_returnsOnlyCurrentUsersPublishedWishlist() throws Exception {
        AccountModel account = saveAccount("wishlist-list@example.com");
        AccountModel otherAccount = saveAccount("wishlist-other@example.com");
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel alpha = saveProduct("Alpha Beans", true, categoryId, subCategoryId, 100);
        ProductModel beta = saveProduct("Beta Beans", true, categoryId, subCategoryId, 200);
        ProductModel hidden = saveProduct("Hidden Beans", false, categoryId, subCategoryId, 300);
        ProductModel otherUsersProduct = saveProduct("Other Beans", true, categoryId, subCategoryId, 400);

        saveWishlist(account, alpha);
        saveWishlist(account, beta);
        saveWishlist(account, hidden);
        saveWishlist(otherAccount, otherUsersProduct);
        flushAndClear();

        String token = tokenFor(account);

        mockMvc.perform(get(BASE_PATH + "/wishlists")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .param("sortBy", "title")
                        .param("sortOrder", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].id").value(alpha.getId()))
                .andExpect(jsonPath("$.data.items[0].isWishlisted").value(true))
                .andExpect(jsonPath("$.data.items[1].id").value(beta.getId()))
                .andExpect(jsonPath("$.data.totalItems").value(2));

        mockMvc.perform(get(BASE_PATH + "/wishlists")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .param("search", "Beta"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].id").value(beta.getId()));

        mockMvc.perform(get(BASE_PATH + "/wishlists")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.totalItems").value(2))
                .andExpect(jsonPath("$.data.totalPages").value(2))
                .andExpect(jsonPath("$.data.hasNext").value(true));
    }

    @Test
    void getClientProducts_marksWishlistedProductsForAuthenticatedUser() throws Exception {
        AccountModel account = saveAccount("wishlist-flag@example.com");
        int categoryId = createCategory("beverages");
        int subCategoryId = createSubCategory(categoryId, "coffee");
        ProductModel alpha = saveProduct("Alpha Beans", true, categoryId, subCategoryId, 100);
        saveProduct("Beta Beans", true, categoryId, subCategoryId, 200);
        saveWishlist(account, alpha);
        flushAndClear();

        mockMvc.perform(get(BASE_PATH)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(account))
                        .param("sortBy", "title")
                        .param("sortOrder", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andExpect(jsonPath("$.data.items[0].id").value(alpha.getId()))
                .andExpect(jsonPath("$.data.items[0].isWishlisted").value(true))
                .andExpect(jsonPath("$.data.items[1].isWishlisted").value(false));
    }

    @Test
    void openApiDocs_describeWishlistOperations() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/api/v1/products/wishlists'].get.operationId").value("listClientWishlistedProducts"))
                .andExpect(jsonPath("$.paths['/api/v1/products/wishlists'].get.tags[0]").value("Products"))
                .andExpect(jsonPath("$.paths['/api/v1/products/wishlists'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products/wishlists'].get.responses['401'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products/wishlists'].get.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products/{productId}/wishlists/toggle'].patch.operationId").value("toggleWishlist"))
                .andExpect(jsonPath("$.paths['/api/v1/products/{productId}/wishlists/toggle'].patch.tags[0]").value("Products"))
                .andExpect(jsonPath("$.paths['/api/v1/products/{productId}/wishlists/toggle'].patch.parameters[0].name").value("productId"))
                .andExpect(jsonPath("$.paths['/api/v1/products/{productId}/wishlists/toggle'].patch.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products/{productId}/wishlists/toggle'].patch.responses['401'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/products/{productId}/wishlists/toggle'].patch.security[0].bearerAuth").exists());
    }

    private AccountModel saveAccount(String email) {
        AccountModel account = new AccountModel();
        account.setEmail(email);
        account.setName("Wishlist User");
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

    private int createCategory(String name) {
        CategoryModel category = new CategoryModel();
        category.setName(name);
        return this.categoryRepository.save(category).getId();
    }

    private int createSubCategory(int categoryId, String name) {
        CategoryModel category = this.categoryRepository.findById(categoryId).orElseThrow();
        SubCategoryModel subCategory = new SubCategoryModel();
        subCategory.setName(name);
        subCategory.setCategory(category);
        return this.subCategoryRepository.save(subCategory).getId();
    }

    private ProductModel saveProduct(String title, boolean published, int categoryId, int subCategoryId, int price) {
        ProductModel product = new ProductModel();
        product.setTitle(title);
        product.setSlug(UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        product.setIsPublished(published);
        product.setDetails("Details for " + title);
        product.setMinPrice(price);
        product.setCategory(this.categoryRepository.findById(categoryId).orElseThrow());
        product.setSubCategory(this.subCategoryRepository.findById(subCategoryId).orElseThrow());
        product.addVariant(new ProductVariantModel(ProductSizeUnit.CM, 100, price + 1000, price, (float) price, 5));
        product.addColor(new ProductColorModel("#111111", "Black"));
        return this.productRepository.save(product);
    }

    private void saveWishlist(AccountModel account, ProductModel product) {
        WishlistModel wishlist = new WishlistModel();
        wishlist.setAccount(account);
        wishlist.setProduct(product);
        this.wishlistRepository.save(wishlist);
    }

    private void flushAndClear() {
        this.entityManager.flush();
        this.entityManager.clear();
    }
}
