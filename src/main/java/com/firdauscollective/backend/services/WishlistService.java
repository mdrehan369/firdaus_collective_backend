package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.UnauthorizedRequestException;
import com.firdauscollective.backend.dtos.wishlist.ToggleWishlistResponse;
import com.firdauscollective.backend.models.AccountModel;
import com.firdauscollective.backend.models.ProductModel;
import com.firdauscollective.backend.models.WishlistModel;
import com.firdauscollective.backend.repositories.AccountRepository;
import com.firdauscollective.backend.repositories.ProductRepository;
import com.firdauscollective.backend.repositories.WishlistRepository;
import com.firdauscollective.backend.security.AccountPrincipal;
import com.firdauscollective.backend.utils.UtilityMethods;
import jakarta.transaction.Transactional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class WishlistService {
    private final WishlistRepository wishlistRepository;
    private final AccountRepository accountRepository;
    private final ProductRepository productRepository;

    public WishlistService(WishlistRepository wishlistRepository, AccountRepository accountRepository, ProductRepository productRepository) {
        this.wishlistRepository = wishlistRepository;
        this.accountRepository = accountRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public ToggleWishlistResponse toggleWishlist(Long productId) {

        boolean isAuthenticated = UtilityMethods.isAuthenticated();
        if(!isAuthenticated)
            throw new UnauthorizedRequestException("User needs to login to use this resource");

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        AccountPrincipal account = (AccountPrincipal) authentication.getPrincipal();

        Long accId = account.getAccountId();

        Optional<WishlistModel> existedWishlist = this.wishlistRepository.findByProductIdAndAccountId(productId, accId);
        if(existedWishlist.isEmpty()) {
            AccountModel accProxy = this.accountRepository.getReferenceById(accId);
            ProductModel productProxy = this.productRepository.getReferenceById(productId);
            WishlistModel wishlist = new WishlistModel();
            wishlist.setAccount(accProxy);
            wishlist.setProduct(productProxy);

            this.wishlistRepository.save(wishlist);
            return new ToggleWishlistResponse(true);
        }

        this.wishlistRepository.delete(existedWishlist.get());
        return new ToggleWishlistResponse(false);
    }
}
