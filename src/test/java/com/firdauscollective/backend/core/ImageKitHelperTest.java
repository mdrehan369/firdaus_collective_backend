package com.firdauscollective.backend.core;

import com.firdauscollective.backend.core.exceptions.AssetUploadException;
import io.imagekit.client.ImageKitClient;
import io.imagekit.errors.ImageKitServiceException;
import io.imagekit.models.files.FileUploadParams;
import io.imagekit.models.files.FileUploadResponse;
import io.imagekit.services.blocking.FileService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImageKitHelperTest {

    @Mock
    private ImageKitClient imageKitClient;

    @Mock
    private FileService fileService;

    @InjectMocks
    private ImageKitHelper imageKitHelper;

    @Test
    void uploadAsset_usesOriginalFilenameAndReturnsResponse() {
        MockMultipartFile file = new MockMultipartFile(
                "files",
                "photo.png",
                "image/png",
                new byte[]{1, 2, 3}
        );
        FileUploadResponse expected = FileUploadResponse.builder()
                .fileId("file-1")
                .url("https://ik.imagekit.io/firdauscollective/photo.png")
                .build();

        when(imageKitClient.files()).thenReturn(fileService);
        when(fileService.upload(any(FileUploadParams.class))).thenReturn(expected);

        FileUploadResponse result = imageKitHelper.uploadAsset(file);

        assertThat(result).isSameAs(expected);

        ArgumentCaptor<FileUploadParams> captor = ArgumentCaptor.forClass(FileUploadParams.class);
        verify(fileService).upload(captor.capture());
        assertThat(captor.getValue().fileName()).endsWith("-photo.png");
    }

    @Test
    void uploadAsset_maps403ToBadGateway() {
        MockMultipartFile file = new MockMultipartFile(
                "files",
                "photo.png",
                "image/png",
                new byte[]{1}
        );
        ImageKitServiceException forbidden = mock(ImageKitServiceException.class);
        when(forbidden.statusCode()).thenReturn(403);

        when(imageKitClient.files()).thenReturn(fileService);
        when(fileService.upload(any(FileUploadParams.class))).thenThrow(forbidden);

        assertThatThrownBy(() -> imageKitHelper.uploadAsset(file))
                .isInstanceOf(AssetUploadException.class)
                .satisfies(error -> assertThat(((AssetUploadException) error).getStatus())
                        .isEqualTo(HttpStatus.BAD_GATEWAY));
    }

    @Test
    void deleteAssetQuietly_swallowsCleanupFailure() {
        when(imageKitClient.files()).thenReturn(fileService);
        doThrow(new RuntimeException("cleanup failed")).when(fileService).delete("file-1");

        assertThatCode(() -> imageKitHelper.deleteAssetQuietly("file-1"))
                .doesNotThrowAnyException();

        verify(fileService).delete("file-1");
    }
}
