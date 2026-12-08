package com.firdauscollective.backend.controllers.admin;

import com.firdauscollective.backend.core.ImageKitHelper;
import com.firdauscollective.backend.core.exceptions.AssetUploadException;
import io.imagekit.models.files.FileUploadResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(authorities = "ADMIN")
class AssetApiIntegrationTest {

    private static final String BASE_PATH = "/api/v1/admin/assets";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ImageKitHelper imageKitHelper;

    @Test
    void uploadAsset_returnsCreatedAssetWithFileId() throws Exception {
        FileUploadResponse imagekitResponse = FileUploadResponse.builder()
                .fileId("file-1")
                .url("https://ik.imagekit.io/firdauscollective/photo.png")
                .build();

        when(imageKitHelper.uploadAsset(any())).thenReturn(imagekitResponse);

        mockMvc.perform(multipart(BASE_PATH + "/upload")
                        .file(new MockMultipartFile(
                                "files",
                                "photo.png",
                                "image/png",
                                new byte[]{1}
                        )))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data[0].fileId").value("file-1"))
                .andExpect(jsonPath("$.data[0].url")
                        .value("https://ik.imagekit.io/firdauscollective/photo.png"));
    }

    @Test
    void uploadAsset_mapsImageKitFailureToBadGateway() throws Exception {
        when(imageKitHelper.uploadAsset(any()))
                .thenThrow(new AssetUploadException("Image storage is unavailable", HttpStatus.BAD_GATEWAY));

        mockMvc.perform(multipart(BASE_PATH + "/upload")
                        .file(new MockMultipartFile(
                                "files",
                                "photo.png",
                                "image/png",
                                new byte[]{1}
                        )))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.errors.status").value(502))
                .andExpect(jsonPath("$.errors.detail").value("Image storage is unavailable"));
    }
}
