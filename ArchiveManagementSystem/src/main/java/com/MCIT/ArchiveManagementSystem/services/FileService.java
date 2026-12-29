package com.MCIT.ArchiveManagementSystem.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.MCIT.ArchiveManagementSystem.models.FileEntity;
import com.MCIT.ArchiveManagementSystem.repositories.FileRepository;
import com.MCIT.ArchiveManagementSystem.security.ManagementSecurityService;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class FileService {
    
    private static final Logger logger = LoggerFactory.getLogger(FileService.class);
    
    @Value("${spring.file.directory}")
    private String uploadDir;
    
    @Value("${scanner.folder.path:C:/ScannerOutput}")
    private String scannerFolderPath;

    // Only these types may open inside the browser; everything else is downloaded
    private static final Map<String, String> INLINE_TYPES = Map.of(
            "pdf", "application/pdf",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "png", "image/png",
            "gif", "image/gif",
            "webp", "image/webp");

    private static final Long HIFZIYA_ID = 2L;
    private static final Long MAKHZAN_ID = 3L;

    private final FileRepository fileRepository;
    private final ManagementSecurityService managementSecurity;

    public FileService(FileRepository fileRepository, ManagementSecurityService managementSecurity) {
        this.fileRepository = fileRepository;
        this.managementSecurity = managementSecurity;
    }

    // A user may open a file only if one of its records belongs to the user's department
    private boolean canOpenFile(String fileName) {
        if (hasAccessTo(null)) {
            return true; // admin
        }
        return fileRepository.findAllByFilePath(fileName).stream()
                .map(this::getOwnerManagementId)
                .anyMatch(ownerId -> ownerId != null && hasAccessTo(ownerId));
    }

    private Long getOwnerManagementId(FileEntity f) {
        if (f.getMakzanReceipt() != null || f.getMakhzanWaradaSadera() != null
                || f.getMakzanAnnualReport() != null || f.getMakzanSubmissionReport() != null) {
            return MAKHZAN_ID;
        }
        if (f.getHifziyaWaradaSadera() != null || f.getHifziyaHazari() != null
                || f.getSawanih() != null || f.getMinotMakatib() != null) {
            return HIFZIYA_ID;
        }
        return null;
    }

    // With null, only an admin passes
    private boolean hasAccessTo(Long managementId) {
        try {
            managementSecurity.validateManagementAccess(managementId);
            return true;
        } catch (ResponseStatusException e) {
            return false;
        }
    }

    /**
     * Copies one file from the scanner folder to the upload folder.
     * The caller sets the parent record and saves the entity.
     * Throws an error (and so cancels the whole save) when the file cannot be copied.
     */
    public FileEntity copyScannerFile(String scannerFileName) {
        Path source = resolveScannerFile(scannerFileName);
        String originalName = source.getFileName().toString();
        String uniqueName = UUID.randomUUID() + "_" + originalName;

        try {
            Path uploadPath = Paths.get(uploadDir);
            Files.createDirectories(uploadPath);
            Path target = uploadPath.resolve(uniqueName);
            deleteOnRollback(target);
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);

            String fileType = Files.probeContentType(target);
            FileEntity fe = new FileEntity();
            fe.setFilePath(uniqueName);
            fe.setFileName(originalName);
            fe.setFileType(fileType != null ? fileType : "application/octet-stream");
            fe.setFileSize(Files.size(target));
            return fe;
        } catch (IOException e) {
            logger.error("Failed to copy scanner file: {}", originalName, e);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "د سکنر فایل کاپي نشو: " + originalName);
        }
    }

    // Accepts only a file that is directly inside the scanner folder
    private Path resolveScannerFile(String name) {
        Path folder = Paths.get(scannerFolderPath).toAbsolutePath().normalize();
        Path source = null;
        try {
            if (name != null && !name.isBlank()) {
                source = folder.resolve(name).normalize();
            }
        } catch (InvalidPathException e) {
            logger.warn("Invalid scanner file name");
        }
        if (source == null || !folder.equals(source.getParent())
                || !Files.isRegularFile(source, LinkOption.NOFOLLOW_LINKS)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "د سکنر فایل ونه موندل شو. د فایلونو لیست تازه کړئ: " + name);
        }
        return source;
    }

    /**
     * Shows PDF files and images in the browser. All other types (html, svg, ...)
     * are sent as a download, so a script inside them can never run on our site.
     */
    public ResponseEntity<Resource> buildDownloadResponse(Resource resource) {
        String name = resource.getFilename() == null ? "file" : resource.getFilename();
        // Remove the "uuid_" prefix, so the user sees the original name
        name = name.replaceFirst("^[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}_", "");
        String extension = name.substring(name.lastIndexOf('.') + 1).toLowerCase();
        String inlineType = INLINE_TYPES.get(extension);

        ContentDisposition disposition = (inlineType != null
                ? ContentDisposition.inline()
                : ContentDisposition.attachment())
                .filename(name, StandardCharsets.UTF_8)
                .build();

        return ResponseEntity.ok()
                .contentType(inlineType != null
                        ? MediaType.parseMediaType(inlineType)
                        : MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(resource);
    }

    /**
     * Removes only the files that the user took out of the list.
     * orphanRemoval deletes the rows, deleteFile cleans the disk after the commit.
     */
    public void removeFiles(List<FileEntity> files, List<Long> removedFileIds) {
        if (files == null || removedFileIds == null || removedFileIds.isEmpty()) {
            return;
        }
        files.removeIf(file -> {
            if (!removedFileIds.contains(file.getId())) {
                return false;
            }
            deleteFile(file.getFilePath());
            return true;
        });
    }

    // If the database save fails, do not leave the new file on the disk
    private void deleteOnRollback(Path file) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    try {
                        Files.deleteIfExists(file);
                    } catch (IOException e) {
                        logger.warn("Could not remove file after rollback: {}", file);
                    }
                }
            }
        });
    }

    // Save a single file
    public String savefile(MultipartFile file, Object entity) {
        try {
            File directory = new File(uploadDir);
            if (!directory.exists()) {
                directory.mkdirs();
                logger.info("📁 د اپلوډ ډایرکټوری جوړ شو: {}", uploadDir);
            }

            String originalFileName = file.getOriginalFilename();
            String uniqueFileName = UUID.randomUUID().toString() + "_" + originalFileName;
            Path filePath = Paths.get(uploadDir, uniqueFileName);
            
            deleteOnRollback(filePath);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
            
            logger.info("✅ فایل په بریالیتوب سره ذخیره شو: {}", uniqueFileName);
            return uniqueFileName;
            
        } catch (IOException e) {
            logger.error("❌ د فایل د ذخیره کولو کې ستونزه: {}", e.getMessage());
            throw new RuntimeException("د فایل ذخیره کول ناکام شول: " + e.getMessage());
        }
    }

    // Save multiple files
    public List<String> savefiles(MultipartFile[] files, Object entity) {
        List<String> savedPaths = new ArrayList<>();
        
        try {
            File directory = new File(uploadDir);
            if (!directory.exists()) {
                directory.mkdirs();
                logger.info("📁 د اپلوډ ډایرکټوری جوړ شو: {}", uploadDir);
            }

            for (MultipartFile file : files) {
                if (file != null && !file.isEmpty()) {
                    String originalFileName = file.getOriginalFilename();
                    String uniqueFileName = UUID.randomUUID().toString() + "_" + originalFileName;
                    Path filePath = Paths.get(uploadDir, uniqueFileName);
                    
                    deleteOnRollback(filePath);
                    Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);
                    savedPaths.add(uniqueFileName);
                    
                    logger.info("✅ فایل ذخیره شو: {}", uniqueFileName);
                }
            }
            
            return savedPaths;
            
        } catch (IOException e) {
            logger.error("❌ د فایلونو د ذخیره کولو کې ستونزه: {}", e.getMessage());
            throw new RuntimeException("د فایلونو ذخیره کول ناکام شول: " + e.getMessage());
        }
    }

    // Safe file deletion
    // Inside a transaction the file is removed only after the database commit,
    // so a failed save never destroys the old file
    public void deleteFile(String fileName) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteFromDisk(fileName);
                }
            });
            return;
        }
        deleteFromDisk(fileName);
    }

    private void deleteFromDisk(String fileName) {
        try {
            Path filePath = Paths.get(uploadDir, fileName);
            File file = filePath.toFile();
            
            if (file.exists()) {
                boolean deleted = Files.deleteIfExists(filePath);
                if (deleted) {
                    logger.info("✅ فایل په بریالیتوب سره حذف شو: {}", fileName);
                } else {
                    logger.warn("⚠️ فایل حذف نه شو: {}", fileName);
                }
            } else {
                logger.warn("⚠️ فایل ونه موندل شو (شاید مخکې له دې حذف شوی وي): {}", filePath);
            }
            
        } catch (IOException e) {
            logger.error("❌ د فایل د حذف کولو کې ستونزه {}: {}", fileName, e.getMessage());
        }
    }

    // Delete file entity
    public void deleteFileEntity(Long fileId) {
        try {
            logger.info("📝 د فایل حذف کول پیل کیږي - ID: {}", fileId);
            
            FileEntity fileEntity = fileRepository.findById(fileId)
                    .orElseThrow(() -> new RuntimeException("فایل ونه موندل شو - ID: " + fileId));
            
            String filePath = fileEntity.getFilePath();
            if (filePath != null && !filePath.isEmpty()) {
                deleteFile(filePath);
            }
            
            fileRepository.delete(fileEntity);
            
            logger.info("✅ فایل په بریالیتوب سره حذف شو - ID: {}", fileId);
            
        } catch (RuntimeException e) {
            logger.error("❌ فایل ونه موندل شو: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            logger.error("❌ د فایل د حذف کولو کې ستونزه: {}", e.getMessage());
            throw new RuntimeException("د فایل حذف کول ناکام شول: " + e.getMessage());
        }
    }

    /**
     * Load file as resource for download/preview
     * Enhanced with clear Pashto error messages
     */
    public Resource loadFileAsResource(String fileName) {
        if (!canOpenFile(fileName)) {
            logger.warn("File access denied (not in the user's department): {}", fileName);
            // Same answer as a missing file, so nobody learns that the file exists
            throw new RuntimeException("فایل په سرور کې نشته: " + fileName);
        }

        try {
            logger.info("🔍 د فایل لټون پیل کیږي: {}", fileName);
            logger.info("📁 اپلوډ ډایرکټوری: {}", uploadDir);
            
            // First, try exact match
            Path exactFilePath = Paths.get(uploadDir).resolve(fileName).normalize();
            logger.info("🔍 د فایل مستقیم لټون: {}", exactFilePath);
            
            Resource resource = new UrlResource(exactFilePath.toUri());
            
            if (resource.exists() && resource.isReadable()) {
                logger.info("✅ فایل وموندل شو (مستقیم سره): {}", fileName);
                return resource;
            }
            
            // If exact match fails, search for file with UUID prefix
            logger.warn("⚠️ فایل په مستقیم ډول ونه موندل شو، د UUID سره لټون کیږي...");
            
            File directory = new File(uploadDir);
            if (directory.exists() && directory.isDirectory()) {
                File[] files = directory.listFiles((dir, name) -> name.endsWith("_" + fileName));
                
                if (files != null && files.length > 0) {
                    Path foundFilePath = files[0].toPath();
                    resource = new UrlResource(foundFilePath.toUri());
                    
                    logger.info("✅ فایل د UUID سره وموندل شو: {}", files[0].getName());
                    return resource;
                }
            }
            
            // File not found - throw clear Pashto error
            logger.error("❌ فایل نشته: {}", fileName);
            logger.error("📂 د ډایرکټوری ځای: {}", uploadDir);
            
            // List available files for debugging (limit to 20)
            if (directory.exists()) {
                File[] allFiles = directory.listFiles();
                if (allFiles != null && allFiles.length > 0) {
                    logger.error("📋 موجود فایلونه ({} فایلونه):", allFiles.length);
                    int count = 0;
                    for (File f : allFiles) {
                        if (count < 20) { // Only log first 20 files
                            logger.error("   - {}", f.getName());
                            count++;
                        }
                    }
                    if (allFiles.length > 20) {
                        logger.error("   ... او {} نور فایلونه", allFiles.length - 20);
                    }
                } else {
                    logger.error("   (ډایرکټوری خالي دی)");
                }
            } else {
                logger.error("   (ډایرکټوری نشته)");
            }
            
            // Throw exception with clear Pashto message
            throw new FileNotFoundException(
                "فایل په سرور کې نشته: " + fileName + 
                ". دا فایل شاید حذف شوی وي یا هیڅکله اپلوډ نه و شوی."
            );
            
        } catch (FileNotFoundException e) {
            // Re-throw our custom exception with Pashto message
            throw new RuntimeException(e.getMessage());
        } catch (Exception e) {
            logger.error("❌ د فایل د لوډ کولو کې ستونزه {}: {}", fileName, e.getMessage());
            throw new RuntimeException("د فایل لوډ کول ناکام شول: " + e.getMessage());
        }
    }
    
    /**
     * Custom exception for file not found
     */
    public static class FileNotFoundException extends Exception {
        public FileNotFoundException(String message) {
            super(message);
        }
    }
}