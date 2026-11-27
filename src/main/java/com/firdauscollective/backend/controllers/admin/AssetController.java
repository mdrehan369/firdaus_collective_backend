package com.firdauscollective.backend.controllers.admin;

import com.firdauscollective.backend.dtos.asset.AssetResponse;
import com.firdauscollective.backend.services.AssetService;
import com.firdauscollective.backend.utils.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/assets")
public class AssetController {

    private AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<List<AssetResponse>> uploadAsset(@RequestParam("files")List<MultipartFile> files) {
        List<AssetResponse> responses = this.assetService.uploadAssets(files);
        return new ApiResponse<>(HttpStatus.CREATED, "Uploaded!", responses);
    }
}