package com.fiap.centimeterx.infra.storage;

import com.fiap.centimeterx.infra.errors.exceptions.InvalidUploadException;
import com.fiap.centimeterx.infra.errors.exceptions.ResourceNotFoundException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

/**
 * Armazena as fotos de ocorrências em disco (em produção, trocar por S3/MinIO).
 * O banco guarda apenas a referência (nome do arquivo), nunca o binário. Os nomes
 * são gerados (UUID), nunca derivados do nome enviado pelo cliente, e o acesso é
 * confinado ao diretório base para impedir path traversal (Cybersecurity).
 */
@Slf4j
@Service
public class FileStorageService {

    @Value("${app.storage.dir}")
    private String storageDir;

    private Path baseDir;

    @PostConstruct
    void init() throws IOException {
        this.baseDir = Paths.get(storageDir).toAbsolutePath().normalize();
        Files.createDirectories(baseDir);
        log.info("Storage de uploads em {}", baseDir);
    }

    /** Salva o conteúdo e devolve a referência (nome do arquivo) a ser persistida. */
    public String store(byte[] content, String extension) {
        String filename = UUID.randomUUID() + "." + extension;
        Path target = baseDir.resolve(filename).normalize();
        ensureInsideBaseDir(target);
        try {
            Files.write(target, content);
            return filename;
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao salvar o arquivo de upload", e);
        }
    }

    public byte[] load(String storageRef) {
        Path target = baseDir.resolve(storageRef).normalize();
        ensureInsideBaseDir(target);
        try {
            if (!Files.exists(target)) {
                throw ResourceNotFoundException.of("Arquivo", storageRef);
            }
            return Files.readAllBytes(target);
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao ler o arquivo de upload", e);
        }
    }

    private void ensureInsideBaseDir(Path target) {
        if (!target.startsWith(baseDir)) {
            throw new InvalidUploadException("Caminho de arquivo inválido.");
        }
    }
}
