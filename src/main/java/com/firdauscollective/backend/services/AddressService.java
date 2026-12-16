package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.dtos.address.AddressSummary;
import com.firdauscollective.backend.dtos.address.CreateAddressRequest;
import com.firdauscollective.backend.dtos.address.UpdateAddressRequest;
import com.firdauscollective.backend.mappers.AddressMapper;
import com.firdauscollective.backend.models.AddressModel;
import com.firdauscollective.backend.repositories.AddressRepository;
import com.firdauscollective.backend.security.AccountPrincipal;
import com.firdauscollective.backend.utils.UtilityMethods;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressService {
    private final AddressRepository addressRepository;

    private final AddressMapper addressMapper;

    public AddressService(AddressRepository addressRepository, AddressMapper addressMapper) {
        this.addressRepository = addressRepository;
        this.addressMapper = addressMapper;
    }

    @Transactional
    public AddressSummary createAddress(CreateAddressRequest request) {
        AccountPrincipal account = UtilityMethods.getCurrentAccount();

        AddressModel address = new AddressModel();
        address.setAccount(account.getAccount());
        address.setName(request.name());
        address.setCity(request.city());
        address.setState(request.state());
        address.setCountry(request.country());
        address.setPostalCode(request.postalCode());
        address.setPhone(request.phone());
        address.setAddress(request.address());

        AddressModel savedAddress = this.addressRepository.save(address);
        return this.addressMapper.toResponse(savedAddress);
    }

    @Transactional(readOnly = true)
    public List<AddressSummary> getAllAddresses() {
        AccountPrincipal account = UtilityMethods.getCurrentAccount();

        List<AddressModel> addresses = this.addressRepository.findByAccount_Id(account.getAccountId());

        return addresses.stream().map(addressMapper::toResponse).toList();
    }

    @Transactional
    public void removeAddress(Long addressId) {
        AccountPrincipal account = UtilityMethods.getCurrentAccount();

        AddressModel address = this.addressRepository.findByIdAndAccount_Id(addressId, account.getAccountId()).orElseThrow(
                () -> new ResourceNotFoundException("Address not found")
        );

        this.addressRepository.delete(address);
    }

    @Transactional
    public AddressSummary updateAddress(Long addressId, UpdateAddressRequest request) {

        AccountPrincipal account = UtilityMethods.getCurrentAccount();

        AddressModel address = this.addressRepository.findByIdAndAccount_Id(addressId, account.getAccountId()).orElseThrow(
                () -> new ResourceNotFoundException("Address not found")
        );

        if(request.name() != null) address.setName(request.name());
        if(request.city() != null) address.setCity(request.city());
        if(request.country() != null) address.setCountry(request.country());
        if(request.address() != null) address.setAddress(request.address());
        if(request.phone() != null) address.setPhone(request.phone());
        if(request.state() != null) address.setState(request.state());
        if(request.postalCode() != null) address.setPostalCode(request.postalCode());

        return this.addressMapper.toResponse(address);
    }
}
