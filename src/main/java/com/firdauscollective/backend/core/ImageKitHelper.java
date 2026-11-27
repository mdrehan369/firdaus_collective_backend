package com.firdauscollective.backend.core;

import com.firdauscollective.backend.core.exceptions.AssetUploadException;
import io.imagekit.client.ImageKitClient;
import io.imagekit.errors.ImageKitException;
import io.imagekit.errors.ImageKitIoException;
import io.imagekit.errors.ImageKitServiceException;
import io.imagekit.models.files.FileUploadParams;
import io.imagekit.models.files.FileUploadResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

@Component
public class ImageKitHelper {

    private static final Logger log = LoggerFactory.getLogger(ImageKitHelper.class);

    private final ImageKitClient client;

    public ImageKitHelper(ImageKitClient client) {
        this.client = client;
    }

    public FileUploadResponse uploadAsset(MultipartFile file) {
        byte[] fileData;
        try {
            fileData = file.getBytes();
        } catch (IOException ex) {
            log.error("Could not read uploaded file", ex);
            throw new AssetUploadException("Could not read uploaded file", HttpStatus.BAD_REQUEST, ex);
        }

        FileUploadParams params = FileUploadParams.builder()
                .file(fileData)
                .fileName(UUID.randomUUID() + "-" + resolveFileName(file))
                .build();

        try {
            return client.files().upload(params);
        } catch (ImageKitServiceException ex) {
            log.error("ImageKit upload failed: status={}, body={}", ex.statusCode(), ex.body(), ex);

            HttpStatus status = switch (ex.statusCode()) {
                case 400, 422 -> HttpStatus.BAD_REQUEST;
                case 401, 403 -> HttpStatus.BAD_GATEWAY;
                case 429 -> HttpStatus.SERVICE_UNAVAILABLE;
                default -> HttpStatus.BAD_GATEWAY;
            };

            String message = status == HttpStatus.BAD_REQUEST
                    ? "Image storage rejected the file"
                    : "Image storage is unavailable";

            throw new AssetUploadException(message, status, ex);
        } catch (ImageKitIoException ex) {
            log.error("ImageKit is unreachable", ex);
            throw new AssetUploadException("Image storage is unavailable", HttpStatus.SERVICE_UNAVAILABLE, ex);
        } catch (ImageKitException ex) {
            log.error("Unexpected ImageKit failure", ex);
            throw new AssetUploadException("Image upload failed", HttpStatus.BAD_GATEWAY, ex);
        }
    }

    public void deleteAssetQuietly(String fileId) {
        try {
            client.files().delete(fileId);
        } catch (RuntimeException ex) {
            log.warn("Failed to clean up ImageKit file {}", fileId, ex);
        }
    }

    private String resolveFileName(MultipartFile file) {
        String originalFilename = Optional.ofNullable(file.getOriginalFilename()).orElse("upload");
        String filename = StringUtils.getFilename(StringUtils.cleanPath(originalFilename));

        return StringUtils.hasText(filename) ? filename : "upload";
    }
}
