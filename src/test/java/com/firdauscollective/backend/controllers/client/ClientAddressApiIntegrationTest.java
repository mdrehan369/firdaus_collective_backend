package com.firdauscollective.backend.controllers.client;

import com.firdauscollective.backend.models.AccountModel;
import com.firdauscollective.backend.models.AddressModel;
import com.firdauscollective.backend.repositories.AccountRepository;
import com.firdauscollective.backend.repositories.AddressRepository;
import com.firdauscollective.backend.security.JwtService;
import com.firdauscollective.backend.utils.enums.AccountRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ClientAddressApiIntegrationTest {

    private static final String BASE_PATH = "/api/v1/checkout/addresses";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Test
    void createAddress_returnsCreatedAddress() throws Exception {
        AccountModel account = saveAccount("address-create@example.com");

        mockMvc.perform(post(BASE_PATH)
                        .header("Authorization", "Bearer " + tokenFor(account))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "  Jane   Doe  ",
                                  "phone": " +91 98765-43210 ",
                                  "address": " 221B   Baker Street ",
                                  "city": " Mumbai ",
                                  "state": " Maharashtra ",
                                  "postalCode": " 400 001 ",
                                  "country": " India "
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Created!"))
                .andExpect(jsonPath("$.data.name").value("Jane Doe"))
                .andExpect(jsonPath("$.data.phone").value("+919876543210"))
                .andExpect(jsonPath("$.data.address").value("221B Baker Street"))
                .andExpect(jsonPath("$.data.city").value("Mumbai"))
                .andExpect(jsonPath("$.data.state").value("Maharashtra"))
                .andExpect(jsonPath("$.data.postalCode").value("400 001"))
                .andExpect(jsonPath("$.data.country").value("India"));

        assertThat(addressRepository.findByAccount_Id(account.getId())).hasSize(1);
    }

    @Test
    void createAddress_requiresAuthentication() throws Exception {
        mockMvc.perform(post(BASE_PATH)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreatePayload()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createAddress_rejectsInvalidPayload() throws Exception {
        AccountModel account = saveAccount("address-invalid@example.com");

        mockMvc.perform(post(BASE_PATH)
                        .header("Authorization", "Bearer " + tokenFor(account))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "phone": "123",
                                  "address": "",
                                  "city": "",
                                  "state": "",
                                  "postalCode": "",
                                  "country": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation Error"))
                .andExpect(jsonPath("$.errors.errors.name").exists())
                .andExpect(jsonPath("$.errors.errors.phone").exists());
    }

    @Test
    void getAllAddresses_returnsOnlyCurrentUsersAddresses() throws Exception {
        AccountModel account = saveAccount("address-list@example.com");
        AccountModel other = saveAccount("address-list-other@example.com");
        saveAddress(account, "Mine");
        saveAddress(other, "Other");

        mockMvc.perform(get(BASE_PATH)
                        .header("Authorization", "Bearer " + tokenFor(account)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Fetched!"))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].name").value("Mine"));
    }

    @Test
    void getAllAddresses_requiresAuthentication() throws Exception {
        mockMvc.perform(get(BASE_PATH))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateAddress_updatesOwnedAddress() throws Exception {
        AccountModel account = saveAccount("address-update@example.com");
        AddressModel address = saveAddress(account, "Old Name");

        mockMvc.perform(patch(BASE_PATH + "/{addressId}", address.getId())
                        .header("Authorization", "Bearer " + tokenFor(account))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "New Name",
                                  "city": "Pune"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Updated!"))
                .andExpect(jsonPath("$.data.name").value("New Name"))
                .andExpect(jsonPath("$.data.city").value("Pune"))
                .andExpect(jsonPath("$.data.state").value("Maharashtra"));

        AddressModel updated = addressRepository.findById(address.getId()).orElseThrow();
        assertThat(updated.getName()).isEqualTo("New Name");
        assertThat(updated.getCity()).isEqualTo("Pune");
        assertThat(updated.getState()).isEqualTo("Maharashtra");
    }

    @Test
    void updateAddress_rejectsBlankOrInvalidOptionalField() throws Exception {
        AccountModel account = saveAccount("address-update-invalid@example.com");
        AddressModel address = saveAddress(account, "Old Name");

        mockMvc.perform(patch(BASE_PATH + "/{addressId}", address.getId())
                        .header("Authorization", "Bearer " + tokenFor(account))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   ",
                                  "phone": "123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation Error"));
    }

    @Test
    void updateAddress_returnsNotFoundForOtherUsersAddress() throws Exception {
        AccountModel owner = saveAccount("address-owner@example.com");
        AccountModel other = saveAccount("address-other@example.com");
        AddressModel address = saveAddress(owner, "Owner Address");

        mockMvc.perform(patch(BASE_PATH + "/{addressId}", address.getId())
                        .header("Authorization", "Bearer " + tokenFor(other))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Hacker"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Resource Not Found"));
    }

    @Test
    void updateAddress_requiresAuthentication() throws Exception {
        mockMvc.perform(patch(BASE_PATH + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"X\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deleteAddress_deletesOwnedAddress() throws Exception {
        AccountModel account = saveAccount("address-delete@example.com");
        AddressModel address = saveAddress(account, "Delete Me");

        mockMvc.perform(delete(BASE_PATH + "/{addressId}", address.getId())
                        .header("Authorization", "Bearer " + tokenFor(account)))
                .andExpect(status().isNoContent());

        assertThat(addressRepository.findById(address.getId())).isEmpty();
    }

    @Test
    void deleteAddress_returnsNotFoundForOtherUsersAddress() throws Exception {
        AccountModel owner = saveAccount("address-delete-owner@example.com");
        AccountModel other = saveAccount("address-delete-other@example.com");
        AddressModel address = saveAddress(owner, "Owner Address");

        mockMvc.perform(delete(BASE_PATH + "/{addressId}", address.getId())
                        .header("Authorization", "Bearer " + tokenFor(other)))
                .andExpect(status().isNotFound());

        assertThat(addressRepository.findById(address.getId())).isPresent();
    }

    @Test
    void deleteAddress_requiresAuthentication() throws Exception {
        mockMvc.perform(delete(BASE_PATH + "/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void openApiDocs_describeAddressOperations() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses'].get.operationId").value("getAddresses"))
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses'].get.tags[0]").value("Addresses"))
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses'].get.security[0].bearerAuth").exists())
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses'].get.responses['401'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses'].post.operationId").value("createAddress"))
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses'].post.responses['400'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses'].post.responses['401'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses/{addressId}'].patch.operationId").value("updateAddress"))
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses/{addressId}'].patch.parameters[0].name").value("addressId"))
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses/{addressId}'].patch.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses/{addressId}'].patch.responses['400'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses/{addressId}'].patch.responses['404'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses/{addressId}'].delete.operationId").value("deleteAddress"))
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses/{addressId}'].delete.responses['204']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses/{addressId}'].delete.responses['401'].content['*/*'].schema['$ref']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/checkout/addresses/{addressId}'].delete.responses['404'].content['*/*'].schema['$ref']").exists());
    }

    private AccountModel saveAccount(String email) {
        AccountModel account = new AccountModel();
        account.setEmail(email);
        account.setName("Test User");
        account.setRole(AccountRole.CUSTOMER);
        account.setVerified(true);
        return accountRepository.save(account);
    }

    private AddressModel saveAddress(AccountModel account, String name) {
        AddressModel address = new AddressModel();
        address.setAccount(account);
        address.setName(name);
        address.setPhone("9876543210");
        address.setAddress("221B Baker Street");
        address.setCity("Mumbai");
        address.setState("Maharashtra");
        address.setPostalCode("400001");
        address.setCountry("India");
        return addressRepository.save(address);
    }

    private String tokenFor(AccountModel account) {
        return jwtService.generateToken(User.withUsername(account.getEmail())
                .password("test-password")
                .roles(account.getRole().name())
                .build());
    }

    private String validCreatePayload() {
        return """
                {
                  "name": "Jane Doe",
                  "phone": "9876543210",
                  "address": "221B Baker Street",
                  "city": "Mumbai",
                  "state": "Maharashtra",
                  "postalCode": "400001",
                  "country": "India"
                }
                """;
    }
}
