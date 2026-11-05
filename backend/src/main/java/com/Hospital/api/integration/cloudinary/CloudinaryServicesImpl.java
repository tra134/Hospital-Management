package com.Hospital.api.integration.cloudinary;

import com.Hospital.api.integration.cloudinary.CloudinaryUploadException;
import com.Hospital.api.integration.cloudinary.ICloudinaryServices;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;

@Slf4j
@Service
public class CloudinaryServicesImpl implements ICloudinaryServices {
    private final Cloudinary cloudinary;

    public CloudinaryServicesImpl(@Value("${cloudinary.url}") String cloudinaryUrl) {
        this.cloudinary = new Cloudinary(cloudinaryUrl);
        this.cloudinary.config.secure = true;
    }

    @Override
    public String uploadFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File must not be empty");
        }
        try {
            return uploadToCloudinary(file.getBytes());
        } catch (IOException e) {
            throw new CloudinaryUploadException("Failed to read upload file bytes", e);
        }
    }

    @Override
    public String uploadFile(File file) {
        if (file == null || file.exists()) {
            throw new IllegalArgumentException("File must exist");
        }
        return uploadToCloudinary(file);
    }

    private String uploadToCloudinary(Object source) {
        try {
            Object result = cloudinary.uploader().upload(
                    source,
                    ObjectUtils.asMap(
                            "resource_type", "auto",
                            "user_filename", "false",
                            "unique_filename", "true"
                    )
            );

            Object url = ((java.util.Map<String, Object>) result).get("url");
            if (url == null) {
                throw new CloudinaryUploadException("Cloud response missing 'url'", null);
            }
            return url.toString();
        } catch (Exception e) {
            log.error("Cloudinary upload failed", e);
            throw new CloudinaryUploadException("Failed to upload file to Cloudinary", e);
        }
    }


}