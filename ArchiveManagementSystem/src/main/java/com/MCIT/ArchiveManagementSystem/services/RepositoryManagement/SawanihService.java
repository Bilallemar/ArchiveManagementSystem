package com.MCIT.ArchiveManagementSystem.services.RepositoryManagement;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.MCIT.ArchiveManagementSystem.dtos.SawanihSummaryDTO;
import com.MCIT.ArchiveManagementSystem.models.FileEntity;
import com.MCIT.ArchiveManagementSystem.models.RepositoryManagement.Sawanih;
import com.MCIT.ArchiveManagementSystem.repositories.FileRepository;
import com.MCIT.ArchiveManagementSystem.repositories.RepositoryManagement.SawanihRepository;
import com.MCIT.ArchiveManagementSystem.services.FileService;
import com.MCIT.ArchiveManagementSystem.util.AuditLogHelper;

import jakarta.transaction.Transactional;

@Service
public class SawanihService {

    private static final Logger logger = LoggerFactory.getLogger(HifziyaWaradaSaderaService.class);
    private final SawanihRepository sawanihRepository;
    private final FileService fileService;
    private final FileRepository fileRepository;
    private final AuditLogHelper auditLogHelper;
    private static final String TABLE_NAME = "sawanih";

    public SawanihService(
            SawanihRepository sawanihRepository,
            FileService fileService,
            FileRepository fileRepository,
            AuditLogHelper auditLogHelper) {
        this.sawanihRepository = sawanihRepository;
        this.fileService = fileService;
        this.fileRepository = fileRepository;
        this.auditLogHelper = auditLogHelper;
    }

    public Page<SawanihSummaryDTO> getAllSawanihs(
            Long managementId,
            Boolean isSawanih,
            String field,
            String term,
            int page,
            int size) {

        Pageable pageable = PageRequest.of(page, size);
        String cleanTerm = (term == null) ? "" : term.trim();

        Page<Sawanih> raw = sawanihRepository.searchSawanihRepository(
                managementId, isSawanih, field, cleanTerm, pageable);

        return raw.map(s -> new SawanihSummaryDTO(
                s.getId(),
                s.getName(),
                s.getFatherName(),
                s.getParsalNumber(),
                s.getIncommingDate(),
                s.getOrg() != null ? s.getOrg().getName() : null,
                s.getIsSawanih()));
    }

    public Optional<Sawanih> getSawanihById(Integer id) {
        return sawanihRepository.findById(id);
    }

    @Transactional
    public Sawanih createSawanih(Sawanih sawanih, MultipartFile[] fileURL,
            List<String> scannerFiles) {
        System.out.println("🔍 scannerFiles received: " + scannerFiles);

        // Save the main entity first
        sawanih = sawanihRepository.save(sawanih);

        List<FileEntity> fileEntities = new ArrayList<>(); // ← OUTSIDE everything

        // Block 1: Handle manually uploaded files
        if (fileURL != null && fileURL.length > 0) {
            System.out.println("Saving " + fileURL.length + " uploaded files");
            List<String> storedPaths = fileService.savefiles(fileURL, sawanih);
            for (int i = 0; i < fileURL.length; i++) {
                MultipartFile file = fileURL[i];
                FileEntity fe = new FileEntity();
                fe.setFilePath(storedPaths.get(i));
                fe.setFileName(file.getOriginalFilename());
                fe.setFileType(file.getContentType());
                fe.setSawanih(sawanih);
                fileRepository.save(fe);
                fileEntities.add(fe);
                System.out.println("✅ Saved uploaded file: " + file.getOriginalFilename());
            }
        } // ← Block 1 ends here

        // Block 2: Handle scanner files — OUTSIDE Block 1
        if (scannerFiles != null && !scannerFiles.isEmpty()) {
            System.out.println("📁 Processing " + scannerFiles.size() + " scanner files");
            for (String name : scannerFiles) {
                FileEntity fe = fileService.copyScannerFile(name);
                fe.setSawanih(sawanih);
                fileRepository.save(fe);
                fileEntities.add(fe);
            } // ← Block 2 ends here

            // OUTSIDE both blocks
            sawanih.setFiles(fileEntities);
        } else {
            System.out.println("No files to save in Service");
        }

        auditLogHelper.logCreate(TABLE_NAME, sawanih.getId().longValue(),
                sawanih.getDescription());
        return sawanih;
    }

    @Transactional
    public Sawanih updateSawanih(Integer id, Sawanih sawanihDetails, MultipartFile[] fileURL,
            List<String> scannerFiles) {
        Sawanih existingDoc = sawanihRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Not found: " + id));

        existingDoc.setName(sawanihDetails.getName());
        existingDoc.setFatherName(sawanihDetails.getFatherName());
        existingDoc.setIncommingDate(sawanihDetails.getIncommingDate());
        existingDoc.setOutgoingDate(sawanihDetails.getOutgoingDate());
        existingDoc.setOrg(sawanihDetails.getOrg());
        existingDoc.setParsalNumber(sawanihDetails.getParsalNumber());
        existingDoc.setPageQuantity(sawanihDetails.getPageQuantity());
        existingDoc.setDescription(sawanihDetails.getDescription());
        existingDoc.setCabinetFile(sawanihDetails.getCabinetFile());

        // Update or add files if provided
        boolean hasNewFiles = (fileURL != null && fileURL.length > 0);
        boolean hasScannerFiles = (scannerFiles != null && !scannerFiles.isEmpty());

        if (hasNewFiles || hasScannerFiles) {
            // ✅ Delete old files from disk and DB
            if (existingDoc.getFiles() != null && !existingDoc.getFiles().isEmpty()) {
                for (FileEntity oldFile : existingDoc.getFiles()) {
                    fileService.deleteFile(oldFile.getFilePath());
                    logger.info("Deleted old file: {}", oldFile.getFileName());
                }
                existingDoc.getFiles().clear();
                fileRepository.flush(); // ✅ make sure deletes happen before inserts
            }
        }

        // ── Handle manual uploaded files ──────────────────────
        if (hasNewFiles) {
            List<String> storedPaths = fileService.savefiles(fileURL, existingDoc);
            for (int i = 0; i < fileURL.length; i++) {
                MultipartFile file = fileURL[i];
                if (file == null || file.isEmpty())
                    continue;

                FileEntity fe = new FileEntity();
                fe.setFilePath(storedPaths.get(i));
                fe.setFileName(file.getOriginalFilename()); // ✅ keep original name
                fe.setFileType(file.getContentType());
                fe.setFileSize(file.getSize());
                fe.setSawanih(existingDoc);
                fileRepository.save(fe);
                existingDoc.getFiles().add(fe);
                System.out.println("✅ Manual file saved on update: " + file.getOriginalFilename());
            }
        }

        // ── Handle scanner files ───────────────────────────────
        if (hasScannerFiles) {
            for (String scannerFileName : scannerFiles) {
                FileEntity fe = fileService.copyScannerFile(scannerFileName);
                fe.setSawanih(existingDoc);
                fileRepository.save(fe);
                existingDoc.getFiles().add(fe);
            }
        }

        Sawanih updated = sawanihRepository.save(existingDoc);
        auditLogHelper.logUpdate(TABLE_NAME, existingDoc.getId().longValue(),
                existingDoc.getDescription());
        return updated;
    }

    @Transactional
    public void deleteSawanih(Integer id) {
        Sawanih sawanih = sawanihRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Sawanih not found with id: " + id));

        // Delete associated files
        if (sawanih.getFiles() != null) {
            for (FileEntity file : sawanih.getFiles()) {
                fileService.deleteFile(file.getFilePath());
            }
        }

        auditLogHelper.logDelete(TABLE_NAME, id.longValue(), sawanih.getDescription());

        sawanihRepository.delete(sawanih);
    }
}