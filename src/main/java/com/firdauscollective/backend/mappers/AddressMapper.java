package com.firdauscollective.backend.mappers;

import com.firdauscollective.backend.dtos.address.AddressSummary;
import com.firdauscollective.backend.models.AddressModel;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface AddressMapper {
    AddressSummary toResponse(AddressModel address);
}
