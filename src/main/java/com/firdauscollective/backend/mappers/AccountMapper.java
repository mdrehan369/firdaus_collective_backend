package com.firdauscollective.backend.mappers;

import com.firdauscollective.backend.dtos.auth.ClientAccountResponse;
import com.firdauscollective.backend.dtos.auth.CreateAccountResponse;
import com.firdauscollective.backend.dtos.customer.CustomerResponse;
import com.firdauscollective.backend.models.AccountModel;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AccountMapper {
    @Mapping(target = "isVerified", source = "verified")
    CreateAccountResponse toResponse(AccountModel accountModel);

    @Mapping(target = "isVerified", source = "verified")
    ClientAccountResponse toClientResponse(AccountModel accountModel);

    @Mapping(target = "isVerified", source = "verified")
    @Mapping(target = "oAuthProvider", source = "OAuthProvider")
    CustomerResponse toCustomerResponse(AccountModel accountModel);
}
