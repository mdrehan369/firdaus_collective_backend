package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceAlreadyExistsException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.core.exceptions.UnauthorizedRequestException;
import com.firdauscollective.backend.dtos.cart.*;
import com.firdauscollective.backend.mappers.CartItemMapper;
import com.firdauscollective.backend.models.*;
import com.firdauscollective.backend.repositories.*;
import com.firdauscollective.backend.security.AccountPrincipal;
import com.firdauscollective.backend.utils.UtilityMethods;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.transaction.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class CartService {
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository productVariantRepository;
    private final ProductColorRepository productColorRepository;

    private final CookieService cookieService;

    private final CartItemMapper cartItemMapper;

    public CartService(CartRepository cartRepository, CartItemRepository cartItemRepository, ProductRepository productRepository, ProductVariantRepository productVariantRepository, ProductColorRepository productColorRepository, CookieService cookieService, CartItemMapper cartItemMapper) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.productVariantRepository = productVariantRepository;
        this.productColorRepository = productColorRepository;
        this.cookieService = cookieService;
        this.cartItemMapper = cartItemMapper;
    }

    @Transactional
    public CartItemResponse addToCart(AddToCartRequest request, HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse) {
        ProductModel product = this.productRepository.findById(request.productId()).orElseThrow(
                () -> new ResourceNotFoundException("Product not found!")
        );

        ProductVariantModel variant = this.productVariantRepository.findById(request.variantId()).orElseThrow(
                () -> new ResourceNotFoundException("Product variant not found!")
        );

        ProductColorModel color = this.productColorRepository.findById(request.colorId()).orElseThrow(
                () -> new ResourceNotFoundException("Product color not found!")
        );

        if(!Objects.equals(variant.getProduct().getId(), product.getId())) throw new BadRequestException("This variant does not belong to this product");

        if(!Objects.equals(color.getProduct().getId(), product.getId())) throw new BadRequestException("This color does not belong to this product");

        if(variant.getStock() < request.quantity()) throw new BadRequestException("Stock not available");

        boolean isAuthenticated = UtilityMethods.isAuthenticated();

        CartModel cart = null;

        if(isAuthenticated) {
            AccountPrincipal account = (AccountPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            cart = this.cartRepository.findByAccount_Id(account.getAccountId()).orElseGet(
                    () -> {
                        CartModel newCart = new CartModel();
                        newCart.setAccount(account.getAccount());

                        return this.cartRepository.save(newCart);
                    }
            );
        } else {
            Optional<String> guestIdExists = this.cookieService.getGuestId(httpServletRequest);
            if(guestIdExists.isEmpty()) {
                String guestId = UUID.randomUUID().toString();
                cart = new CartModel();
                cart.setGuestId(guestId);

                cart = this.cartRepository.save(cart);
                this.cookieService.createGuestCookie(httpServletResponse, guestId);
            } else {
                cart = this.cartRepository.findByGuestId(guestIdExists.get()).orElseGet( () -> {
                            CartModel newCart = new CartModel();
                            newCart.setGuestId(guestIdExists.get());

                            return this.cartRepository.save(newCart);
                        }
                );
            }
        }

        boolean isCartItemAlreadySelected = this.cartItemRepository.existsByProduct_IdAndVariant_IdAndColor_IdAndCart_IdAndProduct_IsPublishedTrue(request.productId(), request.variantId(), request.colorId(), cart.getId());
        if(isCartItemAlreadySelected) throw new ResourceAlreadyExistsException("This cart item already exists in the cart");

        CartItemModel newCartItem = new CartItemModel();
        newCartItem.setCart(cart);
        newCartItem.setProduct(product);
        newCartItem.setVariant(variant);
        newCartItem.setColor(color);
        newCartItem.setQuantity(request.quantity());

        CartItemModel savedCartItem;
        try {
            savedCartItem = this.cartItemRepository.save(newCartItem);
        } catch (DataIntegrityViolationException ex) {
            throw new ResourceAlreadyExistsException("This cart item already exists in the cart");
        }

        return this.cartItemMapper.toResponse(savedCartItem);
    }

    @Transactional
    public FullCartResponse getCartItems(HttpServletRequest httpServletRequest, HttpServletResponse httpServletResponse) {
        boolean isAuthenticated = UtilityMethods.isAuthenticated();

        if(isAuthenticated) {
            AccountPrincipal account = (AccountPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            Optional<CartModel> cart = this.cartRepository.findByAccount_Id(account.getAccountId());
            if(cart.isEmpty()) {
                CartModel newCart = new CartModel();
                newCart.setAccount(account.getAccount());
                this.cartRepository.save(newCart);

                return new FullCartResponse(newCart.getId(), List.of());
            }

            List<CartItemModel> cartItems = this.cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(cart.get().getId());
            return new FullCartResponse(cart.get().getId(), cartItems.stream().map(this.cartItemMapper::toFullResponse).toList());
        } else {
            Optional<String> cookie = this.cookieService.getGuestId(httpServletRequest);
            if(cookie.isEmpty()) {
                String guestId = UUID.randomUUID().toString();
                CartModel newCart = new CartModel();
                newCart.setGuestId(guestId);
                this.cartRepository.save(newCart);
                this.cookieService.createGuestCookie(httpServletResponse, guestId);

                return new FullCartResponse(newCart.getId(), List.of());
            }

            CartModel cart = this.cartRepository.findByGuestId(cookie.get()).orElseThrow(
                    () -> new BadRequestException("Invalid guest user!")
            );
            List<CartItemModel> cartItems = this.cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(cart.getId());
            return new FullCartResponse(cart.getId(), cartItems.stream().map(this.cartItemMapper::toFullResponse).toList());
        }
    }

    @Transactional
    public Optional<CartItemResponse> updateQuantity(HttpServletRequest httpServletRequest, Long cartId, Long cartItemId, UpdateCartItemQuantityRequest request) {
        int updateBy = request.updateBy();
        CartModel cart = this.cartRepository.findById(cartId).orElseThrow(
                () -> new ResourceNotFoundException("Cart not found!")
        );

        CartItemModel cartItem = this.cartItemRepository.findById(cartItemId).orElseThrow(
                () -> new ResourceNotFoundException("Cart item not found!")
        );

        if(!Objects.equals(cartItem.getCart().getId(), cart.getId()))
            throw new BadRequestException("This cart item does not belong to this cart");

        this.assertCartOwnedByCurrentUser(cart, httpServletRequest);

        int updatedQuantity = cartItem.getQuantity() + updateBy;
        if(updatedQuantity < 0) throw new BadRequestException("Quantity cannot be negative");

        if(updatedQuantity > cartItem.getVariant().getStock())
            throw new BadRequestException("Stock not available");

        if(updatedQuantity == 0) {
            this.cartItemRepository.delete(cartItem);
            return Optional.empty();
        }

        cartItem.setQuantity(updatedQuantity);
        return Optional.of(this.cartItemMapper.toResponse(cartItem));
    }

    @Transactional
    public void removeCartItem(HttpServletRequest httpServletRequest, Long cartId, Long cartItemId) {
        CartModel cart = this.cartRepository.findById(cartId).orElseThrow(
                () -> new ResourceNotFoundException("Cart not found!")
        );

        CartItemModel cartItem = this.cartItemRepository.findById(cartItemId).orElseThrow(
                () -> new ResourceNotFoundException("Cart item not found!")
        );

        if(!Objects.equals(cartItem.getCart().getId(), cart.getId()))
            throw new BadRequestException("This cart item does not belong to this cart");

        this.assertCartOwnedByCurrentUser(cart, httpServletRequest);

        this.cartItemRepository.delete(cartItem);
    }

    @Transactional
    public FullCartResponse mergeCarts(HttpServletRequest request, HttpServletResponse response) {
        boolean isAuthenticated = UtilityMethods.isAuthenticated();
        if(!isAuthenticated) throw new UnauthorizedRequestException("User is not authorized!");

        AccountPrincipal account = (AccountPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        CartModel cart = this.cartRepository.findByAccount_Id(account.getAccountId()).orElseGet(() -> {
            CartModel newCart = new CartModel();
            newCart.setAccount(account.getAccount());
            return this.cartRepository.save(newCart);
        });

        Optional<String> cookie = this.cookieService.getGuestId(request);
        this.cookieService.clearGuestCookie(response);

        if(cookie.isEmpty()) return this.toFullCartResponse(cart);

        Optional<CartModel> guestCart = this.cartRepository.findByGuestId(cookie.get());
        if(guestCart.isEmpty() || Objects.equals(guestCart.get().getId(), cart.getId()))
            return this.toFullCartResponse(cart);

        List<CartItemModel> loggedInCartItems = this.cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(cart.getId());
        List<CartItemModel> guestCartItems = this.cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(guestCart.get().getId());
        List<CartItemModel> mergedItems = new ArrayList<>(loggedInCartItems);
        List<CartItemModel> newItems = new ArrayList<>();

        for(CartItemModel guestCartItem : guestCartItems) {
            CartItemModel matchingItem = mergedItems.stream()
                    .filter(item -> this.isSameCartItem(item, guestCartItem))
                    .findFirst()
                    .orElse(null);

            if(matchingItem != null) {
                matchingItem.setQuantity(matchingItem.getQuantity() + guestCartItem.getQuantity());
                continue;
            }

            CartItemModel newCartItem = new CartItemModel();
            newCartItem.setCart(cart);
            newCartItem.setProduct(guestCartItem.getProduct());
            newCartItem.setVariant(guestCartItem.getVariant());
            newCartItem.setColor(guestCartItem.getColor());
            newCartItem.setQuantity(guestCartItem.getQuantity());

            mergedItems.add(newCartItem);
            newItems.add(newCartItem);
        }

        if(!newItems.isEmpty()) this.cartItemRepository.saveAll(newItems);

        Long guestCartId = guestCart.get().getId();
        this.cartItemRepository.deleteByCartId(guestCartId);
        this.cartRepository.deleteByCartId(guestCartId);

        return new FullCartResponse(
                cart.getId(),
                mergedItems.stream().map(this.cartItemMapper::toFullResponse).toList()
        );
    }

    private FullCartResponse toFullCartResponse(CartModel cart) {
        List<CartItemModel> cartItems = this.cartItemRepository.findByCart_IdAndProduct_IsPublishedTrue(cart.getId());
        return new FullCartResponse(cart.getId(), cartItems.stream().map(this.cartItemMapper::toFullResponse).toList());
    }

    private void assertCartOwnedByCurrentUser(CartModel cart, HttpServletRequest httpServletRequest) {
        boolean isAuthenticated = UtilityMethods.isAuthenticated();
        if(isAuthenticated) {
            AccountPrincipal account = (AccountPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if(cart.getAccount() == null || !Objects.equals(account.getAccountId(), cart.getAccount().getId()))
                throw new BadRequestException("This cart does not belong to this account");
        } else {
            String guestId = this.cookieService.getGuestId(httpServletRequest)
                    .orElseThrow(() -> new UnauthorizedRequestException("No account found!"));
            if(cart.getGuestId() == null || !Objects.equals(cart.getGuestId(), guestId))
                throw new BadRequestException("This cart does not belong to this user");
        }
    }

    private boolean isSameCartItem(CartItemModel first, CartItemModel second) {
        return Objects.equals(first.getProduct().getId(), second.getProduct().getId())
                && Objects.equals(first.getVariant().getId(), second.getVariant().getId())
                && Objects.equals(first.getColor().getId(), second.getColor().getId());
    }
}
