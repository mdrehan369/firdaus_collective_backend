package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.UnauthorizedRequestException;
import com.firdauscollective.backend.dtos.cart.FullCartItemResponse;
import com.firdauscollective.backend.dtos.cart.FullCartResponse;
import com.firdauscollective.backend.mappers.CartItemMapper;
import com.firdauscollective.backend.models.AccountModel;
import com.firdauscollective.backend.models.CartItemModel;
import com.firdauscollective.backend.models.CartModel;
import com.firdauscollective.backend.models.ProductColorModel;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.models.ProductVariantModel;
import com.firdauscollective.backend.repositories.CartItemRepository;
import com.firdauscollective.backend.repositories.CartRepository;
import com.firdauscollective.backend.repositories.ProductColorRepository;
import com.firdauscollective.backend.repositories.ProductRepository;
import com.firdauscollective.backend.repositories.ProductVariantRepository;
import com.firdauscollective.backend.security.AccountPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private ProductVariantRepository productVariantRepository;

    @Mock
    private ProductColorRepository productColorRepository;

    @Mock
    private CookieService cookieService;

    @Mock
    private CartItemMapper cartItemMapper;

    @InjectMocks
    private CartService cartService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void mergeCarts_throwsWhenUnauthenticated() {
        assertThatThrownBy(() -> cartService.mergeCarts(mock(HttpServletRequest.class), mock(HttpServletResponse.class)))
                .isInstanceOf(UnauthorizedRequestException.class);

        verify(cartRepository, never()).findByAccount_Id(any());
    }

    @Test
    void mergeCarts_returnsAccountCartWhenGuestCookieMissing() {
        AccountModel account = authenticateAccount();
        CartModel cart = cart(10L, null, account);
        HttpServletRequest httpServletRequest = mock(HttpServletRequest.class);
        HttpServletResponse httpServletResponse = mock(HttpServletResponse.class);

        when(cartRepository.findByAccount_Id(1L)).thenReturn(Optional.of(cart));
        when(cookieService.getGuestId(httpServletRequest)).thenReturn(Optional.empty());
        when(cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(10L)).thenReturn(List.of());

        FullCartResponse response = cartService.mergeCarts(httpServletRequest, httpServletResponse);

        assertThat(response.cartId()).isEqualTo(10L);
        assertThat(response.items()).isEmpty();
        verify(cartRepository, never()).delete(any(CartModel.class));
    }

    @Test
    void mergeCarts_returnsAccountCartWhenGuestCartDoesNotExist() {
        AccountModel account = authenticateAccount();
        CartModel cart = cart(10L, null, account);
        HttpServletRequest httpServletRequest = mock(HttpServletRequest.class);
        HttpServletResponse httpServletResponse = mock(HttpServletResponse.class);

        when(cartRepository.findByAccount_Id(1L)).thenReturn(Optional.of(cart));
        when(cookieService.getGuestId(httpServletRequest)).thenReturn(Optional.of("missing-guest"));
        when(cartRepository.findByGuestId("missing-guest")).thenReturn(Optional.empty());
        when(cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(10L)).thenReturn(List.of());

        FullCartResponse response = cartService.mergeCarts(httpServletRequest, httpServletResponse);

        assertThat(response.cartId()).isEqualTo(10L);
        assertThat(response.items()).isEmpty();
        verify(cartRepository, never()).delete(any(CartModel.class));
    }

    @Test
    void mergeCarts_sumsMatchingItemsCopiesNewItemsAndDeletesGuestCart() {
        AccountModel account = authenticateAccount();
        CartModel accountCart = cart(10L, null, account);
        CartModel guestCart = cart(20L, "guest-id", null);

        ProductModel firstProduct = product(100L);
        ProductVariantModel firstVariant = variant(200L);
        ProductColorModel firstColor = color(300L);
        ProductModel secondProduct = product(101L);
        ProductVariantModel secondVariant = variant(201L);
        ProductColorModel secondColor = color(301L);

        CartItemModel accountItem = cartItem(accountCart, firstProduct, firstVariant, firstColor, 2);
        CartItemModel matchingGuestItem = cartItem(guestCart, firstProduct, firstVariant, firstColor, 3);
        CartItemModel newGuestItem = cartItem(guestCart, secondProduct, secondVariant, secondColor, 4);
        HttpServletRequest httpServletRequest = mock(HttpServletRequest.class);
        HttpServletResponse httpServletResponse = mock(HttpServletResponse.class);

        when(cartRepository.findByAccount_Id(1L)).thenReturn(Optional.of(accountCart));
        when(cookieService.getGuestId(httpServletRequest)).thenReturn(Optional.of("guest-id"));
        when(cartRepository.findByGuestId("guest-id")).thenReturn(Optional.of(guestCart));
        when(cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(10L)).thenReturn(List.of(accountItem));
        when(cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(20L)).thenReturn(List.of(matchingGuestItem, newGuestItem));
        when(cartItemRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        when(cartItemMapper.toFullResponse(any(CartItemModel.class)))
                .thenAnswer(invocation -> fullResponse(invocation.getArgument(0)));

        FullCartResponse response = cartService.mergeCarts(httpServletRequest, httpServletResponse);

        assertThat(response.cartId()).isEqualTo(10L);
        assertThat(response.items()).hasSize(2);
        assertThat(accountItem.getQuantity()).isEqualTo(5);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<CartItemModel>> savedItems = ArgumentCaptor.forClass(List.class);
        verify(cartItemRepository).saveAll(savedItems.capture());
        assertThat(savedItems.getValue()).hasSize(1).allSatisfy(savedItem -> {
            assertThat(savedItem.getCart()).isSameAs(accountCart);
            assertThat(savedItem.getProduct()).isSameAs(secondProduct);
            assertThat(savedItem.getVariant()).isSameAs(secondVariant);
            assertThat(savedItem.getColor()).isSameAs(secondColor);
            assertThat(savedItem.getQuantity()).isEqualTo(4);
        });
        verify(cartItemRepository, never()).save(any(CartItemModel.class));
        verify(cartItemRepository).deleteByCartId(20L);
        verify(cartRepository).deleteByCartId(20L);
    }

    @Test
    void mergeCarts_createsAccountCartWhenMissing() {
        authenticateAccount();
        HttpServletRequest httpServletRequest = mock(HttpServletRequest.class);
        HttpServletResponse httpServletResponse = mock(HttpServletResponse.class);

        when(cartRepository.findByAccount_Id(1L)).thenReturn(Optional.empty());
        when(cartRepository.save(any(CartModel.class))).thenAnswer(invocation -> {
            CartModel savedCart = invocation.getArgument(0);
            ReflectionTestUtils.setField(savedCart, "id", 10L);
            return savedCart;
        });
        when(cookieService.getGuestId(httpServletRequest)).thenReturn(Optional.empty());
        when(cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(10L)).thenReturn(List.of());

        FullCartResponse response = cartService.mergeCarts(httpServletRequest, httpServletResponse);

        assertThat(response.cartId()).isEqualTo(10L);
        assertThat(response.items()).isEmpty();
        verify(cartRepository).save(any(CartModel.class));
    }

    private AccountModel authenticateAccount() {
        AccountModel account = new AccountModel();
        ReflectionTestUtils.setField(account, "id", 1L);
        account.setEmail("customer@example.com");
        account.setName("Customer");

        AccountPrincipal principal = new AccountPrincipal(account);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );

        return account;
    }

    private CartModel cart(Long id, String guestId, AccountModel account) {
        CartModel cart = new CartModel();
        ReflectionTestUtils.setField(cart, "id", id);
        cart.setGuestId(guestId);
        cart.setAccount(account);
        return cart;
    }

    private CartItemModel cartItem(CartModel cart, ProductModel product, ProductVariantModel variant, ProductColorModel color, int quantity) {
        CartItemModel cartItem = new CartItemModel();
        cartItem.setCart(cart);
        cartItem.setProduct(product);
        cartItem.setVariant(variant);
        cartItem.setColor(color);
        cartItem.setQuantity(quantity);
        return cartItem;
    }

    private ProductModel product(Long id) {
        ProductModel product = new ProductModel();
        ReflectionTestUtils.setField(product, "id", id);
        return product;
    }

    private ProductVariantModel variant(Long id) {
        ProductVariantModel variant = new ProductVariantModel();
        ReflectionTestUtils.setField(variant, "id", id);
        return variant;
    }

    private ProductColorModel color(Long id) {
        ProductColorModel color = new ProductColorModel();
        ReflectionTestUtils.setField(color, "id", id);
        return color;
    }

    private FullCartItemResponse fullResponse(CartItemModel cartItem) {
        return new FullCartItemResponse(cartItem.getId(), null, null, null, cartItem.getQuantity());
    }
}
