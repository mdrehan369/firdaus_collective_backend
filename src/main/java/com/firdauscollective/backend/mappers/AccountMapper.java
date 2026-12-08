package com.firdauscollective.backend.mappers;

import com.firdauscollective.backend.dtos.auth.CreateAccountResponse;
import com.firdauscollective.backend.models.AccountModel;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AccountMapper {
    CreateAccountResponse toResponse(AccountModel accountModel);
}
