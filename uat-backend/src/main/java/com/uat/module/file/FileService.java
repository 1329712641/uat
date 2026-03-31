package com.uat.module.file;

import com.uat.module.project.RequirementDocMapper;
import com.uat.module.project.entity.RequirementDoc;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import java.io.InputStream;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class FileService {

    private final MinioClient minioClient;
    private final RequirementDocMapper requirementDocMapper;

    @Value("${minio.bucket}")
    private String bucket;

    public RequirementDoc uploadRequirementDoc(Long projectId, Long userId, String version, MultipartFile file) throws Exception {
        String objectName = "projects/" + projectId + "/" + UUID.randomUUID() + "-" + file.getOriginalFilename();
        try (InputStream inputStream = file.getInputStream()) {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .stream(inputStream, file.getSize(), -1)
                    .contentType(file.getContentType())
                    .build());
        }
        RequirementDoc doc = new RequirementDoc();
        doc.setProjectId(projectId);
        doc.setFileName(file.getOriginalFilename());
        doc.setFilePath(objectName);
        doc.setFileSize(file.getSize());
        doc.setVersion(version);
        doc.setUploadedBy(userId);
        requirementDocMapper.insert(doc);
        return doc;
    }
}
