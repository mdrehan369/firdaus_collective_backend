package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.ImageKitHelper;
import com.firdauscollective.backend.core.exceptions.AssetUploadException;
import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.dtos.asset.AssetResponse;
import com.firdauscollective.backend.mappers.AssetMapper;
import com.firdauscollective.backend.models.AssetModel;
import com.firdauscollective.backend.repositories.AssetRepository;
import com.firdauscollective.backend.utils.enums.AssetType;
import io.imagekit.models.files.FileUploadResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssetServiceTest {

    @Mock
    private AssetRepository assetRepository;

    @Mock
    private ImageKitHelper imageKitHelper;

    @Mock
    private AssetMapper assetMapper;

    @InjectMocks
    private AssetService assetService;

    @Test
    void uploadAssets_savesAssetAndReturnsFileId() {
        MockMultipartFile file = new MockMultipartFile(
                "files",
                "photo.png",
                "image/png",
                new byte[]{1}
        );
        FileUploadResponse imagekitResponse = FileUploadResponse.builder()
                .fileId("file-1")
                .url("https://ik.imagekit.io/firdauscollective/photo.png")
                .build();
        AssetResponse expected = new AssetResponse(
                1L,
                "https://ik.imagekit.io/firdauscollective/photo.png",
                "file-1",
                AssetType.IMAGE
        );

        when(imageKitHelper.uploadAsset(file)).thenReturn(imagekitResponse);
        when(assetRepository.save(any(AssetModel.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(assetMapper.toResponse(any(AssetModel.class))).thenReturn(expected);

        List<AssetResponse> result = assetService.uploadAssets(List.of(file));

        assertThat(result).containsExactly(expected);

        ArgumentCaptor<AssetModel> captor = ArgumentCaptor.forClass(AssetModel.class);
        verify(assetRepository).save(captor.capture());
        assertThat(captor.getValue().getFileId()).isEqualTo("file-1");
        assertThat(captor.getValue().getAssetType()).isEqualTo(AssetType.IMAGE);
    }

    @Test
    void uploadAssets_cleansUpUploadedFilesWhenLaterUploadFails() {
        MockMultipartFile first = new MockMultipartFile(
                "files",
                "first.png",
                "image/png",
                new byte[]{1}
        );
        MockMultipartFile second = new MockMultipartFile(
                "files",
                "second.png",
                "image/png",
                new byte[]{2}
        );
        FileUploadResponse firstResponse = FileUploadResponse.builder()
                .fileId("file-1")
                .url("https://ik.imagekit.io/firdauscollective/first.png")
                .build();
        AssetUploadException failure = new AssetUploadException(
                "Image storage is unavailable",
                HttpStatus.BAD_GATEWAY
        );

        when(imageKitHelper.uploadAsset(first)).thenReturn(firstResponse);
        when(imageKitHelper.uploadAsset(second)).thenThrow(failure);
        when(assetRepository.save(any(AssetModel.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(assetMapper.toResponse(any(AssetModel.class)))
                .thenReturn(new AssetResponse(null, "url", "file-1", AssetType.IMAGE));

        assertThatThrownBy(() -> assetService.uploadAssets(List.of(first, second)))
                .isSameAs(failure);

        verify(imageKitHelper).deleteAssetQuietly("file-1");
    }

    @Test
    void uploadAssets_rejectsEmptyFile() {
        MockMultipartFile empty = new MockMultipartFile(
                "files",
                "empty.png",
                "image/png",
                new byte[0]
        );

        assertThatThrownBy(() -> assetService.uploadAssets(List.of(empty)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Uploaded file is empty!");

        verifyNoInteractions(imageKitHelper, assetRepository, assetMapper);
    }
}
