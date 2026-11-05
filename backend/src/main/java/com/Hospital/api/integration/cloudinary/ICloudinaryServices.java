package com.Hospital.api.integration.cloudinary;

import org.springframework.web.multipart.MultipartFile;

import java.io.File;

public interface ICloudinaryServices {

    /** Uploads a file received from an HTTP multipart form submission. */
    String uploadFile(MultipartFile file);

    /** Uploads a file already present on disk (e.g. a generated report/export). */
    String uploadFile(File file);
}