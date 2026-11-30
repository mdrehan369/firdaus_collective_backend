package com.firdauscollective.backend.services;

import com.firdauscollective.backend.core.ImageKitHelper;
import com.firdauscollective.backend.core.exceptions.AssetUploadException;
import com.firdauscollective.backend.core.exceptions.BadRequestException;
import com.firdauscollective.backend.core.exceptions.ResourceNotFoundException;
import com.firdauscollective.backend.dtos.asset.AssetResponse;
import com.firdauscollective.backend.mappers.AssetMapper;
import com.firdauscollective.backend.models.AssetModel;
import com.firdauscollective.backend.models.ProductAssetModel;
import com.firdauscollective.backend.repositories.AssetRepository;
import com.firdauscollective.backend.utils.enums.AssetType;
import io.imagekit.models.files.FileUploadResponse;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class AssetService {

    private final AssetRepository assetRepository;
    private final ImageKitHelper imageKitHelper;
    private final AssetMapper assetMapper;

    public AssetService(AssetRepository assetRepository, ImageKitHelper imageKitHelper, AssetMapper assetMapper) {
        this.assetRepository = assetRepository;
        this.imageKitHelper = imageKitHelper;
        this.assetMapper = assetMapper;
    }

    @Transactional
    public List<AssetResponse> uploadAssets(List<MultipartFile> files) {
        for (MultipartFile file : files) {
            if (file.isEmpty()) {
                throw new BadRequestException("Uploaded file is empty!");
            }
        }

        List<AssetResponse> responses = new ArrayList<>();
        List<String> uploadedFileIds = new ArrayList<>();

        try {
            for (MultipartFile file : files) {
                FileUploadResponse imagekitResponse = imageKitHelper.uploadAsset(file);
                String fileId = imagekitResponse.fileId().orElse(null);
                String url = imagekitResponse.url().orElse(null);

                if (fileId != null) {
                    uploadedFileIds.add(fileId);
                }

                if (fileId == null || url == null) {
                    throw new AssetUploadException(
                            "Image storage returned an invalid response",
                            HttpStatus.BAD_GATEWAY
                    );
                }

                AssetModel asset = new AssetModel();
                asset.setUrl(url);
                asset.setFileId(fileId);
                asset.setAssetType(resolveAssetType(file.getContentType()));

                AssetModel savedAsset = assetRepository.save(asset);
                responses.add(assetMapper.toResponse(savedAsset));
            }

            return responses;
        } catch (RuntimeException ex) {
            uploadedFileIds.forEach(imageKitHelper::deleteAssetQuietly);
            throw ex;
        }
    }

    public void deleteAsset(Long assetId) {
        Optional<AssetModel> assetExists = this.assetRepository.findById(assetId);
        if(assetExists.isEmpty()) throw new ResourceNotFoundException("Asset not found!");

        AssetModel a = assetExists.get();
        this.imageKitHelper.deleteAssetQuietly(a.getFileId());
        this.assetRepository.delete(a);
    }

    private AssetType resolveAssetType(String contentType) {
        return contentType != null && contentType.startsWith("image/")
                ? AssetType.IMAGE
                : AssetType.VIDEO;
    }
}
